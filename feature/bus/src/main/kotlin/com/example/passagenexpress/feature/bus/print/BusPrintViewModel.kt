package com.example.passagenexpress.feature.bus.print

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.designsystem.component.mascararTelefone
import com.example.passagenexpress.core.domain.model.BilheteOnibusItem
import com.example.passagenexpress.core.domain.usecase.ImprimirBilheteUseCase
import com.example.passagenexpress.core.domain.usecase.VerificarImpressoraUseCase
import com.example.passagenexpress.feature.bus.BusSaleSession
import com.example.passagenexpress.core.domain.usecase.onibus.ObterBilhetesOnibusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface BusPrintState {
    /** Esperando a ClickBus emitir o bilhete (BP-e leva alguns segundos pra sair na ClickBus). */
    data object Emitindo : BusPrintState
    data object Imprimindo : BusPrintState
    data object Concluido : BusPrintState
    data object Falhou : BusPrintState

    /** Emitido, mas sem impressora conectada: não tenta imprimir; o bilhete foi enviado ao telefone/e-mail. */
    data object SemImpressora : BusPrintState
}

@HiltViewModel
class BusPrintViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val obterBilhetes: ObterBilhetesOnibusUseCase,
    private val imprimirBilhete: ImprimirBilheteUseCase,
    private val verificarImpressora: VerificarImpressoraUseCase,
    session: BusSaleSession,
) : ViewModel() {

    /** Telefone mascarado e e-mail do contato, pra confirmar onde o bilhete chegou. */
    val destinoEnvio: String? = session.value.contato?.let { c ->
        listOfNotNull(mascararTelefone(c.telefone), c.email.takeIf { it.isNotBlank() })
            .joinToString(" · ")
            .ifBlank { null }
    }

    private val pedidoId: Long = savedStateHandle.get<Long>(ARG_PEDIDO_ID) ?: 0L

    private val _state = MutableStateFlow<BusPrintState>(BusPrintState.Emitindo)
    val state: StateFlow<BusPrintState> = _state.asStateFlow()

    /** `item_id` já impressos — "Tentar novamente" e as novas consultas não imprimem em dobro. */
    private val impressos = mutableSetOf<Long>()
    private var job: Job? = null

    init {
        start()
    }

    fun onRetry() = start()

    /**
     * Um BP-e por poltrona/trecho. A ClickBus emite cada um alguns segundos depois do pagamento:
     * a rota responde 202 (ou itens `pronto=false`) até lá. Consulta em intervalos, imprime cada
     * item assim que fica pronto e para quando todos saíram ou o tempo-limite estoura.
     */
    private fun start() {
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = BusPrintState.Emitindo
            val limite = System.currentTimeMillis() + LIMITE_MS
            var primeira = true
            while (true) {
                if (!primeira) delay(INTERVALO_MS)
                primeira = false
                val itens = when (val r = obterBilhetes(pedidoId)) {
                    is AppResult.Success -> r.value.also { lista ->
                        Log.i(TAG, "Bilhetes do pedido $pedidoId: ${lista.size} item(ns) -> " +
                            lista.joinToString { "item=${it.itemId} pronto=${it.pronto} mapa=${it.bilhete != null}" })
                    }
                    is AppResult.Failure -> {
                        Log.w(TAG, "Bilhetes ainda indisponíveis (pedido=$pedidoId): ${r.error}", r.error.cause)
                        null
                    }
                }
                if (itens != null) {
                    val prontos = itens.filter { it.pronto && it.bilhete != null && it.itemId !in impressos }
                    if (prontos.isNotEmpty()) {
                        if (!verificarImpressora()) {
                            Log.w(TAG, "Sem impressora conectada (pedido=$pedidoId): impressão não realizada")
                            _state.value = BusPrintState.SemImpressora
                            return@launch
                        }
                        if (!imprimir(prontos)) {
                            _state.value = BusPrintState.Falhou
                            return@launch
                        }
                    }
                    if (itens.isNotEmpty() && itens.all { it.itemId in impressos }) {
                        _state.value = BusPrintState.Concluido
                        return@launch
                    }
                    _state.value = BusPrintState.Emitindo
                }
                if (System.currentTimeMillis() >= limite) {
                    Log.w(TAG, "BP-e não ficou disponível a tempo (pedido=$pedidoId, impressos=${impressos.size})")
                    _state.value = BusPrintState.Falhou
                    return@launch
                }
            }
        }
    }

    /** Imprime os itens prontos, um cupom por item. Retorna false na primeira falha. */
    private suspend fun imprimir(prontos: List<BilheteOnibusItem>): Boolean {
        _state.value = BusPrintState.Imprimindo
        for (item in prontos) {
            val bilhete = item.bilhete ?: continue
            when (val r = imprimirBilhete(bilhete)) {
                is AppResult.Success -> {
                    impressos += item.itemId
                    Log.i(TAG, "Bilhete enviado à impressora (pedido=$pedidoId, item=${item.itemId}, bilhete=${bilhete.bilhete}, bpe=${bilhete.retorno.chaveAcesso.isNotBlank()})")
                }
                is AppResult.Failure -> {
                    // Detalhe técnico só no logcat — a tela mostra a mensagem amigável.
                    Log.w(TAG, "Falha ao imprimir bilhete (pedido=$pedidoId, item=${item.itemId}): ${r.error}", r.error.cause)
                    return false
                }
            }
        }
        return true
    }

    companion object {
        const val ARG_PEDIDO_ID = "pedidoId"
        private const val TAG = "BusPrint"
        private const val INTERVALO_MS = 4_000L

        /** ~2 min esperando o BP-e; depois cai no aviso de envio por e-mail/WhatsApp. */
        private const val LIMITE_MS = 120_000L
    }
}
