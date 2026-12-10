package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.domain.usecase.PedidosEmAberto.Modal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PedidosEmAbertoTest {

    @Test
    fun `drenar devolve pendentes uma vez so`() {
        val pedidos = PedidosEmAberto()
        pedidos.registrar(1, Modal.Barco)
        pedidos.registrar(2, Modal.Onibus)
        pedidos.registrar(1, Modal.Barco)

        assertEquals(mapOf(1L to Modal.Barco, 2L to Modal.Onibus), pedidos.drenar())
        assertTrue(pedidos.drenar().isEmpty())
    }

    @Test
    fun `pagamento limpa pedidos da sessao`() {
        val pedidos = PedidosEmAberto()
        pedidos.registrar(1, Modal.Barco)
        pedidos.registrar(2, Modal.Barco)
        pedidos.marcarPago()

        assertTrue(pedidos.drenar().isEmpty())
    }

    @Test
    fun `atendimento pendente tira os pedidos da sessao do cancelamento automatico`() {
        val pedidos = PedidosEmAberto()
        pedidos.registrar(1, Modal.Barco)
        pedidos.registrar(2, Modal.Barco)
        pedidos.reterParaAtendimento()

        assertTrue(pedidos.drenar().isEmpty())
    }
}
