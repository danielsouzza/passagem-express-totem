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

    /**
     * A maquininha falhou e o pagamento ficou **indefinido** (pode ter passado): a venda vai ser
     * concluída na agência ao lado, então nenhum pedido da sessão pode ser cancelado ao voltar ao
     * início — cancelar um pedido possivelmente pago (ou que cedeu lugar a ele) deixaria o
     * cliente cobrado sem passagem. Mesma limpeza de [marcarPago]: os pedidos ficam abertos no
     * backend para o atendente resolver.
     */
    fun reterParaAtendimento() {
        pedidos.clear()
    }

    /** Retira e devolve todos os pendentes (cada pedido é cancelado uma vez só). */
    fun drenar(): Map<Long, Modal> {
        val copia = pedidos.toMap()
        copia.keys.forEach { pedidos.remove(it) }
        return copia
    }
}
