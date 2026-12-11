package com.example.passagenexpress.core.data.remote.dto

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** `valores` do `bilhete-mapeado` (techrios `Impressora::valoresDoBilhete`): linhas dinâmicas + totais. */
class BilheteMapeadoDtoTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    @Test
    fun `valores - linhas na ordem recebida, com seguro e SVI, e totais a parte`() {
        val body = """
            {"valores": {"tarifa": "121,00", "taxaEmbarque": "5,00", "taxaAdicional": "0,00",
                         "seguro": "6,05", "SVI": "2,42", "taxaEmbarqueAdicionais": "5,00",
                         "valorTotal": "139,47", "desconto": "0,00", "valorAPagar": "139,47"},
             "passageiros": []}
        """.trimIndent()
        val bilhete = json.decodeFromString(BilheteMapeadoDto.serializer(), body).toDomain()
        val v = bilhete.valores
        assertEquals(
            listOf("tarifa", "taxaEmbarque", "taxaAdicional", "seguro", "SVI", "taxaEmbarqueAdicionais"),
            v.linhas.map { it.chave },
        )
        assertEquals("Taxa de serviço", v.linhas.single { it.chave == "SVI" }.rotulo)
        assertEquals("Seguro", v.linhas.single { it.chave == "seguro" }.rotulo)
        assertEquals("6,05", v.valor("seguro"))
        assertEquals("139,47", v.valorTotal)
        assertEquals("0,00", v.desconto)
        assertEquals("139,47", v.valorAPagar)
    }

    @Test
    fun `valores - bilhete antigo sem seguro e sem valores`() {
        val antigo = json.decodeFromString(
            BilheteMapeadoDto.serializer(),
            """{"valores": {"tarifa": "100,00", "taxaEmbarque": "5,00", "valorTotal": "105,00", "desconto": "0,00", "valorAPagar": "105,00"}}""",
        ).toDomain()
        assertEquals(listOf("tarifa", "taxaEmbarque"), antigo.valores.linhas.map { it.chave })
        assertEquals("", antigo.valores.valor("seguro"))

        val vazio = json.decodeFromString(BilheteMapeadoDto.serializer(), """{"valores": []}""").toDomain()
        assertEquals(0, vazio.valores.linhas.size)
        assertEquals("", vazio.valores.valorTotal)
    }
    // ---- Resposta real de `GET api/passagens/1994111/bilhete-mapeado` (pedido 92195), pdf417 encurtado ----

    private val bilheteReal = """
        {"invoice":null,"pdf417":"data:image/png;base64, iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==",
         "agencia":{"cnpj":"08.464.939/0001-19","nome":"YJARA VIAGENS","endereco":"R. Araguarina, 2, Santíssimo, Santarém, PA","endereco_1":"R. Araguarina, 2","endereco_2":"Santíssimo, Santarém, PA"},
         "empresa":{"nome":"ANNA KAROLINE TRANSPORTE DE CARGAS E PASSAGEIROS EIRELI","cnpj_cpf":"15.095.890/0001-30","ie":"153633085","endereco":"Av. Tapajós, 1239, Aldeia, Santarém, PA","endereco_1":"Av. Tapajós, 1239","endereco_2":"Aldeia, , "},
         "embarcacao":{"nome":"NM ANNA KAROLINE II"},
         "trecho":{"portoOrigem":"TERMINAL HIDROVIÁRIO DE SANTARÉM","municipioOrigem":"SANTARÉM (PA)","municipioDestino":"MANAUS (AM)"},
         "viagem":{"linha":"Santarém x Manaus","tipo":"Convencional com sanitário"},
         "embarque":{"data":"10/12/26","horario":"12:00","observacao":""},
         "comodo":"(Rede: Rede2)",
         "valores":{"tarifa":"200,00","taxaEmbarque":"9,00","taxaAdicional":"0,00","seguro":"7,50","SVI":"10,00","valorTotal":"226,50","desconto":"0,00","valorAPagar":"226,50"},
         "formasPagamento":{"Dinheiro":"226,50"},"troco":"0,00",
         "passageiros":["PASSAGEIRO: DOC 52998224725 - TESTE TOTEM LOCAL - NASC: 15/05/1990"],
         "bilhete":"BP-e nº 000002169 Série 000 05/12/2026 20:31:40",
         "homologacao":"EMITIDA EM HOMOLOGAÇÃO - SEM VALIDADE",
         "codigoBarras":"PDF417: Yjara Viagens-1994111-Z6NM7KD7QD",
         "validacao":"Para verificar a autenticidade desta passagem acesse https://techrios.online/informacoes informando o código de verificação: 40bf192f939e25cac92c20310d1ea953",
         "tributos":"Tributos Totais Incidentes (Lei Federal 12.741/2012): R$ 35,53",
         "observacoes":["Compre pelo Whatsapp (93) 99150-2470","Dúvidas? Entre em contato com (93) 99219-7581"]}
    """.trimIndent()

    private val voucher = """
        {"tipo":"voucher","parceiro":"Parceiro X","codigo":"VCH-123","passageiro":"TESTE TOTEM LOCAL",
         "trecho":"Santarém x Manaus","data":"10/12/26","nbpe":"000002169","barcode":"VCH-123"}
    """.trimIndent()

    private fun parse(body: String) = parseBilheteMapeado(json.parseToJsonElement(body), json)

    @Test
    fun `resposta real - array com so o bilhete`() {
        val b = parse("[$bilheteReal]")
        assertEquals("NM ANNA KAROLINE II", b.embarcacao.nome)
        assertEquals(listOf("tarifa", "taxaEmbarque", "taxaAdicional", "seguro", "SVI"), b.valores.linhas.map { it.chave })
        assertEquals(listOf("200,00", "9,00", "0,00", "7,50", "10,00"), b.valores.linhas.map { it.valor })
        assertEquals("226,50", b.valores.valorTotal)
        assertEquals("0,00", b.valores.desconto)
        assertEquals("226,50", b.valores.valorAPagar)
        assertEquals(mapOf("Dinheiro" to "226,50"), b.formasPagamento)
        assertEquals("0,00", b.troco)
        assertEquals("EMITIDA EM HOMOLOGAÇÃO - SEM VALIDADE", b.homologacao)
        assertEquals("BP-e nº 000002169 Série 000 05/12/2026 20:31:40", b.bilhete)
        assertNotNull(b.pdf417)
        assertNull(b.voucher)
    }

    @Test
    fun `resposta real - bilhete e voucher, em qualquer ordem`() {
        listOf("[$bilheteReal,$voucher]", "[$voucher,$bilheteReal]").forEach { body ->
            val b = parse(body)
            assertEquals("BP-e nº 000002169 Série 000 05/12/2026 20:31:40", b.bilhete)
            val v = b.voucher!!
            assertEquals("Parceiro X", v.parceiro)
            assertEquals("VCH-123", v.codigo)
            assertEquals("000002169", v.nbpe)
        }
    }

    @Test
    fun `backend antigo - objeto puro`() {
        val b = parse(bilheteReal)
        assertEquals("226,50", b.valores.valorAPagar)
        assertNull(b.voucher)
    }

    @Test
    fun `formasPagamento vazio vem como array e e ignorado`() {
        val b = parse("""[{"valores":{"tarifa":"10,00","valorTotal":"10,00","desconto":"0,00","valorAPagar":"10,00"},"formasPagamento":[],"troco":"0,00"}]""")
        assertTrue(b.formasPagamento.isEmpty())
        assertEquals("10,00", b.valores.valorAPagar)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `array sem bilhete falha (vira erro tratado no callRaw)`() {
        parse("[$voucher]")
    }

    @Test
    fun `linha zerada e obrigatoria`() {
        val linhas = parse("[$bilheteReal]").valores.linhas.associateBy { it.chave }
        assertTrue(linhas.getValue("taxaAdicional").zerada)
        assertTrue(!linhas.getValue("seguro").zerada)
        assertTrue(linhas.getValue("tarifa").obrigatoria)
        assertTrue(!linhas.getValue("taxaAdicional").obrigatoria)
    }

    @Test
    fun `onibus - itens com mapa e pendente`() {
        val body = """
            [
              {"item_id": 134, "pronto": true, "mapa": {
                "tipo": "onibus",
                "trecho": {"portoOrigem": "Boa Vista, RR", "portoDestino": "Manaus, AM"},
                "onibus": {"prefixo": "AMRR0028005", "plataforma": "", "classe": "SEMILEITO"},
                "comodo": "Poltrona 18",
                "valores": {"tarifa": "292,08", "taxaEmbarque": "7,92", "valorTotal": "300,00", "desconto": "58,00", "valorAPagar": "242,00"},
                "formasPagamento": {"Pagamento": "242,00"},
                "convenio": "TIPO DE DESCONTO: Tarifa promocional",
                "retorno": {"consulta": "Consulte...", "chave_acesso": "14261134805903000161631060000268061000268072"},
                "qrcode": "https://dfe-portal.svrs.rs.gov.br/bpe/qrCode?chBPe=1426&tpAmb=1",
                "qrcodeEmbarque": "1426113480590300016163106"
              }},
              {"item_id": 135, "pronto": false, "mapa": null}
            ]
        """.trimIndent()
        val itens = json.decodeFromString(
            kotlinx.serialization.builtins.ListSerializer(BilheteOnibusItemDto.serializer()),
            body,
        ).map { it.toDomain() }
        assertEquals(2, itens.size)
        assertNotNull(itens[0].bilhete)
        val b = itens[0].bilhete!!
        assertTrue(itens[0].pronto)
        assertTrue(b.ehOnibus)
        assertEquals("Manaus, AM", b.trecho.portoDestino)
        assertEquals("AMRR0028005", b.onibus?.prefixo)
        assertEquals("14261134805903000161631060000268061000268072", b.retorno.chaveAcesso)
        assertEquals("1426113480590300016163106", b.qrcodeEmbarque)
        assertEquals("242,00", b.valores.valorAPagar)
        assertTrue(!itens[1].pronto)
        assertNull(itens[1].bilhete)
    }

    /**
     * Mapa do barco no pagamento real (Pix/maquininha), quando o BP-e foi emitido na SEFAZ — formato
     * de techrios `Impressora::mapearBilheteBPe`: `retorno` objeto, `qrcode`, `homologacao`,
     * `comprador`, `rastreio` (objeto, ignorado), `invoice` numérico, agência com campos nulos.
     */
    @Test
    fun `barco com BP-e emitido - retorno, qrcode e homologacao`() {
        val body = """
            [{"logo": "https://x/storage/logo.png", "invoice": 123456,
              "pdf417": "data:image/png;base64, AAAA",
              "agencia": {"cnpj": null, "nome": "AG", "endereco": null, "endereco_1": ", ", "endereco_2": ", , "},
              "empresa": {"nome": "EMP", "cnpj_cpf": "123", "ie": null, "endereco": "R", "endereco_1": "a", "endereco_2": "b"},
              "embarcacao": {"nome": "BARCO"},
              "trecho": {"portoOrigem": "P", "municipioOrigem": "MANAUS (AM)", "municipioDestino": "PARINTINS (AM)"},
              "viagem": {"linha": "Manaus x Parintins", "tipo": "Convencional com sanitário"},
              "embarque": {"data": "10/12/26", "horario": "12:00", "observacao": ""},
              "comodo": "(Rede 1)",
              "valores": {"tarifa": "100,00", "taxaEmbarque": "5,00", "taxaAdicional": "0,00",
                          "valorTotal": "105,00", "desconto": "0,00", "valorAPagar": "105,00"},
              "formasPagamento": {"Pix": "105,00"}, "troco": "0,00",
              "passageiros": ["PASSAGEIRO: DOC 1 - FULANO"],
              "comprador": "COMPRADOR: DOC 1 - FULANO",
              "bilhete": "BP-e nº 000000001 Série 000 10/12/2026 12:00:00",
              "retorno": {"consulta": "Consulte pela Chave de Acesso em https://dfe-portal.svrs.rs.gov.br/BPE/Consulta",
                          "chave_acesso": "1326 1212 3456", "ambiente": "EMITIDO EM AMBIENTE DE HOMOLOGAÇÃO - SEM VALOR FISCAL",
                          "contingencia": "EMITIDA EM CONTINGÊNCIA - Pendente de autorização"},
              "homologacao": "EMITIDA EM HOMOLOGAÇÃO - SEM VALIDADE",
              "codigoBarras": "PDF417: x",
              "qrcode": "https://dfe-portal.svrs.rs.gov.br/bpe/qrCode?chBPe=13261212&tpAmb=2",
              "rastreio": {"codigo": "ABC", "url": "https://r", "texto": "t"},
              "validacao": "v", "tributos": "t", "observacoes": ["o1", "o2"]},
             {"tipo": "voucher", "parceiro": "P", "codigo": "C"}]
        """.trimIndent()
        val bilhete = parseBilheteMapeado(json.parseToJsonElement(body), json)
        assertEquals("1326 1212 3456", bilhete.retorno.chaveAcesso)
        assertTrue(bilhete.qrcode.startsWith("https://dfe-portal"))
        assertEquals("EMITIDA EM HOMOLOGAÇÃO - SEM VALIDADE", bilhete.homologacao)
        assertEquals(mapOf("Pix" to "105,00"), bilhete.formasPagamento)
        assertEquals("", bilhete.agencia.cnpj)
        assertTrue(!bilhete.ehOnibus)
        assertNotNull(bilhete.voucher)
        assertEquals("ABC", bilhete.rastreio?.codigo)
        assertEquals("https://r", bilhete.rastreio?.url)
    }

    @Test
    fun `barco sem rastreio - campo ausente vira null`() {
        val b = parse("""[{"valores":{"tarifa":"10,00","valorTotal":"10,00","desconto":"0,00","valorAPagar":"10,00"},"rastreio":{"codigo":null,"url":""}}]""")
        assertEquals(null, b.rastreio)
    }

    @Test
    fun `voucher no formato do backend - parceiro e passageiro como objeto`() {
        // Formato real visto na developer (pedido 29279): quebrava o parse do bilhete inteiro.
        val body = """
            [{"empresa": {"nome": "E"}, "passageiros": ["P"], "bilhete": "BP-e 1"},
             {"tipo": "voucher",
              "parceiro": {"nome": "PRAÇA DE ALIMENTAÇÃO PIER TAPAJÓS", "endereco": "Av. Tocantins, 467",
                           "telefone": "(93) 99120-4052", "site": null},
              "codigo": "TAPA10",
              "passageiro": {"nome": "FULANO DE TAL", "doc": "123.456.789-00"},
              "trecho": "SANTAREM x MANAUS", "data": "10/12/2026 12:00",
              "nbpe": 2169, "barcode": "VC-ABCD1234"}]
        """.trimIndent()
        val v = parseBilheteMapeado(json.parseToJsonElement(body), json).voucher
        assertNotNull(v)
        v!!
        assertEquals("PRAÇA DE ALIMENTAÇÃO PIER TAPAJÓS", v.parceiro)
        assertEquals("Av. Tocantins, 467", v.parceiroEndereco)
        assertEquals("(93) 99120-4052", v.parceiroTelefone)
        assertEquals("FULANO DE TAL", v.passageiro)
        assertEquals("123.456.789-00", v.passageiroDoc)
        assertEquals("2169", v.nbpe)
        assertEquals("VC-ABCD1234", v.barcode)
    }

    @Test
    fun `voucher com formato inesperado nao impede o bilhete`() {
        val body = """
            [{"empresa": {"nome": "E"}, "bilhete": "BP-e 1"},
             {"tipo": "voucher", "codigo": {"x": 1}}]
        """.trimIndent()
        val bilhete = parseBilheteMapeado(json.parseToJsonElement(body), json)
        assertEquals("BP-e 1", bilhete.bilhete)
        assertEquals(null, bilhete.voucher)
    }
}
