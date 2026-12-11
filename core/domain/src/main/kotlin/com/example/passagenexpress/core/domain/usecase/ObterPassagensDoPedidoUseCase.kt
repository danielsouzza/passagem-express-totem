package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.common.result.AppError
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.PassagemPedido
import com.example.passagenexpress.core.domain.repository.PedidoRepository
import kotlinx.coroutines.delay
import javax.inject.Inject

/**
 * Passagens de um pedido já pago — vêm na resposta do endpoint de status (não há rota
 * `gerar-passagens`). Cada [PassagemPedido] carrega o `passageiro_viagem_id` usado pra
 * buscar e imprimir o bilhete.
 *
 * Insiste por até [LIMITE_MS] enquanto a resposta vem vazia ou a falha é transitória
 * ([ehFalhaTransitoria]). No pagamento real (Pix/maquininha) é a PRÓPRIA consulta de status do
 * totem que dispara a emissão no backend — passagens, BP-e na SEFAZ, Porto Fácil, WhatsApp e
 * e-mail, tudo na mesma requisição e sob a trava `processar_pedido_{id}` —, então logo depois da
 * aprovação o backend ainda pode estar ocupado com o pedido e responder devagar (timeout do
 * totem) ou com erro passageiro. Na aprovação manual pelo painel esse trabalho roda na
 * requisição do atendente, e o totem só encontra o pedido pronto — por isso lá não falhava.
 */
class ObterPassagensDoPedidoUseCase internal constructor(
    private val pedidoRepository: PedidoRepository,
    private val pausa: suspend (Long) -> Unit,
    private val agora: () -> Long,
) {
    @Inject
    constructor(pedidoRepository: PedidoRepository) :
        this(pedidoRepository, { delay(it) }, System::currentTimeMillis)

    suspend operator fun invoke(pedidoId: Long): AppResult<List<PassagemPedido>> {
        val limite = agora() + LIMITE_MS
        while (true) {
            val r = pedidoRepository.obterPassagens(pedidoId)
            val tentarDeNovo = when (r) {
                is AppResult.Success -> r.value.isEmpty()
                is AppResult.Failure -> ehFalhaTransitoria(r.error)
            }
            if (!tentarDeNovo || agora() >= limite) return r
            pausa(INTERVALO_MS)
        }
    }

    companion object {
        const val INTERVALO_MS = 3_000L

        /** Tempo máximo esperando o backend terminar de emitir as passagens do pedido pago. */
        const val LIMITE_MS = 90_000L
    }
}

/**
 * Falha que pode sumir sozinha se tentar de novo: rede, timeout, 5xx, resposta fora do padrão e
 * 404/`data` nulo (pedido ainda sem as passagens). Erro de regra (4xx de validação, sem
 * autorização) não muda insistindo.
 */
internal fun ehFalhaTransitoria(erro: AppError): Boolean = when (erro) {
    is AppError.Network, is AppError.Timeout, is AppError.Server, is AppError.Unknown,
    is AppError.NotFound -> true
    is AppError.Unauthorized, is AppError.Validation -> false
}
