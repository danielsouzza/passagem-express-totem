package com.example.passagenexpress.feature.trip

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.BuscaViagensFiltros
import com.example.passagenexpress.core.domain.model.Trecho
import com.example.passagenexpress.core.domain.usecase.BuscarMunicipiosDestinoUseCase
import com.example.passagenexpress.core.domain.usecase.BuscarViagensUseCase
import com.example.passagenexpress.core.domain.usecase.ObservarTotemConfigUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@HiltViewModel
class TripViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val observarTotemConfig: ObservarTotemConfigUseCase,
    private val buscarViagens: BuscarViagensUseCase,
    private val buscarMunicipiosDestino: BuscarMunicipiosDestinoUseCase,
) : ViewModel() {

    private var destinoSlug: String = savedStateHandle.get<String>(ARG_DESTINO_SLUG).orEmpty()

    private val _uiState = MutableStateFlow(
        TripUiState(
            destinoNome = savedStateHandle.get<String>(ARG_DESTINO_NOME).orEmpty(),
            date = parseDate(savedStateHandle.get<String>(ARG_DATE)),
        )
    )
    val uiState: StateFlow<TripUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        searchJob = viewModelScope.launch { search() }
    }

    fun onPreviousDate() {
        changeDate(_uiState.value.date.minusDays(1))
    }

    fun onNextDate() {
        changeDate(_uiState.value.date.plusDays(1))
    }

    fun onJumpToProximaViagem() {
        val proxima = (_uiState.value.trips as? TripsState.Loaded)?.proximaViagem ?: return
        _uiState.update {
            it.copy(
                date = proxima.dataEmbarque,
                // Sai do irrestrito: senão a busca ignora a data escolhida.
                dataIrrestrita = false,
                trips = TripsState.Loading,
            )
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch { search() }
    }

    fun onRetry() {
        _uiState.update { it.copy(trips = TripsState.Loading) }
        // Cancela a busca anterior: toque duplo ou resposta atrasada não sobrescreve a nova.
        searchJob?.cancel()
        searchJob = viewModelScope.launch { search() }
    }

    /** Modal só de data — não precisa de rede. */
    fun onOpenDateFilter() {
        val current = _uiState.value
        _uiState.update {
            it.copy(
                filterSheet = FilterSheetState.Open(
                    mode = FilterMode.Date,
                    destinations = emptyList(),
                    selectedDestinoSlug = destinoSlug,
                    selectedDestinoNome = current.destinoNome,
                    selectedDate = current.date,
                    visibleMonth = YearMonth.from(current.date),
                )
            )
        }
    }

    /** Modal só de destino — carrega a lista de destinos do porto/origem. */
    fun onOpenDestinoFilter() {
        val current = _uiState.value
        _uiState.update { it.copy(filterSheet = FilterSheetState.Loading) }
        viewModelScope.launch {
            val config = observarTotemConfig().first()
            val portoSlug = config.portoSlug.ifEmpty { null }
            val result = buscarMunicipiosDestino(
                portoSlug = portoSlug,
                municipioOrigemCodigo = null,
            )
            val destinations = (result as? AppResult.Success)?.value.orEmpty()
            val errorMessage = (result as? AppResult.Failure)?.error?.message.orEmpty().takeIf { result is AppResult.Failure }
            _uiState.update {
                it.copy(
                    filterSheet = FilterSheetState.Open(
                        mode = FilterMode.Destino,
                        destinations = destinations,
                        selectedDestinoSlug = destinoSlug,
                        selectedDestinoNome = current.destinoNome,
                        selectedDate = current.date,
                        visibleMonth = YearMonth.from(current.date),
                        error = errorMessage,
                    )
                )
            }
        }
    }

    fun onDismissFilters() {
        _uiState.update { it.copy(filterSheet = FilterSheetState.Hidden) }
    }

    fun onSheetSelectDestino(slug: String, nome: String) {
        _uiState.update {
            val open = it.filterSheet as? FilterSheetState.Open ?: return@update it
            it.copy(filterSheet = open.copy(selectedDestinoSlug = slug, selectedDestinoNome = nome))
        }
    }

    fun onSheetSelectDate(date: LocalDate) {
        _uiState.update {
            val open = it.filterSheet as? FilterSheetState.Open ?: return@update it
            it.copy(
                filterSheet = open.copy(
                    selectedDate = date,
                    visibleMonth = YearMonth.from(date),
                )
            )
        }
    }

    fun onSheetPrevMonth() {
        _uiState.update {
            val open = it.filterSheet as? FilterSheetState.Open ?: return@update it
            it.copy(filterSheet = open.copy(visibleMonth = open.visibleMonth.minusMonths(1)))
        }
    }

    fun onSheetNextMonth() {
        _uiState.update {
            val open = it.filterSheet as? FilterSheetState.Open ?: return@update it
            it.copy(filterSheet = open.copy(visibleMonth = open.visibleMonth.plusMonths(1)))
        }
    }

    fun onApplyFilters() {
        val open = _uiState.value.filterSheet as? FilterSheetState.Open ?: return
        destinoSlug = open.selectedDestinoSlug
        _uiState.update {
            it.copy(
                date = open.selectedDate,
                // Ao filtrar, busca a data escolhida (padrão hoje) + destino — sai do irrestrito.
                dataIrrestrita = false,
                destinoNome = open.selectedDestinoNome,
                trips = TripsState.Loading,
                filterSheet = FilterSheetState.Hidden,
            )
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch { search() }
    }

    private fun changeDate(newDate: LocalDate) {
        if (newDate == _uiState.value.date) return
        _uiState.update {
            it.copy(date = newDate, trips = TripsState.Loading)
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch { search() }
    }

    private suspend fun search() {
        val config = observarTotemConfig().first()
        val portoSlug = config.portoSlug.ifEmpty { null }
        _uiState.update {
            it.copy(origemNome = config.municipioNome.ifEmpty { config.portoNome })
        }

        val filtros = BuscaViagensFiltros(
            portoSlug = portoSlug,
            municipioOrigemCodigo = null,
            municipioDestinoSlug = destinoSlug.ifEmpty { null },
            data = _uiState.value.date,
            dataIrrestrita = _uiState.value.dataIrrestrita,
            embarcacaoId = config.embarcacaoId,
        )
        when (val result = buscarViagens(filtros)) {
            is AppResult.Success -> _uiState.update {
                it.copy(
                    trips = TripsState.Loaded(
                        trechos = result.value.trechos,
                        proximaViagem = result.value.proximaViagem,
                    ),
                )
            }
            is AppResult.Failure -> _uiState.update {
                it.copy(trips = TripsState.Error(result.error.message))
            }
        }
    }

    private fun parseDate(raw: String?): LocalDate =
        runCatching { LocalDate.parse(raw) }.getOrDefault(LocalDate.now())

    companion object {
        const val ARG_DESTINO_SLUG = "destinoSlug"
        const val ARG_DESTINO_NOME = "destinoNome"
        const val ARG_DATE = "date"
    }
}
