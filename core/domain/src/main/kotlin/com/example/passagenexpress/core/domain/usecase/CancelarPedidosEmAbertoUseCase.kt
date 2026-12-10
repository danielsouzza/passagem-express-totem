package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.PedidoStatus
import com.example.passagenexpress.core.domain.model.onibus.StatusPedidoOnibus
import com.example.passagenexpress.core.domain.repository.PedidoRepository
import com.example.passagenexpress.core.domain.usecase.onibus.ObterStatusPedidoOnibusUseCase
import javax.inject.Inject

/**
 * Cancela no backend os pedidos que ficaram sem pagamento ao voltar para o início.
 *
 * Best-effort e silencioso: qualquer falha é ignorada (o pedido só fica aberto no backend, como
 * já ficava) e nunca vira mensagem para o cliente. Antes de cancelar confere o status — pedido
 * pago no último instante não é tocado.
 */
class CancelarPedidosEmAbertoUseCase @Inject constructor(
    private val pedidosEmAberto: PedidosEmAberto,
    private val repository: PedidoRepository,
    private val obterStatusOnibus: ObterStatusPedidoOnibusUseCase,
) {
    suspend operator fun invoke() {
        for ((pedidoId, modal) in pedidosEmAberto.drenar()) {
            runCatching {
                if (!pago(pedidoId, modal)) repository.cancelarPedido(pedidoId)
            }
        }
    }

    private suspend fun pago(pedidoId: Long, modal: PedidosEmAberto.Modal): Boolean = when (modal) {
        PedidosEmAberto.Modal.Barco ->
            (repository.obterStatus(pedidoId) as? AppResult.Success)?.value == PedidoStatus.Pago
        PedidosEmAberto.Modal.Onibus ->
            (obterStatusOnibus(pedidoId) as? AppResult.Success)?.value == StatusPedidoOnibus.Pago
    }
}
