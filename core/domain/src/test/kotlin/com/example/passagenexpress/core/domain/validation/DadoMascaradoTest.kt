package com.example.passagenexpress.core.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Test

class DadoMascaradoTest {

    @Test
    fun `cpf mostra so os digitos do meio`() {
        assertEquals("***.456.789-**", DadoMascarado.documento("123.456.789-01"))
    }

    @Test
    fun `outro documento mostra so o final`() {
        assertEquals("*****456", DadoMascarado.documento("AB123456"))
    }

    @Test
    fun `documento vazio`() {
        assertEquals("", DadoMascarado.documento(""))
    }

    @Test
    fun `celular mostra so os 4 ultimos`() {
        assertEquals("(**) *****-4321", DadoMascarado.telefone("(92) 98765-4321"))
    }

    @Test
    fun `fixo mostra so os 4 ultimos`() {
        assertEquals("(**) ****-4321", DadoMascarado.telefone("9233334321"))
    }

    @Test
    fun `telefone ausente`() {
        assertEquals("", DadoMascarado.telefone(""))
    }
}
