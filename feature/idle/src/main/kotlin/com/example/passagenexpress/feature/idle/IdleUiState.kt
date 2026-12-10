package com.example.passagenexpress.feature.idle

import com.example.passagenexpress.core.domain.model.AppLanguage
import com.example.passagenexpress.core.domain.model.Modalidade

data class IdleUiState(
    val portoNome: String = "",
    val defaultLanguage: AppLanguage = AppLanguage.PtBr,
    /** O que o totem vende. Duas modalidades = a home mostra os cards de escolha (sem "Toque para começar"). */
    val modalidades: Set<Modalidade> = setOf(Modalidade.Hidroviario),
) {
    /** Barco e ônibus: a própria home pergunta a modalidade (cards). */
    val escolheModalidade: Boolean get() = modalidades.size > 1

    /** Totem só rodoviário: sem porto/terminal marítimo no rodapé. */
    val somenteRodoviario: Boolean get() = modalidades == setOf(Modalidade.Rodoviario)
}
