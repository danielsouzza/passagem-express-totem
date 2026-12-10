package com.example.passagenexpress.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.passagenexpress.core.common.coroutine.AppScope
import com.example.passagenexpress.core.domain.model.AppLanguage
import com.example.passagenexpress.core.domain.usecase.CancelarPedidosEmAbertoUseCase
import com.example.passagenexpress.core.domain.usecase.ObservarTotemConfigUseCase
import com.example.passagenexpress.ui.locale.SessionLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TotemRootViewModel @Inject constructor(
    observarTotemConfig: ObservarTotemConfigUseCase,
    private val sessionLanguage: SessionLanguage,
    private val cancelarPedidosEmAberto: CancelarPedidosEmAbertoUseCase,
) : ViewModel() {

    private val config = observarTotemConfig()

    val rootDestination: StateFlow<RootDestination> = config
        .map { config ->
            // Setup vale se concluído E cada modalidade ativa tem sua origem: hidroviário precisa
            // de porto (em terra) ou embarcação (a bordo); rodoviário, do terminal. Totem só-hidro
            // segue a regra de sempre (porto ou embarcação).
            if (config.isOperacional) RootDestination.Idle else RootDestination.Setup
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = RootDestination.Loading,
        )

    // Idioma da compra (PT/EN do topo) por cima do padrão do totem.
    val language: StateFlow<AppLanguage> = combine(config, sessionLanguage.value) { config, escolhido ->
        escolhido ?: config.defaultLanguage
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppLanguage.PtBr,
        )

    /** Volta ao idioma padrão do totem (chamado ao chegar na home). */
    fun resetSessionLanguage() = sessionLanguage.reset()

    /**
     * Chegou na home: cancela no backend pedido que ficou sem pagamento (Cancelar, inatividade,
     * Pix expirado). Fire-and-forget em [AppScope]; erro é ignorado, nunca aparece pro cliente.
     */
    fun cancelarPedidosEmAberto() {
        AppScope.launch { cancelarPedidosEmAberto.invoke() }
    }
}

sealed interface RootDestination {
    data object Loading : RootDestination
    data object Setup : RootDestination
    data object Idle : RootDestination
}
