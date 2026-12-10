package com.example.passagenexpress.core.domain.validation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigTotemTest {

    @Test
    fun `subdominio vazio e valido (totem padrao)`() {
        assertTrue(Subdominio.valido(""))
        assertTrue(Subdominio.valido("   "))
    }

    @Test
    fun `subdominio valido - minusculas digitos e hifen no meio`() {
        assertTrue(Subdominio.valido("empresa"))
        assertTrue(Subdominio.valido("empresa-x2"))
        assertTrue(Subdominio.valido("a"))
    }

    @Test
    fun `subdominio invalido - hifen nas pontas, maiuscula, acento, espaco`() {
        assertFalse(Subdominio.valido("-empresa"))
        assertFalse(Subdominio.valido("empresa-"))
        assertFalse(Subdominio.valido("Empresa"))
        assertFalse(Subdominio.valido("emprêsa"))
        assertFalse(Subdominio.valido("em presa"))
        assertFalse(Subdominio.valido("a".repeat(64)))
    }

    @Test
    fun `subdominio aceita so caracteres de dns`() {
        assertTrue(Subdominio.aceita('a'))
        assertTrue(Subdominio.aceita('9'))
        assertTrue(Subdominio.aceita('-'))
        assertFalse(Subdominio.aceita('ç'))
        assertFalse(Subdominio.aceita('A'))
        assertFalse(Subdominio.aceita(' '))
        assertFalse(Subdominio.aceita('.'))
    }

    @Test
    fun `codigo de origem aceita maiusculas digitos e separadores`() {
        assertTrue(CodigoOrigem.aceita('T'))
        assertTrue(CodigoOrigem.aceita('0'))
        assertTrue(CodigoOrigem.aceita('-'))
        assertTrue(CodigoOrigem.aceita('_'))
        assertFalse(CodigoOrigem.aceita(' '))
        assertFalse(CodigoOrigem.aceita('Ç'))
        assertFalse(CodigoOrigem.aceita('a'))
    }
}
