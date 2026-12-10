package com.example.passagenexpress.core.domain.validation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelefoneBrTest {

    @Test
    fun `celular valido com e sem mascara`() {
        assertTrue(TelefoneBr.valido("92991234567"))
        assertTrue(TelefoneBr.valido("(92) 99123-4567"))
    }

    @Test
    fun `fixo valido`() {
        assertTrue(TelefoneBr.valido("9232345678"))
    }

    @Test
    fun `ddd inexistente`() {
        assertFalse(TelefoneBr.valido("20991234567"))
        assertFalse(TelefoneBr.valido("01991234567"))
        assertFalse(TelefoneBr.valido("23991234567"))
    }

    @Test
    fun `celular sem 9 inicial`() {
        assertFalse(TelefoneBr.valido("92891234567"))
    }

    @Test
    fun `fixo comecando com digito de celular`() {
        assertFalse(TelefoneBr.valido("9291234567"))
    }

    @Test
    fun `tamanho errado e sequencias repetidas`() {
        assertFalse(TelefoneBr.valido("929912345"))
        assertFalse(TelefoneBr.valido("929912345678"))
        assertFalse(TelefoneBr.valido("11111111111"))
        assertFalse(TelefoneBr.valido("92999999999"))
    }
}
