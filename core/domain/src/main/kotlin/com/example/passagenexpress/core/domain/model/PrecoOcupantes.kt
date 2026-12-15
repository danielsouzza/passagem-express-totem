package com.example.passagenexpress.core.domain.model

/**
 * Tarifa (sem taxa de embarque) de cada ocupante, na ordem de [comodos] — uma entrada por
 * passageiro, repetindo o cômodo para cada ocupante do camarote. A posição de cada um é a ordem
 * dos itens com o mesmo cômodo (titular primeiro), como no `POST /api/pedidos`.
 *
 * O titular paga [precoDoComodo]; os demais seguem `precos_ocupantes` (ver [Comodo.precoOcupante]).
 * Sem a tabela (backend antigo), acompanhantes valem 0 — o comportamento de antes.
 */
fun valoresOcupantes(trecho: Trecho, comodos: List<Comodo>): List<Double> {
    val posicoes = comodos.posicoesNoComodo()
    return comodos.mapIndexed { i, c ->
        c.precoOcupante(posicoes[i], trecho.precoDoComodo(c.valor, c.tipoComodidadeId))
    }
}
