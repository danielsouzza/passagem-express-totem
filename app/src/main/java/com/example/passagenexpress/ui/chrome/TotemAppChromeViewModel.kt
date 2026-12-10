package com.example.passagenexpress.ui.chrome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.passagenexpress.core.domain.model.AppLanguage
import com.example.passagenexpress.core.domain.usecase.ObservarTotemConfigUseCase
import com.example.passagenexpress.ui.locale.SessionLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class TotemAppChromeState(
    val portoNome: String = "",
    val language: AppLanguage = AppLanguage.PtBr,
)

@HiltViewModel
class TotemAppChromeViewModel @Inject constructor(
    observarTotemConfig: ObservarTotemConfigUseCase,
    private val sessionLanguage: SessionLanguage,
) : ViewModel() {

    val state: StateFlow<TotemAppChromeState> = combine(
        observarTotemConfig(),
        sessionLanguage.value,
    ) { config, escolhido ->
            TotemAppChromeState(
                // Sem porto (totem a bordo): mostra o nome da embarcação no lugar do porto.
                // Totem só rodoviário: sem local na barra (vazio esconde a pílula de local).
                portoNome = if (config.vendeHidroviario) {
                    config.portoNome.ifEmpty { config.embarcacaoNome }
                } else {
                    ""
                },
                language = escolhido ?: config.defaultLanguage,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TotemAppChromeState(),
        )

    /** Troca só o idioma desta compra; o padrão do totem (configurações) não muda. */
    fun onLanguageChange(language: AppLanguage) {
        sessionLanguage.set(language)
    }
}
