package com.example.passagenexpress.feature.bus.trips

import androidx.compose.material.icons.filled.Route
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.passagenexpress.core.designsystem.component.TotemErrorState
import com.example.passagenexpress.core.designsystem.component.TotemLoading
import com.example.passagenexpress.core.designsystem.component.TotemScreenScaffold
import com.example.passagenexpress.core.designsystem.component.TotemScrollFade
import com.example.passagenexpress.core.designsystem.component.TotemSecondaryButton
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme
import com.example.passagenexpress.core.domain.model.onibus.PrecoOnibus
import com.example.passagenexpress.core.domain.model.onibus.ViagemOnibus
import com.example.passagenexpress.feature.bus.R
import com.example.passagenexpress.feature.bus.Sentido
import com.example.passagenexpress.feature.bus.search.TOTAL_STEPS
import com.example.passagenexpress.feature.bus.ui.formatMoney
import com.example.passagenexpress.feature.bus.ui.formatLongDate
import com.example.passagenexpress.feature.bus.ui.formatTime
import com.example.passagenexpress.feature.bus.ui.duracaoLegivel
import com.example.passagenexpress.feature.bus.ui.duracaoMinutos

@Composable
fun BusTripsScreen(
    onTripSelected: () -> Unit,
    onBack: () -> Unit,
    viewModel: BusTripsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val title = if (state.sentido == Sentido.Ida) R.string.bus_trips_title_ida else R.string.bus_trips_title_volta

    TotemScreenScaffold(
        step = 2,
        icon = Icons.Filled.Route,
        totalSteps = TOTAL_STEPS,
        showCancel = state.sentido == Sentido.Volta,
        title = stringResource(title),
        // Rota no subtítulo (todas as viagens da lista são dessa origem → destino).
        subtitle = "${state.origemNome} → ${state.destinoNome}",
        footer = { TotemSecondaryButton(text = stringResource(R.string.bus_back), onClick = onBack) },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
        ) {
            DayNavigator(
                label = formatLongDate(state.data),
                caption = stringResource(
                    if (state.sentido == Sentido.Ida) R.string.bus_departure_date else R.string.bus_return_date,
                ),
                canPrev = state.data.isAfter(state.minData),
                onPrev = viewModel::onPrevDay,
                onNext = viewModel::onNextDay,
            )
            when (val v = state.viagens) {
                ViagensState.Loading -> TotemLoading(label = stringResource(R.string.bus_trips_loading))
                is ViagensState.Error -> TotemErrorState(
                    title = stringResource(R.string.bus_trips_error_title),
                    message = stringResource(R.string.bus_generic_error_message),
                    actionLabel = stringResource(R.string.bus_retry),
                    onAction = viewModel::onRetry,
                )
                is ViagensState.Loaded -> if (v.viagens.isEmpty()) {
                    EmptyTrips()
                } else {
                    val listState = rememberLazyListState()
                    // Fade + seta ↓ enquanto houver mais viagens abaixo.
                    TotemScrollFade(state = listState, modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
                            contentPadding = PaddingValues(vertical = TotemTheme.dimens.space8),
                        ) {
                            items(v.viagens, key = { it.tripUuid }) { viagem ->
                                BusTripCard(viagem, state.taxaConveniencia) {
                                    viewModel.onViagemSelected(viagem)
                                    onTripSelected()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Data no centro (rótulo + data por extenso) e setas redondas de dia anterior / próximo nas pontas. */
@Composable
private fun DayNavigator(
    label: String,
    caption: String,
    canPrev: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = TotemPalette.Paper,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
        border = BorderStroke(1.5.dp, TotemPalette.Outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TotemTheme.dimens.space12, vertical = TotemTheme.dimens.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DayArrow(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                description = stringResource(R.string.bus_prev_day),
                enabled = canPrev,
                onClick = onPrev,
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // T4/C10: rótulo em sentence case, 18 sp Ink2 (sem caixa-alta miúda).
                Text(
                    text = caption,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
                    color = TotemPalette.Ink2,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TotemPalette.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DayArrow(
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                description = stringResource(R.string.bus_next_day),
                enabled = true,
                onClick = onNext,
            )
        }
    }
}

@Composable
private fun DayArrow(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(TotemTheme.dimens.touchTarget)
            .background(if (enabled) TotemPalette.AccentTint else TotemPalette.PaperDim, CircleShape),
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (enabled) TotemPalette.Accent else TotemPalette.InkSoft,
        )
    }
}

@Composable
private fun BusTripCard(viagem: ViagemOnibus, taxaConveniencia: Double, onClick: () -> Unit) {
    // T1/B3: sem zebra — card branco com borda neutra, igual ao TripCard do barco.
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TotemTheme.dimens.radiusLg))
            .clickable(onClick = onClick),
        color = TotemPalette.Paper,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
        border = BorderStroke(1.5.dp, TotemPalette.Outline),
    ) {
        Row(
            modifier = Modifier.padding(TotemTheme.dimens.space20),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Mesmo modelo do barco: rota em cima, viação embaixo (inteira, quebra em 2 linhas se precisar).
                Text(
                    text = "${viagem.origemNome} → ${viagem.destinoNome}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
                    color = TotemPalette.Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = viagem.empresaNome,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TotemPalette.Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (viagem.classe.isNotBlank()) Tag(viagem.classe, TotemPalette.Paper, TotemPalette.Accent)
                    if (viagem.temConexao) {
                        Tag(stringResource(R.string.bus_connection), TotemPalette.WarningLight, TotemPalette.WarningDark)
                    }
                    Text(
                        text = pluralStringResource(R.plurals.bus_seats_left, viagem.assentosDisponiveis, viagem.assentosDisponiveis),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TotemPalette.Ink2,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Horarios(
                saida = formatTime(viagem.saida),
                chegada = viagem.chegada?.let { formatTime(it) },
                duracao = duracaoLegivel(duracaoMinutos(viagem.duracao, viagem.saida, viagem.chegada)),
            )
            Box(modifier = Modifier.size(width = 1.dp, height = 40.dp).background(TotemPalette.Ink.copy(alpha = 0.12f)))
            // T2: preço com contexto — "a partir de" / valor / "por pessoa" (igual ao PriceStat do barco).
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(min = 120.dp)) {
                Text(
                    text = stringResource(R.string.bus_from_price),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TotemPalette.Ink2,
                )
                Text(
                    text = formatMoney(PrecoOnibus.comTaxa(viagem.valor, taxaConveniencia)),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
                    color = TotemPalette.Accent,
                )
                Text(
                    text = stringResource(R.string.bus_per_person),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TotemPalette.Ink2,
                )
            }
        }
    }
}

@Composable
private fun Tag(text: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
    Surface(color = bg, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/**
 * Bloco compacto de horários: "08:00 → 14:30" numa linha e a duração embaixo.
 * Ocupa bem menos que três colunas soltas, sobrando espaço pra rota e a viação.
 */
@Composable
private fun Horarios(saida: String, chegada: String?, duracao: String?) {
    val horaStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
    // T3/C10: duração legível ("6 h 30 min"), sentence case, 18 sp Ink2.
    val rotuloStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 150.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(saida, style = horaStyle, color = TotemPalette.Ink)
            if (chegada != null) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = TotemPalette.InkMuted,
                    modifier = Modifier.size(18.dp),
                )
                Text(chegada, style = horaStyle, color = TotemPalette.Ink)
            }
        }
        Text(
            text = if (duracao != null) {
                stringResource(R.string.bus_duration_label, duracao)
            } else {
                stringResource(R.string.bus_label_departure)
            },
            style = rotuloStyle,
            color = TotemPalette.Ink2,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyTrips() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
        ) {
            Box(
                modifier = Modifier.size(120.dp).background(TotemPalette.AccentTint, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.EventBusy, null, tint = TotemPalette.Accent, modifier = Modifier.size(56.dp))
            }
            Text(
                text = stringResource(R.string.bus_trips_empty_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = TotemPalette.Ink,
            )
            Text(
                text = stringResource(R.string.bus_trips_empty_message),
                style = MaterialTheme.typography.bodyLarge,
                color = TotemPalette.InkMuted,
            )
        }
    }
}
