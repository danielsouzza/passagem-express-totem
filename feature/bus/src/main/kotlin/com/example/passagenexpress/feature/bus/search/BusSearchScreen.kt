package com.example.passagenexpress.feature.bus.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TripOrigin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.passagenexpress.core.designsystem.component.TotemAlphaKeypad
import com.example.passagenexpress.core.designsystem.component.TotemCard
import com.example.passagenexpress.core.designsystem.component.TotemLoading
import com.example.passagenexpress.core.designsystem.component.TotemPrimaryButton
import com.example.passagenexpress.core.designsystem.component.TotemScreenScaffold
import com.example.passagenexpress.core.designsystem.component.TotemScrollFadeBox
import com.example.passagenexpress.core.designsystem.component.TotemSecondaryButton
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme
import com.example.passagenexpress.core.domain.model.onibus.LocalOnibus
import com.example.passagenexpress.core.domain.model.onibus.toOpcoes
import com.example.passagenexpress.feature.bus.R
import com.example.passagenexpress.feature.bus.ui.BusCalendar
import java.time.LocalDate

/**
 * Busca de ônibus numa tela só: origem (sugerida pelo totem, removível), destino e data.
 * Os campos de local abrem um seletor com teclado e resultados; o calendário fica sempre visível.
 */
@Composable
fun BusSearchScreen(
    onSearch: () -> Unit,
    onBack: () -> Unit,
    viewModel: BusSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val campo = state.editando

    TotemScreenScaffold(
        step = 1,
        icon = Icons.Filled.DirectionsBus,
        totalSteps = TOTAL_STEPS,
        showCancel = false,
        title = stringResource(R.string.bus_search_title),
        subtitle = stringResource(R.string.bus_search_form_subtitle),
        footer = {
            if (campo != null) {
                TotemSecondaryButton(text = stringResource(R.string.bus_back), onClick = viewModel::onFecharSeletor)
            } else {
                TotemSecondaryButton(text = stringResource(R.string.bus_back), onClick = onBack)
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TotemPrimaryButton(
                        text = stringResource(R.string.bus_search_action),
                        enabled = state.canSearch,
                        onClick = { if (viewModel.onSearch()) onSearch() },
                    )
                }
            }
        },
        stickyBottom = if (campo != null) ({
            TotemAlphaKeypad(
                label = stringResource(
                    if (campo == CampoLocal.Origem) R.string.bus_search_origin_label else R.string.bus_search_destination_label,
                ),
                currentValue = state.query,
                onChar = viewModel::onKeypadChar,
                onBackspace = viewModel::onKeypadBackspace,
                onClose = viewModel::onFecharSeletor,
                onDone = viewModel::onFecharSeletor,
                doneLabel = stringResource(R.string.bus_keypad_done),
                closeContentDesc = stringResource(R.string.bus_keypad_close),
                deleteContentDesc = stringResource(R.string.bus_keypad_delete),
                spaceContentDesc = stringResource(R.string.bus_keypad_space),
                shiftContentDesc = stringResource(R.string.bus_keypad_shift),
                // O texto digitado aparece no próprio campo do card; no teclado fica só o X.
                showValue = false,
            )
        }) else null,
    ) {
        Formulario(state = state, viewModel = viewModel)
    }
}

internal const val TOTAL_STEPS = 5

// ---------------------------------------------------------------------------
// Formulário: origem / destino / data
// ---------------------------------------------------------------------------

@Composable
private fun Formulario(state: BusSearchUiState, viewModel: BusSearchViewModel) {
    val campo = state.editando
    if (campo != null) {
        // Digitando origem/destino: o card de rota continua na tela (o campo mostra o texto) e os
        // resultados entram no lugar do calendário, acima do teclado.
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
        ) {
            RotaCard(state = state, viewModel = viewModel)
            ResultadosLocal(
                state = state,
                campo = campo,
                viewModel = viewModel,
                modifier = Modifier.weight(1f),
            )
        }
        return
    }
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
    ) {
        RotaCard(state = state, viewModel = viewModel)
        if (state.mesmoLocal) {
            Text(
                text = stringResource(R.string.bus_search_same_place),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        DataSection(state = state, viewModel = viewModel)
    }
}

@Composable
private fun RotaCard(state: BusSearchUiState, viewModel: BusSearchViewModel) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = TotemPalette.Paper,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
        border = BorderStroke(1.5.dp, TotemPalette.Hairline),
    ) {
        // Botão de inverter no meio do card, em cima da linha que separa origem e destino.
        Box(contentAlignment = Alignment.Center) {
            Column(modifier = Modifier.fillMaxWidth()) {
                CampoLocalRow(
                    icon = Icons.Filled.TripOrigin,
                    label = stringResource(R.string.bus_search_origin_label),
                    placeholder = stringResource(R.string.bus_search_origin_placeholder),
                    valor = state.origem?.nome,
                    badge = if (state.origemEhSugestao) stringResource(R.string.bus_search_origin_suggested) else null,
                    onClick = { viewModel.onAbrirSeletor(CampoLocal.Origem) },
                    onRemover = viewModel::onRemoverOrigem,
                    digitando = if (state.editando == CampoLocal.Origem) state.query else null,
                    hintDigitando = stringResource(R.string.bus_search_origin_hint),
                    onLimpar = viewModel::onClearQuery,
                )
                HorizontalDivider(color = TotemPalette.Hairline)
                CampoLocalRow(
                    icon = Icons.Filled.Place,
                    label = stringResource(R.string.bus_search_destination_label),
                    placeholder = stringResource(R.string.bus_search_destination_placeholder),
                    valor = state.destino?.nome,
                    badge = null,
                    onClick = { viewModel.onAbrirSeletor(CampoLocal.Destino) },
                    onRemover = viewModel::onRemoverDestino,
                    digitando = if (state.editando == CampoLocal.Destino) state.query else null,
                    hintDigitando = stringResource(R.string.bus_search_destination_hint),
                    onLimpar = viewModel::onClearQuery,
                )
            }
            // Inverter origem e destino. Fundo sólido + borda pra "cortar" a linha por trás.
            IconButton(
                onClick = viewModel::onInverter,
                enabled = state.origem != null || state.destino != null,
                modifier = Modifier
                    .size(48.dp)
                    .background(TotemPalette.Primary100, CircleShape)
                    .border(2.dp, TotemPalette.Paper, CircleShape),
            ) {
                Icon(
                    Icons.Filled.SwapVert,
                    contentDescription = stringResource(R.string.bus_search_swap),
                    tint = TotemPalette.Accent,
                )
            }
        }
    }
}

@Composable
private fun CampoLocalRow(
    icon: ImageVector,
    label: String,
    placeholder: String,
    valor: String?,
    badge: String?,
    onClick: () -> Unit,
    onRemover: () -> Unit,
    /** Texto sendo digitado no teclado (campo em edição) ou null. */
    digitando: String? = null,
    hintDigitando: String = placeholder,
    onLimpar: () -> Unit = {},
) {
    val editando = digitando != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .background(if (editando) TotemPalette.AccentTint else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = TotemTheme.dimens.space20, vertical = TotemTheme.dimens.space16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
    ) {
        Icon(icon, contentDescription = null, tint = TotemPalette.Accent, modifier = Modifier.size(32.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TotemPalette.InkMuted,
                )
                if (badge != null) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TotemPalette.HighlightInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(TotemTheme.dimens.radiusPill))
                            .background(TotemPalette.HighlightTint)
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                    )
                }
            }
            if (editando) {
                // Cursor azul fixo indicando o campo em digitação.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (digitando.isNullOrEmpty()) {
                        Box(Modifier.width(2.dp).height(28.dp).background(TotemPalette.Accent))
                    }
                    Text(
                        text = digitando.orEmpty().ifEmpty { hintDigitando },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = if (digitando.isNullOrEmpty()) FontWeight.Normal else FontWeight.Bold,
                        ),
                        color = if (digitando.isNullOrEmpty()) TotemPalette.InkMuted else TotemPalette.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!digitando.isNullOrEmpty()) {
                        Box(Modifier.width(2.dp).height(28.dp).background(TotemPalette.Accent))
                    }
                }
            } else {
                Text(
                    text = valor ?: placeholder,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = if (valor != null) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (valor != null) TotemPalette.Ink else TotemPalette.InkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (editando) {
            if (digitando.orEmpty().isNotEmpty()) {
                IconButton(onClick = onLimpar) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(R.string.bus_keypad_delete),
                        tint = TotemPalette.InkMuted,
                    )
                }
            } else {
                Icon(Icons.Filled.Search, contentDescription = null, tint = TotemPalette.InkMuted)
            }
        } else if (valor != null) {
            IconButton(onClick = onRemover) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.bus_search_remove),
                    tint = TotemPalette.InkMuted,
                )
            }
        }
    }
}

@Composable
private fun DataSection(state: BusSearchUiState, viewModel: BusSearchViewModel) {
    // Só o calendário: mês e dia selecionado já estão nele, um cabeçalho com a data repetiria.
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = TotemPalette.Paper,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
        border = BorderStroke(1.5.dp, TotemPalette.Hairline),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TotemTheme.dimens.space8),
            contentAlignment = Alignment.TopCenter,
        ) {
            BusCalendar(
                selected = state.dataIda,
                visibleMonth = state.visibleMonth,
                minDate = LocalDate.now(),
                onSelect = viewModel::onDateSelected,
                onPrevMonth = viewModel::onPrevMonth,
                onNextMonth = viewModel::onNextMonth,
                bordered = false,
                modifier = Modifier.widthIn(max = 720.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Resultados da busca de local (origem ou destino), abaixo do card de rota
// ---------------------------------------------------------------------------

@Composable
private fun ResultadosLocal(
    state: BusSearchUiState,
    campo: CampoLocal,
    viewModel: BusSearchViewModel,
    modifier: Modifier = Modifier,
) {
    val todosFmt = stringResource(R.string.bus_terminal_all)
    // Não oferece o local já escolhido no outro campo.
    val outroSlug = if (campo == CampoLocal.Origem) state.destino?.slug else state.origem?.slug
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
    ) {
        when (val resultados = state.resultados) {
            LocaisState.Idle -> {
                // Atalho: com a origem sugerida removida, oferece ela de volta sem digitar.
                val sugerida = state.origemSugerida
                if (campo == CampoLocal.Origem && sugerida != null && sugerida.slug != outroSlug) {
                    Text(
                        text = stringResource(R.string.bus_search_origin_suggested),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TotemPalette.InkMuted,
                    )
                    LocalCard(sugerida, selected = state.origem?.slug == sugerida.slug) {
                        viewModel.onLocalSelecionado(sugerida)
                    }
                }
                Text(
                    text = stringResource(R.string.bus_search_min_chars),
                    style = MaterialTheme.typography.titleMedium,
                    color = TotemPalette.InkMuted,
                )
            }
            LocaisState.Loading -> TotemLoading(label = stringResource(R.string.bus_search_loading))
            // Falha de rede/servidor: aviso neutro (azul), sem cara de erro, com "tentar de novo".
            is LocaisState.Error -> AvisoBusca(
                icon = Icons.Filled.CloudOff,
                title = stringResource(R.string.bus_search_error_title),
                message = stringResource(R.string.bus_generic_error_message),
                actionLabel = stringResource(R.string.bus_retry),
                onAction = viewModel::onRetry,
            )
            is LocaisState.Loaded -> {
                val opcoes = resultados.terminais
                    .toOpcoes { cidade, uf -> todosFmt.format(cidade, uf) }
                    .filter { it.slug != outroSlug }
                if (opcoes.isEmpty()) {
                    AvisoBusca(
                        icon = Icons.Filled.SearchOff,
                        title = stringResource(R.string.bus_search_empty_title, state.query.trim()),
                        message = stringResource(R.string.bus_search_empty_hint),
                    )
                } else {
                    val selecionado = if (campo == CampoLocal.Origem) state.origem else state.destino
                    val gridState = rememberLazyGridState()
                    TotemScrollFadeBox(
                        canScrollForward = gridState.canScrollForward,
                        onArrowClick = null,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Adaptive(minSize = 320.dp),
                            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
                            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(opcoes, key = { it.slug }) { opcao ->
                                LocalCard(opcao, selected = selecionado?.slug == opcao.slug) {
                                    viewModel.onLocalSelecionado(opcao)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Aviso centralizado da busca (nada encontrado / falha): ícone em círculo azul claro + textos. */
@Composable
private fun AvisoBusca(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = TotemTheme.dimens.space32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(TotemPalette.AccentTint, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = TotemPalette.Accent, modifier = Modifier.size(36.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TotemPalette.Ink,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = TotemPalette.InkMuted,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null) {
            TotemSecondaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
private fun LocalCard(opcao: LocalOnibus, selected: Boolean, onClick: () -> Unit) {
    TotemCard(selected = selected, onClick = onClick) {
        Row(
            modifier = Modifier.padding(TotemTheme.dimens.space20),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
        ) {
            Icon(Icons.Filled.DirectionsBus, contentDescription = null, tint = TotemPalette.Accent)
            Text(
                text = opcao.nome,
                style = MaterialTheme.typography.titleLarge,
                color = TotemPalette.Ink,
            )
        }
    }
}
