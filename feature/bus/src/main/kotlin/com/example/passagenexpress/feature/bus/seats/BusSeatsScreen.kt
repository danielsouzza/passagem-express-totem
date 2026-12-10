package com.example.passagenexpress.feature.bus.seats

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.passagenexpress.core.designsystem.component.TotemErrorState
import com.example.passagenexpress.core.designsystem.component.TotemLoading
import com.example.passagenexpress.core.designsystem.component.TotemPrimaryButton
import com.example.passagenexpress.core.designsystem.component.TotemScreenScaffold
import com.example.passagenexpress.core.designsystem.component.TotemScrollFadeColumn
import com.example.passagenexpress.core.designsystem.component.TotemSecondaryButton
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme
import com.example.passagenexpress.core.domain.model.onibus.AssentoOnibus
import com.example.passagenexpress.core.domain.model.onibus.PrecoOnibus
import com.example.passagenexpress.feature.bus.R
import com.example.passagenexpress.feature.bus.search.TOTAL_STEPS
import com.example.passagenexpress.feature.bus.ui.BusTripInfoBanner
import com.example.passagenexpress.feature.bus.ui.duracaoLegivel
import com.example.passagenexpress.feature.bus.ui.duracaoMinutos
import com.example.passagenexpress.feature.bus.ui.formatMoney

/**
 * Poltronas do ônibus — mesmo layout da tela de cômodos do barco (`RoomScreen`): orientação no
 * subtítulo, banner da viagem, legenda e grade vertical de poltronas (frente do ônibus no topo),
 * rodapé Voltar/Continuar.
 */
@Composable
fun BusSeatsScreen(
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: BusSeatsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.concluido) {
        if (state.concluido) {
            viewModel.onNavigated()
            onDone()
        }
    }
    // Conexão: voltar recua uma perna antes de sair da tela.
    BackHandler(enabled = state.pernaIndex > 0) { viewModel.onBackPerna() }

    val ultimaPerna = state.pernaIndex + 1 >= state.totalPernas
    // Orientação no subtítulo, como o "Selecione o tipo e a quantidade…" dos cômodos do barco.
    val dica = state.quantidadeExigida?.let { stringResource(R.string.bus_seats_pick_exact, it) }
        ?: stringResource(R.string.bus_seats_pick_free, BusSeatsViewModel.MAX_ASSENTOS)
    val assentosCarregados = (state.mapa as? MapaState.Loaded)?.assentos
    val temResumo = assentosCarregados != null && state.selecionados.isNotEmpty()
    val temErro = state.erroBloqueio != null
    TotemScreenScaffold(
        step = 3,
        icon = Icons.Filled.EventSeat,
        totalSteps = TOTAL_STEPS,
        title = stringResource(R.string.bus_seats_title),
        subtitle = dica,
        footer = {
            TotemSecondaryButton(
                text = stringResource(R.string.bus_back),
                onClick = { if (!viewModel.onBackPerna()) onBack() },
            )
            Spacer(Modifier.width(TotemTheme.dimens.space12))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                TotemPrimaryButton(
                    text = when {
                        state.bloqueando -> stringResource(R.string.bus_seats_locking)
                        !ultimaPerna -> stringResource(R.string.bus_seats_next_leg)
                        else -> stringResource(R.string.bus_continue)
                    },
                    onClick = viewModel::onConfirm,
                    enabled = state.canConfirm,
                )
            }
        },
        // R2: total parcial (e o erro de reserva) fixos acima do rodapé — sempre visíveis, mesmo com a
        // grade rolada. Assentos da perna atual vêm do mapa carregado.
        stickyBottom = if (temResumo || temErro) ({
            Column(modifier = Modifier.fillMaxWidth()) {
                if (temErro) {
                    TransientErrorBanner(
                        // Nunca mostra a mensagem crua do back (técnica / em inglês).
                        message = stringResource(R.string.bus_seats_lock_error),
                        onDismiss = viewModel::onDismissError,
                    )
                }
                if (assentosCarregados != null && state.selecionados.isNotEmpty()) {
                    SelectionSummary(state, assentosCarregados)
                }
            }
        }) else null,
    ) {
        val perna = state.perna
        when {
            state.pernasErro != null -> TotemErrorState(
                title = stringResource(R.string.bus_seats_error_title),
                message = stringResource(R.string.bus_generic_error_message),
                actionLabel = stringResource(R.string.bus_retry),
                onAction = viewModel::onRetryPernas,
            )
            perna == null || state.mapa is MapaState.Loading ->
                TotemLoading(label = stringResource(R.string.bus_seats_loading))
            state.mapa is MapaState.Error -> TotemErrorState(
                title = stringResource(R.string.bus_seats_error_title),
                message = stringResource(R.string.bus_generic_error_message),
                actionLabel = stringResource(R.string.bus_retry),
                onAction = viewModel::onRetryMapa,
            )
            else -> {
                val assentos = (state.mapa as MapaState.Loaded).assentos
                val meus = state.bloqueadas[state.pernaIndex].orEmpty().map { it.label }.toSet()
                TotemScrollFadeColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
                ) {
                    BusTripInfoBanner(
                        empresa = state.viagem?.empresaNome.orEmpty(),
                        classe = state.viagem?.classe.orEmpty(),
                        origem = perna.origemNome,
                        destino = perna.destinoNome,
                        saida = perna.saida,
                        // A chegada/duração da viagem só valem pra perna final / viagem direta.
                        chegada = if (ultimaPerna) state.viagem?.chegada else null,
                        duracao = if (state.totalPernas == 1) {
                            state.viagem?.let { duracaoLegivel(duracaoMinutos(it.duracao, it.saida, it.chegada)) }
                        } else {
                            null
                        },
                    )
                    if (state.totalPernas > 1) {
                        LegPill(text = stringResource(R.string.bus_leg_of, state.pernaIndex + 1, state.totalPernas))
                    }
                    Legend()
                    SeatGrid(
                        assentos = assentos,
                        selecionados = state.selecionados.toSet(),
                        meusBloqueios = meus,
                        onClick = viewModel::onSeatToggled,
                    )
                    Spacer(Modifier.height(TotemTheme.dimens.space12))
                }
            }
        }
    }
}

/** Perna atual da conexão ("Trecho 1 de 2") — pílula no mesmo tom da tag de conexão da lista. */
@Composable
private fun LegPill(text: String) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(color = TotemPalette.WarningLight, shape = RoundedCornerShape(TotemTheme.dimens.radiusPill)) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TotemPalette.WarningDark,
                modifier = Modifier.padding(horizontal = TotemTheme.dimens.space16, vertical = TotemTheme.dimens.space8),
            )
        }
    }
}

/**
 * R2: barra de total parcial (mesmo visual do SelectedSection do barco): "2 poltronas: 12, 20" à
 * esquerda e "Total parcial R$ …" à direita.
 */
@Composable
private fun SelectionSummary(state: BusSeatsUiState, assentos: List<AssentoOnibus>) {
    if (state.selecionados.isEmpty()) return
    val preco = assentos.associate { it.label to it.valor }
    val total = PrecoOnibus.arredondar(state.selecionados.sumOf { PrecoOnibus.comTaxa(preco[it] ?: 0.0, state.taxaConveniencia) })
    val qtd = state.selecionados.size
    Surface(color = TotemPalette.AccentTint, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TotemTheme.dimens.space32, vertical = TotemTheme.dimens.space16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
        ) {
            Text(
                text = pluralStringResource(R.plurals.bus_seats_selected_count, qtd, qtd, state.selecionados.joinToString()),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TotemPalette.Ink,
                modifier = Modifier.weight(1f),
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8)) {
                Text(
                    text = stringResource(R.string.bus_partial_total),
                    style = MaterialTheme.typography.titleMedium,
                    color = TotemPalette.Ink2,
                )
                Text(
                    text = formatMoney(total),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = TotemPalette.Accent,
                )
            }
        }
    }
}

/**
 * B2/R3: estados da poltrona com contraste AA e ícone além da cor (doc UX, tabela R3):
 * Livre = branco, borda 2 dp azul, número azul · Sua escolha = azul, número branco + ✓ ·
 * Ocupada = cinza claro, número #767068 + ✕.
 */
private object SeatColors {
    val FreeBg = TotemPalette.Paper
    val FreeInk = Color(0xFF0311CA)
    val SelectedBg = Color(0xFF0311CA)
    val SelectedInk = Color.White
    val TakenBg = Color(0xFFEDEAE3)
    val TakenInk = Color(0xFF767068)
}

private enum class SeatState { Free, Selected, Taken }

@Composable
private fun Legend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space32, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendItem(SeatState.Free, stringResource(R.string.bus_seat_free))
        LegendItem(SeatState.Selected, stringResource(R.string.bus_seat_selected))
        LegendItem(SeatState.Taken, stringResource(R.string.bus_seat_taken))
    }
}

@Composable
private fun LegendItem(estado: SeatState, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8)) {
        SeatSwatch(estado = estado, modifier = Modifier.size(36.dp), iconSize = 20.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
            color = TotemPalette.Ink2,
        )
    }
}

/** Amostra da legenda: mesma cor/borda/ícone da poltrona, sem número. */
@Composable
private fun SeatSwatch(estado: SeatState, modifier: Modifier, iconSize: androidx.compose.ui.unit.Dp) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = when (estado) {
            SeatState.Free -> SeatColors.FreeBg
            SeatState.Selected -> SeatColors.SelectedBg
            SeatState.Taken -> SeatColors.TakenBg
        },
        border = if (estado == SeatState.Free) BorderStroke(2.dp, SeatColors.FreeInk) else null,
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (estado) {
                SeatState.Selected -> Icon(Icons.Filled.Check, null, tint = SeatColors.SelectedInk, modifier = Modifier.size(iconSize))
                SeatState.Taken -> Icon(Icons.Filled.Close, null, tint = SeatColors.TakenInk, modifier = Modifier.size(iconSize))
                SeatState.Free -> Unit
            }
        }
    }
}

@Composable
private fun SeatGrid(
    assentos: List<AssentoOnibus>,
    selecionados: Set<String>,
    meusBloqueios: Set<String>,
    onClick: (AssentoOnibus) -> Unit,
) {
    if (assentos.isEmpty()) {
        Text(
            text = stringResource(R.string.bus_seats_empty),
            style = MaterialTheme.typography.titleMedium,
            color = TotemPalette.InkMuted,
        )
        return
    }
    val minLinha = assentos.minOf { it.linha }
    val maxLinha = assentos.maxOf { it.linha }
    val minColuna = assentos.minOf { it.coluna }
    val maxColuna = assentos.maxOf { it.coluna }
    val porPosicao = assentos.associateBy { it.coluna to it.linha }
    val linhasComAssento = assentos.map { it.linha }.toSet()

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            Icons.Filled.DirectionsBus,
            contentDescription = stringResource(R.string.bus_driver),
            tint = TotemPalette.InkMuted,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(8.dp))
        for (fileira in minColuna..maxColuna) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (lateral in maxLinha downTo minLinha) {
                    if (lateral !in linhasComAssento) {
                        Spacer(Modifier.size(width = 40.dp, height = 80.dp)) // corredor
                        continue
                    }
                    val seat = porPosicao[fileira to lateral]
                    val ocupado = seat != null && seat.ocupado && seat.label !in meusBloqueios
                    SeatChip(
                        assento = seat,
                        ocupado = ocupado,
                        selected = seat != null && seat.label in selecionados,
                        onClick = if (seat != null && !ocupado) ({ onClick(seat) }) else null,
                        modifier = Modifier.size(80.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SeatChip(
    assento: AssentoOnibus?,
    ocupado: Boolean,
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    // Posição sem poltrona numa fileira: espaço vazio (não confunde com "ocupada").
    if (assento == null) {
        Spacer(modifier)
        return
    }
    val estado = when {
        selected -> SeatState.Selected
        ocupado -> SeatState.Taken
        else -> SeatState.Free
    }
    val (bg, ink) = when (estado) {
        SeatState.Free -> SeatColors.FreeBg to SeatColors.FreeInk
        SeatState.Selected -> SeatColors.SelectedBg to SeatColors.SelectedInk
        SeatState.Taken -> SeatColors.TakenBg to SeatColors.TakenInk
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = if (estado == SeatState.Free) BorderStroke(2.dp, SeatColors.FreeInk) else null,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
    ) {
        Box {
            Text(
                text = assento.numeracao,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = ink,
                modifier = Modifier.align(Alignment.Center),
            )
            // Ícone no canto (igual ao barco): estado legível sem depender só da cor.
            when (estado) {
                SeatState.Selected -> Icon(
                    Icons.Filled.Check, null, tint = ink,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp),
                )
                SeatState.Taken -> Icon(
                    Icons.Filled.Close, null, tint = ink,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp),
                )
                SeatState.Free -> Unit
            }
        }
    }
}

@Composable
private fun TransientErrorBanner(message: String, onDismiss: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = TotemTheme.dimens.space32, vertical = TotemTheme.dimens.space8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
        ) {
            // P8/P9: erro em 18 sp com ícone.
            Icon(Icons.Filled.ErrorOutline, null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(28.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(TotemTheme.dimens.touchTarget)) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.bus_dismiss),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}
