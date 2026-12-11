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

    private fun rasters(bytes: ByteArray): Int = (0 until bytes.size - 3).count {
        bytes[it] == 0x1D.toByte() && bytes[it + 1] == 0x76.toByte() && bytes[it + 2] == 0x30.toByte()
    }

    @Test
    fun `barco - chave de acesso, QR da SEFAZ e rastreio da embarcacao`() {
        val base = bilheteReal()
        val completo = base.copy(
            retorno = com.example.passagenexpress.core.domain.model.BilheteRetorno(
                consulta = "Consulte pela Chave de Acesso em https://dfe-portal.svrs.rs.gov.br/BPE/Consulta",
                chaveAcesso = "13261161084018000103634310526623511226262333",
                ambiente = "EMITIDO EM AMBIENTE DE HOMOLOGAÇÃO - SEM VALOR FISCAL",
            ),
            qrcode = "https://dfe-portal.svrs.rs.gov.br/bpe/qrCode?chBPe=1326&tpAmb=2",
            rastreio = com.example.passagenexpress.core.domain.model.BilheteRastreio(
                codigo = "ABC123",
                url = "https://rastreio.exemplo.com/?embarcacao=ABC123",
                texto = "Acompanhe a embarcação em rastreio.exemplo.com/, código de rastreio: ABC123",
            ),
        )
        val bytes = EscPosTicketBuilder.build(completo, paper = PaperWidth.MM58)
        val t = texto(bytes)
        listOf(
            "Consulte pela Chave de Acesso", "1326 1161 0840", "SEM VALOR FISCAL",
            "Acompanhe a embarcacao em", "rastreio.exemplo.com/", "Codigo de rastreio: ABC123",
        ).forEach { assertTrue("faltou '$it' no bilhete", it in t) }
        assertFalse("?embarcacao=" in t) // URL completa só no QR
        // QR da SEFAZ + QR do rastreio a mais que o bilhete sem eles.
        val semNada = rasters(EscPosTicketBuilder.build(base, paper = PaperWidth.MM58))
        assertEquals(semNada + 2, rasters(bytes))
        // Tudo antes do corte do bilhete.
        assertTrue(t.indexOf("Codigo de rastreio") < t.indexOf("\u001DV\u0000"))
    }

    @Test
    fun `barco - sem qrcode nem rastreio, nenhum QR extra`() {
        val t = texto(EscPosTicketBuilder.build(bilheteReal(), paper = PaperWidth.MM58))
        assertFalse("rastreio" in t)
    }

    @Test
    fun `onibus - layout do DABPE com dois QR e chave agrupada`() {
        val bilhete = bilhete(listOf(BilheteLinhaValor("tarifa", "7,80"), BilheteLinhaValor("taxaEmbarque", "0,00")))
            .copy(
                tipo = "onibus",
                trecho = BilheteTrecho("SUZANO (SP)", "", "", portoDestino = "MOGI DAS CRUZES (SP)"),
                comodo = "Poltrona 32",
                onibus = com.example.passagenexpress.core.domain.model.BilheteOnibusInfo(prefixo = "9541A-2"),
                retorno = com.example.passagenexpress.core.domain.model.BilheteRetorno(
                    consulta = "Consulte pela Chave de Acesso",
                    chaveAcesso = "35261161084018000103634310526623511226262333",
                ),
                qrcode = "https://dfe-portal.svrs.rs.gov.br/bpe/qrCode?chBPe=3526&tpAmb=1",
                qrcodeEmbarque = "35261161084018000103634310526623511226262333000052662351",
                observacoes = listOf("Protocolo de autorizacao: 135260339014221"),
            )
        val bytes = EscPosTicketBuilder.build(bilhete, paper = PaperWidth.MM58)
        val t = texto(bytes)
        listOf(
            "Check-in", "Origem: SUZANO (SP)", "Destino: MOGI DAS CRUZES (SP)", "Poltrona 32",
            "Plataforma: --", "Prefixo: 9541A-2", "3526 1161", "Protocolo de autorizacao",
        ).forEach { assertTrue("faltou '$it' no bilhete", it in t) }
        assertFalse("Porto:" in t)
        // Dois rasters GS v 0 (QR de embarque + QR do BP-e).
        val gsv0 = (0 until bytes.size - 3).count {
            bytes[it] == 0x1D.toByte() && bytes[it + 1] == 0x76.toByte() && bytes[it + 2] == 0x30.toByte()
        }
        assertEquals(2, gsv0)
    }

    @Test
    fun `qr raster - quadrado e cabe na largura`() {
        val r = assertNotNullRaster(QrRaster.toRaster("https://exemplo.com/abc", 256))
        val bytesPorLinha = (r[4].toInt() and 0xFF) or ((r[5].toInt() and 0xFF) shl 8)
        val altura = (r[6].toInt() and 0xFF) or ((r[7].toInt() and 0xFF) shl 8)
        assertTrue(altura in 1..256)
        assertEquals((altura + 7) / 8, bytesPorLinha)
        assertEquals(8 + bytesPorLinha * altura, r.size)
    }

    private fun assertNotNullRaster(r: ByteArray?): ByteArray {
        assertTrue(r != null)
        return r!!
    }

    @Test
    fun `comprovante de atendimento pendente - codigo, data, orientacao e corte, so ASCII`() {
        val bytes = EscPosTicketBuilder.buildComprovantePendencia(
            com.example.passagenexpress.core.domain.model.ComprovantePendencia(
                codigoPedido = "814073",
                emitidoEm = java.time.LocalDateTime.of(2026, 12, 10, 14, 32),
            ),
            paper = PaperWidth.MM58,
        )
        val t = texto(bytes)
        listOf("ATENDIMENTO PENDENTE", "Pedido", "814073", "10/12/2026 14:32", "agencia ao lado", "finalizar o atendimento")
            .forEach { assertTrue("faltou '$it' no comprovante", it in t) }
        // Corte total no fim (GS V 0).
        val n = bytes.size
        assertEquals(listOf(0x1D, 0x56, 0x00), listOf(bytes[n - 3], bytes[n - 2], bytes[n - 1]).map { it.toInt() and 0xFF })
        // Texto 100% ASCII (a impressora trava com acentos): nenhum byte >= 0x80.
        assertFalse(bytes.any { (it.toInt() and 0xFF) >= 0x80 })
    }
}
