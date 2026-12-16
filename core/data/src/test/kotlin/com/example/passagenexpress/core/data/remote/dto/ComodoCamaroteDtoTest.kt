package com.example.passagenexpress.core.data.remote.dto

import com.example.passagenexpress.core.domain.model.CobrancaCamarote
import com.example.passagenexpress.core.domain.model.TipoOcupante
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Campos do camarote por passageiro/excedente em `/api/comodos/poltronas|camarotes` e `comecar-venda` (techrios). */
class ComodoCamaroteDtoTest {

    // Mesma configuração do NetworkJson usado pelo Retrofit.
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    @Test
    fun `camarote por passageiro com excedente`() {
        val body = """
            {"success": true, "data": {"4": [{
              "id": 321, "tipo_comodidade_id": 4, "quantidade": 3, "sem_limite": false,
              "cobranca": "passageiro", "aceita_excedente": true, "max_excedentes": 1,
              "comodo_trechos": {"valor": 1000, "valor_excedente": 150},
              "capacidade": 4,
              "excedente": {"aceita": true, "max": 1, "valor": 150},
              "precos_ocupantes": [
                {"ocupante": 1, "tipo": "titular", "valor": 1000},
                {"ocupante": 2, "tipo": "acompanhante", "valor": 800.5},
                {"ocupante": 3, "tipo": "acompanhante", "valor": 1000},
                {"ocupante": 4, "tipo": "excedente", "valor": 150}
              ]
            }]}, "message": "ok"}
        """.trimIndent()
        val env = json.decodeFromString(ApiEnvelopeComodos.serializer(), body)
        val c = env.data.byTipo.getValue("4").single().toDomain()
        assertEquals(CobrancaCamarote.Passageiro, c.cobranca)
        assertEquals(4, c.capacidade)
        assertEquals(4, c.ocupantesVendaveis)
        assertTrue(c.excedente!!.ofertado)
        assertEquals(150.0, c.excedente!!.valor!!, 0.0)
        assertEquals(listOf(1000.0, 800.5, 1000.0, 150.0), c.precosOcupantes.map { it.valor })
        assertEquals(TipoOcupante.Excedente, c.precosOcupantes.last().tipo)
        assertEquals(1000.0, c.valor!!, 0.0)
    }

    @Test
    fun `backend antigo sem os campos novos - comportamento legado`() {
        val dto = json.decodeFromString(
            ComodoDto.serializer(),
            """{"id": 5, "tipo_comodidade_id": 4, "quantidade": 2, "comodo_trechos": {"valor": "500.00"}}""",
        )
        val c = dto.toDomain()
        assertEquals(CobrancaCamarote.Camarote, c.cobranca)
        assertNull(c.capacidade)
        assertNull(c.excedente)
        assertTrue(c.precosOcupantes.isEmpty())
        assertEquals(2, c.ocupantesVendaveis)
        assertEquals(0.0, c.precoOcupante(2, 500.0), 0.0)
    }

    @Test
    fun `sem limite - capacidade null e excedente sem valor nao ofertado`() {
        val dto = json.decodeFromString(
            ComodoDto.serializer(),
            """{"id": 6, "tipo_comodidade_id": 4, "quantidade": 2, "cobranca": "camarote", "capacidade": null,
               "excedente": {"aceita": true, "max": 2, "valor": null}, "precos_ocupantes": null}""",
        )
        val c = dto.toDomain()
        assertNull(c.capacidade)
        assertEquals(false, c.excedente!!.ofertado)
        assertTrue(c.precosOcupantes.isEmpty())
    }

    @kotlinx.serialization.Serializable
    private data class ApiEnvelopeComodos(val data: ComodosByTipoDto)
}
