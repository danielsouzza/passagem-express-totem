package com.example.passagenexpress.ui.inactivity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InactivityPolicyTest {

    @Test
    fun `antes do timeout fica ativo`() {
        assertEquals(InactivityState.Active, InactivityPolicy.evaluate(59_999, 60_000))
    }

    @Test
    fun `no timeout abre aviso com 20 segundos`() {
        assertEquals(InactivityState.Warning(20), InactivityPolicy.evaluate(60_000, 60_000))
    }

    @Test
    fun `aviso arredonda segundos pra cima`() {
        assertEquals(InactivityState.Warning(1), InactivityPolicy.evaluate(79_001, 60_000))
        assertEquals(InactivityState.Warning(10), InactivityPolicy.evaluate(70_000, 60_000))
    }

    @Test
    fun `fim do aviso expira`() {
        assertEquals(InactivityState.Expired, InactivityPolicy.evaluate(80_000, 60_000))
        assertEquals(InactivityState.Expired, InactivityPolicy.evaluate(500_000, 60_000))
    }

    @Test
    fun `sem timeout nunca expira`() {
        assertEquals(InactivityState.Active, InactivityPolicy.evaluate(Long.MAX_VALUE / 2, null))
    }

    @Test
    fun `pix usa 90 segundos`() {
        assertEquals(InactivityState.Active, InactivityPolicy.evaluate(89_000, InactivityPolicy.PIX_TIMEOUT_MS))
        assertEquals(InactivityState.Warning(20), InactivityPolicy.evaluate(90_000, InactivityPolicy.PIX_TIMEOUT_MS))
    }

    @Test
    fun `rotas sem timeout`() {
        assertNull(InactivityPolicy.defaultTimeoutFor(null))
        assertNull(InactivityPolicy.defaultTimeoutFor("idle"))
        assertNull(InactivityPolicy.defaultTimeoutFor("setup"))
        assertNull(InactivityPolicy.defaultTimeoutFor("print/{pedidoId}"))
        assertNull(InactivityPolicy.defaultTimeoutFor("bus/print/{pedidoId}"))
        assertNull(InactivityPolicy.defaultTimeoutFor("bus/payment"))
    }

    @Test
    fun `rotas do fluxo e configuracoes usam 60 segundos`() {
        assertEquals(60_000L, InactivityPolicy.defaultTimeoutFor("trip"))
        assertEquals(60_000L, InactivityPolicy.defaultTimeoutFor("room/{trecho}"))
        assertEquals(60_000L, InactivityPolicy.defaultTimeoutFor("bus/search"))
        assertEquals(60_000L, InactivityPolicy.defaultTimeoutFor("settings"))
    }

    @Test
    fun `confirmacao de cancelamento so dentro da compra`() {
        org.junit.Assert.assertFalse(InactivityPolicy.needsCancelConfirmation("idle"))
        org.junit.Assert.assertFalse(InactivityPolicy.needsCancelConfirmation("settings"))
        org.junit.Assert.assertFalse(InactivityPolicy.needsCancelConfirmation("print/{pedidoId}"))
        org.junit.Assert.assertTrue(InactivityPolicy.needsCancelConfirmation("trip"))
        org.junit.Assert.assertTrue(InactivityPolicy.needsCancelConfirmation("bus/payment"))
    }
}
