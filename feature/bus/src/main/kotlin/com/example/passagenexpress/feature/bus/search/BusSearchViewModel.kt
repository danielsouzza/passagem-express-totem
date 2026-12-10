package com.example.passagenexpress.feature.bus.search

import com.example.passagenexpress.core.domain.model.onibus.PrecoOnibus
import com.example.passagenexpress.core.domain.repository.EmpresaRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.onibus.LocalOnibus
import com.example.passagenexpress.core.domain.model.onibus.Terminal
import com.example.passagenexpress.core.domain.usecase.ObservarTotemConfigUseCase
import com.example.passagenexpress.core.domain.usecase.onibus.BuscarTerminaisUseCase
import com.example.passagenexpress.feature.bus.BusSaleSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/** Qual campo de local o seletor (teclado + resultados) está editando. */
enum class CampoLocal { Origem, Destino }

sealed interface LocaisState {
    /** Menos de [BuscarTerminaisUseCase.MinChars] letras digitadas. */
    data object Idle : LocaisState
    data object Loading : LocaisState
    data class Loaded(val terminais: List<Terminal>) : LocaisState
    data class Error(val message: String) : LocaisState
}

/**
 * Busca de ônibus numa tela só: origem, destino e data. A origem já vem preenchida com o terminal
 * configurado no totem (sugestão), mas o cliente pode removê-la e escolher outra. Tocar num campo
 * de local abre o seletor (teclado + resultados) por cima do formulário; escolher fecha o seletor.
 */
data class BusSearchUiState(
    val origem: LocalOnibus? = null,
    /** Terminal configurado no totem: já vem como origem e volta como atalho se o cliente remover. */
    val origemSugerida: LocalOnibus? = null,
    val destino: LocalOnibus? = null,
    /** Campo em edição no seletor; null = formulário visível. */
    val editando: CampoLocal? = null,
    val query: String = "",
    val resultados: LocaisState = LocaisState.Idle,
    val dataIda: LocalDate = LocalDate.now(),
    val visibleMonth: YearMonth = YearMonth.now(),
) {
    val mesmoLocal: Boolean
        get() = origem != null && destino != null && origem.slug == destino.slug

    val canSearch: Boolean
        get() = origem != null && destino != null && !mesmoLocal
}

@HiltViewModel
class BusSearchViewModel @Inject constructor(
    private val observarTotemConfig: ObservarTotemConfigUseCase,
    private val buscarTerminais: BuscarTerminaisUseCase,
    private val session: BusSaleSession,
    private val empresaRepository: EmpresaRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BusSearchUiState())
    val uiState: StateFlow<BusSearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            // Nova entrada no grafo = nova venda (zera a sessão). O terminal do totem vira a origem
            // sugerida — já aplicada, mas removível.
            val config = observarTotemConfig().first()
            val sugerida = config.terminalSlug.takeIf { it.isNotBlank() }
                ?.let { LocalOnibus(slug = it, nome = config.terminalNome.ifBlank { it }) }
            session.iniciar(sugerida)
            _uiState.update { it.copy(origem = sugerida, origemSugerida = sugerida) }
        }
        // Taxa de conveniência do ônibus vem do tema (`taxa_conveniencia_onibus`, em %), como no
        // site. Busca a cada venda pra refletir mudança no backend sem novo build; falha mantém a
        // última taxa conhecida (ou a padrão).
        viewModelScope.launch {
            val tema = empresaRepository.buscarTema() as? AppResult.Success
            PrecoOnibus.taxaDePercentual(tema?.value?.taxaConvenienciaOnibus)
                ?.let(session::setTaxaConveniencia)
        }
    }

    // --- Seletor de local -------------------------------------------------

    /** Abre o seletor pro campo. Começa vazio: o cliente digita a cidade que quer. */
    fun onAbrirSeletor(campo: CampoLocal) {
        searchJob?.cancel()
        _uiState.update { it.copy(editando = campo, query = "", resultados = LocaisState.Idle) }
    }

    fun onFecharSeletor() {
        searchJob?.cancel()
        _uiState.update { it.copy(editando = null, query = "", resultados = LocaisState.Idle) }
    }

    fun onKeypadChar(c: Char) {
        // Nome de cidade não passa disso; evita texto infinito no campo.
        if (_uiState.value.query.length >= MAX_QUERY) return
        _uiState.update { it.copy(query = it.query + c) }
        scheduleSearch()
    }

    fun onKeypadBackspace() {
        _uiState.update { it.copy(query = it.query.dropLast(1)) }
        scheduleSearch()
    }

    fun onClearQuery() {
        searchJob?.cancel()
        _uiState.update { it.copy(query = "", resultados = LocaisState.Idle) }
    }

    fun onRetry() = scheduleSearch(debounce = false)

    private fun scheduleSearch(debounce: Boolean = true) {
        searchJob?.cancel()
        val query = _uiState.value.query.trim()
        if (query.length < BuscarTerminaisUseCase.MinChars) {
            _uiState.update { it.copy(resultados = LocaisState.Idle) }
            return
        }
        searchJob = viewModelScope.launch {
            if (debounce) delay(SEARCH_DEBOUNCE_MS)
            _uiState.update { it.copy(resultados = LocaisState.Loading) }
            val primeiro = buscarTerminais(query)
            // Acento: se o back não achar "Manacapurú"/"SÃO PAULO", tenta de novo sem acento.
            val semAcento = semAcentos(query)
            val result = if (primeiro is AppResult.Success && primeiro.value.isEmpty() && semAcento != query) {
                buscarTerminais(semAcento)
            } else {
                primeiro
            }
            when (result) {
                is AppResult.Success -> _uiState.update { it.copy(resultados = LocaisState.Loaded(result.value)) }
                is AppResult.Failure -> _uiState.update {
                    it.copy(resultados = LocaisState.Error(result.error.message.orEmpty()))
                }
            }
        }
    }

    /** Escolheu um local no seletor: grava no campo em edição e volta pro formulário. */
    fun onLocalSelecionado(local: LocalOnibus) {
        searchJob?.cancel()
        _uiState.update {
            when (it.editando) {
                CampoLocal.Origem -> it.copy(origem = local)
                CampoLocal.Destino -> it.copy(destino = local)
                null -> it
            }.copy(editando = null, query = "", resultados = LocaisState.Idle)
        }
    }

    fun onRemoverOrigem() = _uiState.update { it.copy(origem = null) }

    fun onRemoverDestino() = _uiState.update { it.copy(destino = null) }

    /** Inverte origem e destino (ex.: volta pra casa). */
    fun onInverter() = _uiState.update { it.copy(origem = it.destino, destino = it.origem) }

    // --- Data -------------------------------------------------------------

    fun onDateSelected(date: LocalDate) {
        _uiState.update { it.copy(dataIda = date, visibleMonth = YearMonth.from(date)) }
    }

    fun onPrevMonth() = _uiState.update { it.copy(visibleMonth = it.visibleMonth.minusMonths(1)) }

    fun onNextMonth() = _uiState.update { it.copy(visibleMonth = it.visibleMonth.plusMonths(1)) }

    /** Grava a busca na sessão; a tela navega pra lista de viagens de ida. Por enquanto só ida. */
    fun onSearch(): Boolean {
        val s = _uiState.value
        if (!s.canSearch) return false
        session.setBusca(
            origem = s.origem ?: return false,
            destino = s.destino ?: return false,
            idaEVolta = false,
            dataIda = s.dataIda,
            dataVolta = null,
        )
        return true
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 400L
        const val MAX_QUERY = 40
    }
}

/** "São Paulo" → "Sao Paulo" (busca tolerante a acento). */
internal fun semAcentos(texto: String): String =
    java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
