package com.example.passagenexpress.feature.print

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.passagenexpress.core.common.result.AppError
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.BilheteMapeado
import com.example.passagenexpress.core.domain.model.PassagemPedido
import com.example.passagenexpress.core.domain.usecase.ImprimirBilheteUseCase
import com.example.passagenexpress.core.domain.usecase.ObterBilheteMapeadoUseCase
import com.example.passagenexpress.core.domain.usecase.ObterPassagensDoPedidoUseCase
import com.example.passagenexpress.core.domain.usecase.VerificarImpressoraUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Orquestra a etapa final: confirma as passagens do pedido pago (`api/pedidos/{id}/status`) e,
 * para cada `passageiro_viagem_id`, busca o map do bilhete e imprime na térmica USB — uma a uma.
 * As duas consultas já insistem sozinhas enquanto o backend termina a emissão (ver
 * [ObterPassagensDoPedidoUseCase]); aqui só chega o resultado final.
 * Em caso de falha, mantém o índice pra que o retry retome de onde parou.
 */
@HiltViewModel
class PrintViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val obterPassagensDoPedido: ObterPassagensDoPedidoUseCase,
    private val obterBilheteMapeado: ObterBilheteMapeadoUseCase,
    private val imprimirBilhete: ImprimirBilheteUseCase,
    private val verificarImpressora: VerificarImpressoraUseCase,
) : ViewModel() {

    private val pedidoId: Long = savedStateHandle.get<Long>(ARG_PEDIDO_ID) ?: 0L

    private val _uiState = MutableStateFlow<PrintUiState>(PrintUiState.Preparing)
    val uiState: StateFlow<PrintUiState> = _uiState.asStateFlow()

    private var passagens: List<PassagemPedido> = emptyList()
    private var nextIndex: Int = 0
    private var job: Job? = null

    init {
        start()
    }

    /** (Re)inicia a partir do zero: confirma passagens e imprime todas. */
    fun onRetry() {
        if (passagens.isEmpty()) start() else printFrom(nextIndex)
    }

    private fun start() {
        job?.cancel()
        job = viewModelScope.launch {
            _uiState.value = PrintUiState.Preparing
            Log.i(TAG, "Início (pedido=$pedidoId): buscando passagens em api/pedidos/$pedidoId/status")
            when (val r = obterPassagensDoPedido(pedidoId)) {
                is AppResult.Success -> {
                    passagens = r.value
                    Log.i(TAG, "Passagens do pedido $pedidoId: ${passagens.size} -> passageiro_viagem_id=${passagens.map { it.id }}")
                    nextIndex = 0
                    if (passagens.isEmpty()) {
                        _uiState.value = failed(
                            message = "Nenhuma passagem encontrada para impressão.",
                            current = 0,
                            total = 0,
                        )
                    } else if (!verificarImpressora()) {
                        // Sem impressora: não tenta imprimir — o bilhete já foi enviado ao telefone.
                        Log.w(TAG, "Sem impressora conectada (pedido=$pedidoId): impressão não realizada")
                        _uiState.value = PrintUiState.SemImpressora
                    } else {
                        printFrom(0)
                    }
                }
                is AppResult.Failure -> _uiState.value = failed(
                    message = r.error.message ?: "Erro ao obter as passagens.",
                    current = 0,
                    total = 0,
                    erro = r.error,
                )
            }
        }
    }

    private fun printFrom(startIndex: Int) {
        job?.cancel()
        job = viewModelScope.launch {
            val total = passagens.size
            for (index in startIndex until total) {
                nextIndex = index
                _uiState.value = PrintUiState.Printing(current = index + 1, total = total)
                val passagem = passagens[index]

                Log.i(TAG, "Bilhete ${index + 1}/$total: buscando api/passagens/${passagem.id}/bilhete-mapeado")
                val bilhete = when (val r = obterBilheteMapeado(passagem.id)) {
                    is AppResult.Success -> r.value.also { Log.i(TAG, "Bilhete ${index + 1}/$total recebido: ${resumo(it)}") }
                    is AppResult.Failure -> {
                        _uiState.value = failed(
                            message = r.error.message ?: "Erro ao obter o bilhete.",
                            current = index + 1,
                            total = total,
                            erro = r.error,
                        )
                        return@launch
                    }
                }

                when (val r = imprimirBilhete(bilhete)) {
                    is AppResult.Success -> Log.i(TAG, "Bilhete ${index + 1}/$total enviado à impressora")
                    is AppResult.Failure -> {
                        _uiState.value = failed(
                            message = r.error.message ?: "Erro ao imprimir o bilhete.",
                            current = index + 1,
                            total = total,
                            erro = r.error,
                        )
                        return@launch
                    }
                }
            }
            nextIndex = total
            Log.i(TAG, "Pedido $pedidoId concluído: $total bilhete(s) impresso(s)")
            _uiState.value = PrintUiState.Done
        }
    }

    /**
     * Falha de impressão: a tela não mostra o detalhe técnico ao cliente, então loga aqui — com o
     * tipo do erro (rede, timeout, HTTP) pra distinguir falha do backend de falha da impressora.
     */
    private fun failed(
        message: String,
        current: Int,
        total: Int,
        erro: AppError? = null,
    ): PrintUiState.Failed {
        Log.w(TAG, "Falha na impressão (pedido=$pedidoId, $current/$total): $message${erro?.let { " [$it]" }.orEmpty()}", erro?.cause)
        return PrintUiState.Failed(message = message, current = current, total = total)
    }

    /** Resumo do map pro log: o que veio do backend, sem dado pessoal além do necessário. */
    private fun resumo(b: BilheteMapeado): String = buildString {
        append("bilhete=").append(b.bilhete.ifBlank { "?" })
        append(", tipo=").append(b.tipo.ifBlank { "barco" })
        append(", trecho=").append(b.trecho.municipioOrigem).append("->").append(b.trecho.municipioDestino)
        append(", passageiros=").append(b.passageiros.size)
        append(", bpe=").append(if (b.retorno.chaveAcesso.isNotBlank()) "emitido" else "nao")
        append(", qrcode=").append(b.qrcode.isNotBlank())
        append(", homologacao=").append(b.homologacao.isNotBlank())
        append(", voucher=").append(b.voucher != null)
    }

    companion object {
        private const val TAG = "PrintViewModel"
        const val ARG_PEDIDO_ID = "pedidoId"
    }
}
