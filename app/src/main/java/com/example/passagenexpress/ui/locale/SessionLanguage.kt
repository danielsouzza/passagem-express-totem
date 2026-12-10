package com.example.passagenexpress.ui.locale

import com.example.passagenexpress.core.domain.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Idioma escolhido pelo cliente durante a compra (botão PT/EN do topo).
 *
 * Fica só em memória: o idioma padrão salvo na configuração do totem não muda. Ao voltar para a
 * home (fim da compra, cancelar ou inatividade) o app chama [reset] e o próximo cliente começa no
 * idioma padrão.
 */
@Singleton
class SessionLanguage @Inject constructor() {
    private val override = MutableStateFlow<AppLanguage?>(null)
    val value: StateFlow<AppLanguage?> = override.asStateFlow()

    fun set(language: AppLanguage) {
        override.value = language
    }

    fun reset() {
        override.value = null
    }
}
