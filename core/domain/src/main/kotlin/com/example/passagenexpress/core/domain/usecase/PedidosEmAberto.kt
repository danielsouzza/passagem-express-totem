package com.example.passagenexpress.core.domain.usecase

import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pedidos criados nesta venda e ainda **não pagos** (barco e ônibus). Quando o totem volta ao
 * início sem pagamento (botão Cancelar, inatividade, Pix expirado), [CancelarPedidosEmAbertoUseCase]
 * cancela cada um no backend — o que libera reservas/assentos e a order do Mercado Pago.
 *
 * Voltar uma tela não cancela: o barco reaproveita o mesmo pedido ao avançar de novo.
 */
@Singleton
class PedidosEmAberto @Inject constructor() {

    enum class Modal { Barco, Onibus }

    private val pedidos = ConcurrentHashMap<Long, Modal>()

    fun registrar(pedidoId: Long, modal: Modal) {
        pedidos[pedidoId] = modal
    }

    /**
     * Pagou: a venda terminou bem. Limpa tudo — pedidos anteriores da mesma sessão podem ter
     * cedido os lugares ao pedido pago, e cancelá-los liberaria lugar já vendido.
     */
    fun marcarPago() {
        pedidos.clear()
    }

    /** Retira e devolve todos os pendentes (cada pedido é cancelado uma vez só). */
    fun drenar(): Map<Long, Modal> {
        val copia = pedidos.toMap()
        copia.keys.forEach { pedidos.remove(it) }
        return copia
    }
}
