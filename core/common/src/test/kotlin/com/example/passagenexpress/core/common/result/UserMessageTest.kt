package com.example.passagenexpress.core.common.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserMessageTest {

    @Test
    fun `mensagem de regra de negocio 4xx passa`() {
        assertEquals("Pedido já foi pago.", UserMessage.paraCliente("Pedido já foi pago.", 409))
        assertEquals("Cômodo indisponível", UserMessage.paraCliente("  Cômodo indisponível ", 422))
    }

    @Test
    fun `5xx nunca vai para o cliente`() {
        assertNull(UserMessage.paraCliente("Algo deu errado", 500))
        assertNull(UserMessage.paraCliente("Bad Gateway", 502))
    }

    @Test
    fun `erro de banco vazado em 409 e filtrado`() {
        val sql = "SQLSTATE[23000]: Integrity constraint violation: 1062 Duplicate entry '12' for key 'PRIMARY'"
        assertNull(UserMessage.paraCliente(sql, 409))
        assertTrue(UserMessage.pareceTecnica("Call to a member function id() on null"))
        assertTrue(UserMessage.pareceTecnica("Undefined array key \"valor\""))
        assertTrue(UserMessage.pareceTecnica("ErrorException in /var/www/app/Http/Controllers/PedidoController.php:120"))
    }

    @Test
    fun `erro de credencial da API nao vai para o cliente`() {
        assertNull(UserMessage.paraCliente("O token fornecido no header X-API-KEY não é válido", 401))
    }

    @Test
    fun `mensagem vazia vira null`() {
        assertNull(UserMessage.paraCliente(null))
        assertNull(UserMessage.paraCliente("   "))
        assertFalse(UserMessage.pareceTecnica(null))
    }

    @Test
    fun `detecta recusa de pagamento`() {
        assertTrue(UserMessage.ehRecusaDePagamento("Pagamento recusado pelo emissor"))
        assertTrue(UserMessage.ehRecusaDePagamento("Transação não autorizada"))
        assertTrue(UserMessage.ehRecusaDePagamento("payment rejected"))
        assertFalse(UserMessage.ehRecusaDePagamento("Pedido já foi pago."))
    }
}
