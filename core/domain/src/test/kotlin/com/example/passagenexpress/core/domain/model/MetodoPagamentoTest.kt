package com.example.passagenexpress.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MetodoPagamentoTest {

    @Test
    fun `sem configuracao cada modalidade oferece tudo o que suporta`() {
        val config = TotemConfig.Empty
        assertEquals(setOf(MetodoPagamento.Pix, MetodoPagamento.Cartao), config.metodosPagamento(Modalidade.Hidroviario))
        assertEquals(setOf(MetodoPagamento.Pix), config.metodosPagamento(Modalidade.Rodoviario))
    }

    @Test
    fun `configuracao por modalidade e independente`() {
        val config = TotemConfig.Empty.copy(
            metodosPagamentoPorModalidade = mapOf(Modalidade.Hidroviario to setOf(MetodoPagamento.Cartao)),
        )
        assertEquals(setOf(MetodoPagamento.Cartao), config.metodosPagamento(Modalidade.Hidroviario))
        assertEquals(setOf(MetodoPagamento.Pix), config.metodosPagamento(Modalidade.Rodoviario))
    }

    @Test
    fun `meio nao suportado e descartado e interseccao vazia volta ao padrao`() {
        val config = TotemConfig.Empty.copy(
            metodosPagamentoPorModalidade = mapOf(
                Modalidade.Rodoviario to setOf(MetodoPagamento.Cartao),
                Modalidade.Hidroviario to emptySet(),
            ),
        )
        assertEquals(setOf(MetodoPagamento.Pix), config.metodosPagamento(Modalidade.Rodoviario))
        assertEquals(MetodoPagamento.Todos, config.metodosPagamento(Modalidade.Hidroviario))
    }

    @Test
    fun `alternar liga e desliga mas nunca deixa vazio`() {
        val hidro = Modalidade.Hidroviario
        val soPix = MetodoPagamento.alternar(hidro, MetodoPagamento.Todos, MetodoPagamento.Cartao)
        assertEquals(setOf(MetodoPagamento.Pix), soPix)
        // Último ligado não desliga.
        assertEquals(soPix, MetodoPagamento.alternar(hidro, soPix, MetodoPagamento.Pix))
        assertEquals(MetodoPagamento.Todos, MetodoPagamento.alternar(hidro, soPix, MetodoPagamento.Cartao))
    }

    @Test
    fun `alternar ignora meio que a modalidade nao suporta`() {
        val rodo = Modalidade.Rodoviario
        val atuais = setOf(MetodoPagamento.Pix)
        assertEquals(atuais, MetodoPagamento.alternar(rodo, atuais, MetodoPagamento.Cartao))
        assertEquals(atuais, MetodoPagamento.alternar(rodo, atuais, MetodoPagamento.Pix))
    }
}
