package com.example.passagenexpress.core.domain.model.onibus

import com.example.passagenexpress.core.domain.model.Modalidade
import com.example.passagenexpress.core.domain.model.TotemConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnibusModelTest {

    @Test
    fun `preco exibido soma 13 por cento como o site`() {
        assertEquals(214.69, PrecoOnibus.comTaxa(189.99), 0.001)
        assertEquals(0.0, PrecoOnibus.comTaxa(0.0), 0.0)
    }

    @Test
    fun `preco exibido usa a taxa do tema`() {
        assertEquals(114.0, PrecoOnibus.comTaxa(100.0, 0.14), 0.001)
        assertEquals(100.0, PrecoOnibus.comTaxa(100.0, 0.0), 0.001)
    }

    @Test
    fun `percentual do tema vira fracao e invalido vira null`() {
        assertEquals(0.14, PrecoOnibus.taxaDePercentual(14.0)!!, 0.0001)
        assertEquals(0.0, PrecoOnibus.taxaDePercentual(0.0)!!, 0.0)
        assertEquals(null, PrecoOnibus.taxaDePercentual(null))
        assertEquals(null, PrecoOnibus.taxaDePercentual(-1.0))
        assertEquals(null, PrecoOnibus.taxaDePercentual(150.0))
        assertEquals(null, PrecoOnibus.taxaDePercentual(Double.NaN))
    }

    @Test
    fun `opcoes de terminal - cidade com varios terminais poe a rodoviaria primeiro e o agregado no fim`() {
        val terminais = listOf(
            Terminal(1, "Sao Paulo, SP - TODOS", "SP", "São Paulo", null, "sao-paulo-sp-todos", "sao-paulo-sp-todos"),
            Terminal(4014, "Sao Paulo, SP - Barra Funda", "SP", "São Paulo", "Barra Funda", "sao-paulo-barra-funda-sp", "sao-paulo-sp-todos"),
            Terminal(4017, "Sao Paulo, SP - Tiete", "SP", "São Paulo", "Rodoviária do Tietê", "sao-paulo-tiete-sp", "sao-paulo-sp-todos"),
            Terminal(4017, "Sao Paulo, SP - Tiete", "SP", "São Paulo", "Rodoviária do Tietê", "sao-paulo-tiete-sp", "sao-paulo-sp-todos"),
        )
        val opcoes = terminais.toOpcoes { cidade, uf -> "Todos de $cidade - $uf" }
        assertEquals(
            listOf("sao-paulo-tiete-sp", "sao-paulo-barra-funda-sp", "sao-paulo-sp-todos"),
            opcoes.map { it.slug },
        )
        assertTrue(opcoes.first().principal)
        assertFalse(opcoes[1].principal)
        assertEquals("Todos de São Paulo - SP", opcoes.last().nome)
    }

    @Test
    fun `opcoes de terminal - cidade com um terminal vira uma opcao so com o nome da cidade`() {
        val terminais = listOf(
            Terminal(10, "Santarem, PA - TODOS", "PA", "Santarém", null, "santarem-pa-todos", "santarem-pa-todos"),
            Terminal(11, "Santarem, PA - Rodoviaria", "PA", "Santarém", "Terminal Rodoviário de Santarém", "santarem-rodoviaria-pa", "santarem-pa-todos"),
            Terminal(20, "Itaituba, PA", "PA", "Itaituba", null, "itaituba-pa-todos", "itaituba-pa-todos"),
        )
        val opcoes = terminais.toOpcoes { cidade, uf -> "Todos de $cidade - $uf" }
        assertEquals(
            listOf(
                LocalOnibus("santarem-rodoviaria-pa", "Santarém - PA"),
                // Só o agregado da cidade: usa o slug dele, rotulado com a cidade.
                LocalOnibus("itaituba-pa-todos", "Itaituba - PA"),
            ),
            opcoes,
        )
    }

    @Test
    fun `opcoes de terminal - item da cidade usa o slug proprio e nao o todos`() {
        // Payload real: com "itaituba-pa-todos" a API devolvia viagens pra Moraes de Almeida (Itaituba).
        val terminais = listOf(
            Terminal(7647, "Moraes de Almeida (Itaituba), PA", "PA", "Moraes de Almeida", "Moraes De Almeida (Itaituba) - Rodoviária", "moraes-de-almeida-itaituba-pa", "moraes-de-almeida-pa-todos"),
            Terminal(6339, "Itaituba, PA", "PA", "Itaituba", null, "itaituba-pa", "itaituba-pa-todos"),
        )
        val opcoes = terminais.toOpcoes { cidade, uf -> "Todos de $cidade - $uf" }
        assertEquals(listOf("moraes-de-almeida-itaituba-pa", "itaituba-pa"), opcoes.map { it.slug })
    }

    @Test
    fun `opcoes de terminal - sem rodoviaria no nome o primeiro terminal e o principal`() {
        val terminais = listOf(
            Terminal(1, "X", "AM", "Manaus", "Terminal Norte", "manaus-norte-am", "manaus-am-todos"),
            Terminal(2, "Y", "AM", "Manaus", "Terminal Sul", "manaus-sul-am", "manaus-am-todos"),
        )
        val opcoes = terminais.toOpcoes { cidade, uf -> "Todos de $cidade - $uf" }
        assertEquals(listOf("manaus-norte-am", "manaus-sul-am", "manaus-am-todos"), opcoes.map { it.slug })
        assertTrue(opcoes.first().principal)
    }

    @Test
    fun `totem so hidro continua com a regra antiga de porto ou embarcacao`() {
        val base = TotemConfig.Empty.copy(setupComplete = true)
        assertFalse(base.isOperacional)
        assertTrue(base.copy(portoSlug = "porto-x").isOperacional)
        assertTrue(base.copy(embarcacaoId = 7L).isOperacional)
    }

    @Test
    fun `cada modalidade ativa exige sua origem`() {
        val rodo = TotemConfig.Empty.copy(setupComplete = true, modalidades = setOf(Modalidade.Rodoviario))
        assertFalse(rodo.isOperacional)
        assertTrue(rodo.copy(terminalSlug = "manaus-am").isOperacional)

        val ambas = rodo.copy(modalidades = setOf(Modalidade.Hidroviario, Modalidade.Rodoviario), terminalSlug = "manaus-am")
        assertFalse(ambas.isOperacional) // falta porto/embarcação
        assertTrue(ambas.copy(portoSlug = "porto-x").isOperacional)

        assertFalse(rodo.copy(modalidades = emptySet(), terminalSlug = "manaus-am").isOperacional)
    }
}
