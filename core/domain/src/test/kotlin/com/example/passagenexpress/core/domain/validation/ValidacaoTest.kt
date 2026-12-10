package com.example.passagenexpress.core.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacaoTest {

    @Test
    fun `cpf valido com e sem mascara`() {
        assertTrue(Cpf.valido("52998224725"))
        assertTrue(Cpf.valido("529.982.247-25"))
    }

    @Test
    fun `cpf invalido - digito verificador, repetidos, tamanho e letras`() {
        assertFalse(Cpf.valido("52998224724"))
        assertFalse(Cpf.valido("111.111.111-11"))
        assertFalse(Cpf.valido("00000000000"))
        assertFalse(Cpf.valido("123.456.789-00"))
        assertFalse(Cpf.valido("123"))
        assertFalse(Cpf.valido(""))
        assertFalse(Cpf.valido("5299822472a"))
    }

    @Test
    fun `nome valido - nome e sobrenome, acentos, apostrofo e hifen`() {
        assertNull(NomePassageiro.validar("Maria Silva"))
        assertNull(NomePassageiro.validar("  João   da  Conceição  "))
        assertNull(NomePassageiro.validar("Ana-Maria D'Ávila"))
    }

    @Test
    fun `nome invalido`() {
        assertEquals(NomePassageiro.Erro.Obrigatorio, NomePassageiro.validar("   "))
        assertEquals(NomePassageiro.Erro.Invalido, NomePassageiro.validar("Maria"))
        assertEquals(NomePassageiro.Erro.Invalido, NomePassageiro.validar("Maria S"))
        assertEquals(NomePassageiro.Erro.Invalido, NomePassageiro.validar("Maria Silva 2"))
        assertEquals(NomePassageiro.Erro.Invalido, NomePassageiro.validar("Maria @Silva"))
    }

    @Test
    fun `nome acima do maximo`() {
        val longo = "Maria " + "a".repeat(NomePassageiro.MAX_CARACTERES)
        assertEquals(NomePassageiro.Erro.Longo, NomePassageiro.validar(longo))
        val noLimite = "Ma " + "b".repeat(NomePassageiro.MAX_CARACTERES - 3)
        assertEquals(NomePassageiro.MAX_CARACTERES, noLimite.length)
        assertNull(NomePassageiro.validar(noLimite))
    }

    @Test
    fun `teclado bloqueia acima do maximo e caracteres invalidos`() {
        assertTrue(NomePassageiro.podeDigitar("Mari", 'a'))
        assertFalse(NomePassageiro.podeDigitar("a".repeat(NomePassageiro.MAX_CARACTERES), 'b'))
        assertFalse(NomePassageiro.podeDigitar("Maria", '1'))
        assertFalse(NomePassageiro.podeDigitar("", ' '))
        assertFalse(NomePassageiro.podeDigitar("Maria ", ' '))
        assertTrue(NomePassageiro.podeDigitar("Maria", ' '))
    }
}
