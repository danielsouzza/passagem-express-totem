package com.example.passagenexpress.core.data.remote.dto

import com.example.passagenexpress.core.domain.model.ItemPedido
import com.example.passagenexpress.core.domain.model.Passageiro
import com.example.passagenexpress.core.domain.model.PedidoStatus
import com.example.passagenexpress.core.domain.model.TipoDocumento
import com.example.passagenexpress.core.domain.repository.NovoPedido
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Shape de `PedidoRepository::formatPedido` e de `api/reservas/comecar-venda` (techrios). */
class PedidoDtoTest {

    // Mesma configuração do NetworkJson usado pelo Retrofit.
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    @Test
    fun `pedido - total com seguro e taxa de servico vem do backend como numero`() {
        val body = """
            {"id": 987, "id_hash": "x", "total": 1234.56, "valor_seguro": 12.5, "valor_taxa_servico": 22.06,
             "status": "Em venda",
             "passagens_agrupadas": [
               {"trecho": {"id": 1}, "seguro": {"id": 3, "valor": null, "percentual": 5.0, "descricao": "Seguro viagem"},
                "taxa_servico": {"id": 9, "nome": "Taxa de serviço", "tipo": "percentual", "valor": 2.0},
                "passagem_pedidos": []}
             ]}
        """.trimIndent()
        val dto = json.decodeFromString(PedidoDto.serializer(), body)
        val pedido = dto.toDomain()
        assertEquals(1234.56, pedido.total, 0.0001)
        assertEquals(12.5, pedido.valorSeguro, 0.0001)
        assertEquals(22.06, pedido.valorTaxaServico, 0.0001)
        val grupo = dto.passagensAgrupadas.single()
        assertEquals(5.0, grupo.seguro!!.toDomain().percentual!!, 0.0)
        assertNull(grupo.seguro!!.toDomain().valor)
        assertTrue(grupo.taxaServico!!.toDomain().percentual)
    }

    @Test
    fun `pedido - sem seguro nem taxa`() {
        val dto = json.decodeFromString(
            PedidoDto.serializer(),
            """{"id": 1, "total": 100, "valor_seguro": 0, "valor_taxa_servico": 0, "passagens_agrupadas": [{"seguro": null, "taxa_servico": null}]}""",
        )
        val pedido = dto.toDomain()
        assertEquals(100.0, pedido.total, 0.0)
        assertEquals(0.0, pedido.valorSeguro, 0.0)
        assertNull(dto.passagensAgrupadas.single().seguro)
        assertNull(dto.passagensAgrupadas.single().taxaServico)
    }

    @Test
    fun `comecar-venda - seguro fixo e taxa fixa da perna`() {
        val dto = json.decodeFromString(
            IniciarVendaDataDto.serializer(),
            """{"comodos": [], "seguro": {"id": 2, "valor": 4.9, "percentual": null, "descricao": "Apólice"},
               "taxa_servico": {"id": 1, "nome": "Taxa", "tipo": "fixo", "valor": 3}}""",
        )
        val seguro = dto.seguro!!.toDomain()
        assertEquals(4.9, seguro.valor!!, 0.0)
        assertEquals(4.9, seguro.valorPara(200.0), 0.0)
        val taxa = dto.taxaServico!!.toDomain()
        assertFalse(taxa.percentual)
        assertEquals(3.0, taxa.valor, 0.0)
    }

    @Test
    fun `request - seguro por passageiro vai em dataComodos`() {
        val passageiro = Passageiro(
            nome = "Maria Silva", cpf = "52998224725", telefone = "92999999999",
            email = null, dataNascimento = null, tipoDocumento = TipoDocumento.CPF,
        )
        val novo = NovoPedido(
            trechoId = 1, viagemId = 2, dataHora = "01/01/2027", totalPassagens = 100.0,
            totalTaxas = 10.0, total = 110.0, contato = passageiro,
            itens = listOf(
                ItemPedido(comodoId = 5, tipoComodidadeId = 1, passageiro = passageiro, valor = 100.0, taxaEmbarque = 10.0, seguro = true),
                ItemPedido(comodoId = 6, tipoComodidadeId = 1, passageiro = passageiro, valor = 100.0, taxaEmbarque = 10.0),
            ),
        )
        val encoded = json.parseToJsonElement(json.encodeToString(CriarPedidoRequestDto.serializer(), novo.toDto()))
        val itens = encoded.jsonObject["dataComodos"]!!.jsonArray
        assertTrue(itens[0].jsonObject["seguro"]!!.jsonPrimitive.boolean)
        assertFalse(itens[1].jsonObject["seguro"]!!.jsonPrimitive.boolean)
        assertNotNull(encoded.jsonObject["total"])
    }
    @Test
    fun `status pago - usa passageiro_viagem_id da passagem, nunca o do contato nem o id`() {
        val body = """
            {"id": 92195, "total": 226.5, "valor_seguro": 7.5, "valor_taxa_servico": 10, "status": "Pago",
             "contato": {"id": 95576, "passageiro_viagem_id": "0", "pedido_id": 92195},
             "passagens_agrupadas": [{"seguro": null, "taxa_servico": null, "passagem_pedidos": [
               {"id": 128675, "passageiro_viagem_id": 1994111, "valor": 200, "taxa_embarque": 9,
                "passageiro": {"nome": "Teste totem local"}},
               {"id": 128676, "passageiro_viagem_id": 0, "passageiro": {"nome": "Sem id"}},
               {"id": 128677, "passageiro_viagem_id": null},
               {"id": 128678, "passageiro_viagem_id": "1994112"}
             ]}],
             "onibus": null}
        """.trimIndent()
        val dto = json.decodeFromString(StatusResponseDto.serializer(), body)
        assertEquals(PedidoStatus.Pago, parsePedidoStatus(dto.status))
        val passagens = dto.toPassagens()
        assertEquals(listOf(1994111L, 1994112L), passagens.map { it.id })
        assertEquals("Teste totem local", passagens.first().passageiroNome)
    }

    @Test
    fun `pedido - warning de valor ajustado e total do servidor`() {
        val body = """
            {"id": 9876, "id_hash": "abc123", "total": 1030.0,
             "passagens_agrupadas": [{"passagem_pedidos": [
               {"comodo_id": 321, "posicao_no_comodo": 0, "valor": 600, "tipo_ocupante": "titular", "comodo": {"id": 321, "quantidade": 2}},
               {"comodo_id": 321, "posicao_no_comodo": 2, "valor": 100, "tipo_ocupante": "excedente", "comodo": {"id": 321, "quantidade": 2}}
             ]}],
             "warning": "O valor de Acompanhante Silva no camarote foi ajustado para R$ 300,00."}
        """.trimIndent()
        val pedido = json.decodeFromString(PedidoDto.serializer(), body).toDomain()
        assertEquals(1030.0, pedido.total, 0.0)
        assertEquals("O valor de Acompanhante Silva no camarote foi ajustado para R$ 300,00.", pedido.warning)
        val status = json.decodeFromString(StatusResponseDto.serializer(), body)
        assertEquals("excedente", status.passagensAgrupadas.single().passagemPedidos.last().tipoOcupante)
    }

    @Test
    fun `pedido - warning null ou vazio vira null`() {
        assertNull(json.decodeFromString(PedidoDto.serializer(), """{"id": 1, "warning": null}""").toDomain().warning)
        assertNull(json.decodeFromString(PedidoDto.serializer(), """{"id": 1, "warning": "  "}""").toDomain().warning)
        assertNull(json.decodeFromString(PedidoDto.serializer(), """{"id": 1}""").toDomain().warning)
    }
}
