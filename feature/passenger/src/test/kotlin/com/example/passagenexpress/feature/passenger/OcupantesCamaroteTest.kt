package com.example.passagenexpress.feature.passenger

import com.example.passagenexpress.core.domain.model.CobrancaCamarote
import com.example.passagenexpress.core.domain.model.Comodo
import com.example.passagenexpress.core.domain.model.PrecoOcupante
import com.example.passagenexpress.core.domain.model.SeguroOferta
import com.example.passagenexpress.core.domain.model.TipoOcupante
import com.example.passagenexpress.feature.passenger.navigation.ComodoPayload
import com.example.passagenexpress.feature.passenger.navigation.InicioVendaNavPayload
import com.example.passagenexpress.feature.passenger.navigation.PassengerNavJson
import com.example.passagenexpress.feature.passenger.navigation.toPayload
import org.junit.Assert.assertEquals
import org.junit.Test

/** Posição/tarifa dos ocupantes do camarote na tela de passageiros. */
class OcupantesCamaroteTest {

    private val camarote = Comodo(
        id = 321, numeracao = 1, nome = "C1", linha = null, coluna = null, isOcupado = false,
        tipoComodidadeId = 4, valor = 1000.0, quantidade = 2, cobranca = CobrancaCamarote.Passageiro,
        capacidade = 3,
        precosOcupantes = listOf(
            PrecoOcupante(1, TipoOcupante.Titular, 1000.0),
            PrecoOcupante(2, TipoOcupante.Acompanhante, 800.0),
            PrecoOcupante(3, TipoOcupante.Excedente, 150.0),
        ),
    )

    private fun state(vararg skipped: Boolean) = PassengerUiState(
        forms = skipped.map { PassageiroForm(comodo = camarote, skipped = it) },
        valorTitularPorComodo = mapOf(321L to 1000.0),
    )

    @Test
    fun `todos ativos - titular, acompanhante e excedente com a tarifa da posicao`() {
        val s = state(false, false, false)
        assertEquals(listOf(1000.0, 800.0, 150.0), s.forms.indices.map { s.precoOcupante(it) })
        assertEquals(TipoOcupante.Excedente, s.tipoOcupante(2))
    }

    @Test
    fun `acompanhante removido - excedente readicionado ocupa a posicao 2`() {
        val s = state(false, true, false)
        // O servidor numera pelos itens enviados: o 3º card vira a posição 2 (acompanhante).
        assertEquals(2, s.posicaoNoComodo(2))
        assertEquals(TipoOcupante.Acompanhante, s.tipoOcupante(2))
        assertEquals(800.0, s.precoOcupante(2), 0.0)
    }

    @Test
    fun `seguro percentual usa a tarifa de cada ocupante, gratuito usa o valor cheio`() {
        val seguro = SeguroOferta(id = 1, valor = null, percentual = 10.0)
        val forms = listOf(false, false, false).map {
            PassageiroForm(comodo = camarote, skipped = it, documentoDisplay = "000.000.000-00")
        }
        val porPassageiro = PassengerUiState(
            seguro = seguro, forms = forms,
            valorTitularPorComodo = mapOf(321L to 1000.0),
            valoresSeguroPorComodo = mapOf(321L to 100.0),
        )
        // 10% de 1000 + 800 + 150 (backend: base = tarifa do ocupante pagante).
        assertEquals(195.0, porPassageiro.valorSeguro, 0.001)

        val porCamarote = porPassageiro.copy(
            forms = forms.map { it.copy(comodo = camarote.copy(cobranca = CobrancaCamarote.Camarote, precosOcupantes = emptyList())) },
        )
        // Acompanhantes gratuitos: base = valor cheio do camarote para cada um.
        assertEquals(300.0, porCamarote.valorSeguro, 0.001)
    }

    @Test
    fun `campos novos sobrevivem a navegacao`() {
        val payload = ComodoPayload(
            id = 321, tipoComodidadeId = 4, valor = 1000.0, quantidade = 2,
            cobranca = CobrancaCamarote.Passageiro, capacidade = 3,
            precosOcupantes = camarote.precosOcupantes.map { it.toPayload() },
        )
        val raw = PassengerNavJson.encodeToString(
            InicioVendaNavPayload.serializer(),
            InicioVendaNavPayload(trechoId = 1, comodos = listOf(payload), formasPagamento = emptyList()),
        )
        val back = PassengerNavJson.decodeFromString(InicioVendaNavPayload.serializer(), raw).toDomain().comodos.single()
        assertEquals(camarote.copy(nome = null, numeracao = null), back)
    }
}
