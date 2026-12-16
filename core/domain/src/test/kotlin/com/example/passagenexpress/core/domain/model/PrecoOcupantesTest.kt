package com.example.passagenexpress.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** Tarifa por posição do camarote (`precos_ocupantes`, techrios docs/api-camarote.md). */
class PrecoOcupantesTest {

    private val trecho = Trecho(
        id = 10, idViagem = 55, dataEmbarque = LocalDate.of(2026, 12, 20), horario = LocalTime.NOON,
        tempoViagemMinutos = 60, valor = 200.0, taxaDeEmbarque = 10.0, embarcacao = "B",
        poltronaLivre = false, linhas = 0, colunas = 0, tiposComodos = emptyList(),
        municipioOrigem = Municipio("a", "A"), municipioDestino = Municipio("b", "B"),
        desconto = Desconto(id = 7, valor = 50.0),
    )

    private fun camarote(
        id: Long = 321,
        quantidade: Int = 3,
        valor: Double? = 1000.0,
        cobranca: CobrancaCamarote = CobrancaCamarote.Camarote,
        capacidade: Int? = null,
        precos: List<PrecoOcupante> = emptyList(),
    ) = Comodo(
        id = id, numeracao = 1, nome = "Camarote", linha = null, coluna = null, isOcupado = false,
        tipoComodidadeId = 4, valor = valor, quantidade = quantidade, cobranca = cobranca,
        capacidade = capacidade, precosOcupantes = precos,
    )

    private val porPassageiro = camarote(
        cobranca = CobrancaCamarote.Passageiro,
        capacidade = 4,
        precos = listOf(
            PrecoOcupante(1, TipoOcupante.Titular, 1000.0),
            PrecoOcupante(2, TipoOcupante.Acompanhante, 800.0),
            PrecoOcupante(3, TipoOcupante.Acompanhante, 1000.0),
            PrecoOcupante(4, TipoOcupante.Excedente, 150.0),
        ),
    )

    @Test
    fun `legado sem tabela - titular paga o camarote e acompanhantes zero`() {
        val c = camarote()
        assertEquals(listOf(1000.0, 0.0, 0.0), valoresOcupantes(trecho, listOf(c, c, c)))
        assertEquals(3, c.ocupantesVendaveis)
    }

    @Test
    fun `por passageiro - cada posicao com a sua tarifa e excedente`() {
        val c = porPassageiro
        assertEquals(listOf(1000.0, 800.0, 1000.0, 150.0), valoresOcupantes(trecho, List(4) { c }))
        assertEquals(TipoOcupante.Excedente, c.tipoOcupante(4))
        assertEquals(4, c.ocupantesVendaveis)
    }

    @Test
    fun `por camarote com excedente - acompanhante gratis e excedente pago`() {
        val c = camarote(
            quantidade = 2, capacidade = 3,
            precos = listOf(
                PrecoOcupante(1, TipoOcupante.Titular, 600.0),
                PrecoOcupante(2, TipoOcupante.Acompanhante, 0.0),
                PrecoOcupante(3, TipoOcupante.Excedente, 100.0),
            ),
        )
        assertEquals(listOf(600.0, 0.0, 100.0), valoresOcupantes(trecho, List(3) { c }))
    }

    @Test
    fun `sem limite alem da tabela - zero em camarote e titular em passageiro`() {
        val semLimiteCamarote = camarote(quantidade = 1, precos = listOf(PrecoOcupante(1, TipoOcupante.Titular, 500.0)))
        assertEquals(0.0, semLimiteCamarote.precoOcupante(2, 500.0), 0.0)
        val semLimitePassageiro = semLimiteCamarote.copy(cobranca = CobrancaCamarote.Passageiro)
        assertEquals(500.0, semLimitePassageiro.precoOcupante(2, 500.0), 0.0)
    }

    @Test
    fun `posicao conta por comodo na ordem da lista`() {
        val a = camarote(id = 1)
        val b = camarote(id = 2)
        val poltrona = a.copy(id = 9, tipoComodidadeId = 1, quantidade = 1, valor = null)
        assertEquals(listOf(1, 1, 2, 1, 3), listOf(a, b, a, poltrona, a).posicoesNoComodo())
        // Poltrona: preço do trecho com desconto; camarote não recebe o desconto flat.
        assertEquals(listOf(1000.0, 150.0), valoresOcupantes(trecho, listOf(a, poltrona)))
    }

    @Test
    fun `capacidade nula vende ate a lotacao`() {
        assertEquals(3, camarote(capacidade = null).ocupantesVendaveis)
        assertEquals(1, camarote(quantidade = 0).ocupantesVendaveis)
    }
}
