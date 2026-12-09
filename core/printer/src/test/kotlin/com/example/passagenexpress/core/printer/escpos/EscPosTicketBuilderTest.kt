package com.example.passagenexpress.core.printer.escpos

import com.example.passagenexpress.core.domain.model.BilheteAgencia
import com.example.passagenexpress.core.domain.model.BilheteEmbarcacao
import com.example.passagenexpress.core.domain.model.BilheteEmbarque
import com.example.passagenexpress.core.domain.model.BilheteEmpresa
import com.example.passagenexpress.core.domain.model.BilheteLinhaValor
import com.example.passagenexpress.core.domain.model.BilheteMapeado
import com.example.passagenexpress.core.domain.model.BilheteTrecho
import com.example.passagenexpress.core.domain.model.BilheteValores
import com.example.passagenexpress.core.domain.model.BilheteViagem
import com.example.passagenexpress.core.domain.model.BilheteVoucher
import com.example.passagenexpress.core.domain.model.PaperWidth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EscPosTicketBuilderTest {

    private fun bilhete(linhas: List<BilheteLinhaValor>) = BilheteMapeado(
        logo = null,
        agencia = BilheteAgencia("", "Agencia", "", "", ""),
        empresa = BilheteEmpresa("Empresa", "", "", "", "", ""),
        embarcacao = BilheteEmbarcacao("Barco"),
        trecho = BilheteTrecho("", "Manaus", "Parintins"),
        viagem = BilheteViagem("", ""),
        embarque = BilheteEmbarque("01/01/27", "10:00", ""),
        comodo = "",
        valores = BilheteValores(linhas, valorTotal = "134,47", desconto = "0,00", valorAPagar = "134,47"),
        formasPagamento = mapOf("Pix" to "134,47"),
        troco = "",
        passageiros = listOf("MARIA SILVA"),
        bilhete = "BP-e 123",
        codigoBarras = "",
        validacao = "",
        tributos = "",
        observacoes = emptyList(),
        pdf417 = null,
    )

    private fun texto(bytes: ByteArray): String = String(bytes, Charsets.ISO_8859_1)

    @Test
    fun `imprime todas as linhas dinamicas, com seguro e taxa de servico, e os totais`() {
        val bytes = EscPosTicketBuilder.build(
            bilhete(
                listOf(
                    BilheteLinhaValor("tarifa", "121,00"),
                    BilheteLinhaValor("taxaEmbarque", "5,00"),
                    BilheteLinhaValor("seguro", "6,05"),
                    BilheteLinhaValor("SVI", "2,42"),
                    BilheteLinhaValor("taxaPortuaria", "1,00"),
                ),
            ),
            paper = PaperWidth.MM80,
        )
        val t = texto(bytes)
        listOf("Tarifa", "Taxa de Embarque", "Seguro", "6,05", "Taxa de servico", "2,42", "Taxa Portuaria", "Valor a Pagar", "134,47")
            .forEach { assertTrue("faltou '$it' no bilhete", it in t) }
        // Ordem preservada: seguro antes da taxa de serviço.
        assertTrue(t.indexOf("Seguro") < t.indexOf("Taxa de servico"))
        assertTrue(t.indexOf("Taxa de servico") < t.indexOf("Valor Total"))
    }

    @Test
    fun `bilhete de teste traz as linhas de seguro e taxa de servico`() {
        val t = texto(EscPosTicketBuilder.buildTest(PaperWidth.MM58))
        assertTrue("Seguro" in t)
        assertTrue("Taxa de servico" in t)
    }
    /** Bilhete equivalente à resposta real da passagem 1994111 (pedido 92195). */
    private fun bilheteReal(voucher: BilheteVoucher? = null) = bilhete(
        listOf(
            BilheteLinhaValor("tarifa", "200,00"),
            BilheteLinhaValor("taxaEmbarque", "9,00"),
            BilheteLinhaValor("taxaAdicional", "0,00"),
            BilheteLinhaValor("seguro", "7,50"),
            BilheteLinhaValor("SVI", "10,00"),
        ),
    ).copy(
        valores = BilheteValores(
            linhas = listOf(
                BilheteLinhaValor("tarifa", "200,00"),
                BilheteLinhaValor("taxaEmbarque", "9,00"),
                BilheteLinhaValor("taxaAdicional", "0,00"),
                BilheteLinhaValor("seguro", "7,50"),
                BilheteLinhaValor("SVI", "10,00"),
            ),
            valorTotal = "226,50",
            desconto = "0,00",
            valorAPagar = "226,50",
        ),
        formasPagamento = mapOf("Dinheiro" to "226,50"),
        troco = "0,00",
        bilhete = "BP-e nº 000002169 Série 000 05/12/2026 20:31:40",
        homologacao = "EMITIDA EM HOMOLOGAÇÃO - SEM VALIDADE",
        voucher = voucher,
    )

    /** Linhas de texto impressas (sem bytes de controle ESC/GS). */
    private fun linhas(bytes: ByteArray): List<String> =
        texto(bytes).split('\n').map { l -> l.replace(Regex("[\\x00-\\x1F]."), "").replace(Regex("[\\x00-\\x1F]"), "").trim() }

    @Test
    fun `bilhete real - valores na ordem, taxa adicional zerada omitida, totais do backend`() {
        val t = texto(EscPosTicketBuilder.build(bilheteReal(), paper = PaperWidth.MM58))
        val ordem = listOf("Tarifa", "Taxa de Embarque", "Seguro", "Taxa de servico", "Valor Total", "Desconto", "Valor a Pagar")
        ordem.forEach { assertTrue("faltou '$it'", it in t) }
        ordem.zipWithNext().forEach { (a, b) -> assertTrue("'$a' deveria vir antes de '$b'", t.indexOf(a) < t.indexOf(b)) }
        assertFalse("taxaAdicional 0,00 não deve sair", "Taxa Adicional" in t)
        listOf("200,00", "9,00", "7,50", "10,00", "226,50").forEach { assertTrue("faltou '$it'", it in t) }
        // Valor a Pagar em negrito: ESC E 1 imediatamente antes da linha.
        assertTrue("\u001BE\u0001Valor a Pagar" in t)
        assertTrue("Dinheiro" in t)
        assertTrue("Troco" in t)
        assertTrue("EMITIDA EM HOMOLOGACAO - SEM VALIDADE" in linhas(EscPosTicketBuilder.build(bilheteReal(), paper = PaperWidth.MM80)).joinToString(" "))
        assertTrue(t.indexOf("000002169") < t.indexOf("HOMOLOGACAO"))
    }

    @Test
    fun `linhas em 58mm cabem em 32 colunas`() {
        linhas(EscPosTicketBuilder.build(bilheteReal(), paper = PaperWidth.MM58))
            .forEach { assertTrue("linha longa: '$it'", it.length <= PaperWidth.MM58.columns) }
    }

    @Test
    fun `taxa adicional com valor sai`() {
        val b = bilhete(listOf(BilheteLinhaValor("tarifa", "0,00"), BilheteLinhaValor("taxaAdicional", "3,00")))
        val t = texto(EscPosTicketBuilder.build(b, paper = PaperWidth.MM80))
        assertTrue("Taxa Adicional" in t)
        assertTrue("Tarifa" in t) // obrigatória mesmo zerada
    }

    @Test
    fun `voucher sai depois do corte do bilhete`() {
        val v = BilheteVoucher("Parceiro X", "VCH-123", "TESTE TOTEM LOCAL", "Santarem x Manaus", "10/12/26", "000002169", "VCH-123")
        val bytes = EscPosTicketBuilder.build(bilheteReal(v), paper = PaperWidth.MM58)
        val t = texto(bytes)
        val corte = "\u001DV\u0000"
        val primeiroCorte = t.indexOf(corte)
        assertTrue(primeiroCorte > 0)
        assertTrue(t.indexOf("VOUCHER") > primeiroCorte)
        assertTrue(t.indexOf("VCH-123") > primeiroCorte)
        assertTrue("Parceiro X" in t)
        assertTrue(t.lastIndexOf(corte) > t.indexOf("VCH-123"))
        assertEquals(2, Regex(Regex.escape(corte)).findAll(t).count())
        assertTrue(t.indexOf("Valor a Pagar") < primeiroCorte)
    }

    @Test
    fun `sem voucher, um corte so`() {
        val t = texto(EscPosTicketBuilder.build(bilheteReal(), paper = PaperWidth.MM58))
        assertEquals(1, Regex(Regex.escape("\u001DV\u0000")).findAll(t).count())
        assertFalse("VOUCHER" in t)
    }
}
