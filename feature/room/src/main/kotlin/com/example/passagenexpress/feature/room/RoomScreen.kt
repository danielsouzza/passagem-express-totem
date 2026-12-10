package com.example.passagenexpress.feature.room

import java.time.LocalDateTime
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AirlineSeatReclineNormal
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.DirectionsBoatFilled
import androidx.compose.material.icons.filled.KingBed
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sailing
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.passagenexpress.core.domain.model.Comodo
import com.example.passagenexpress.core.domain.model.EmbarcacaoCategoria
import com.example.passagenexpress.core.domain.model.Trecho
import com.example.passagenexpress.core.domain.model.precoDoComodo
import com.example.passagenexpress.core.domain.repository.InicioVenda
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun RoomScreen(
    onSaleStarted: (InicioVenda, String) -> Unit,
    onBack: () -> Unit,
    viewModel: RoomViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sale = state.saleStarted
    if (sale != null) {
        androidx.compose.runtime.LaunchedEffect(sale) {
            onSaleStarted(sale, viewModel.rawTrechoArg)
            viewModel.onSaleStartedHandled()
        }
    }
    RoomContent(
        state = state,
        onSelectComodo = viewModel::onClickComodoIndividual,
        onAddTipo = viewModel::onAddTipo,
        onIncrementTipo = viewModel::onIncrementTipo,
        onDecrementTipo = viewModel::onDecrementTipo,
        onRemoveTipo = viewModel::onRemoveTipo,
        onContinue = viewModel::onAvancar,
        onRetry = viewModel::onRetry,
        // Liberação das reservas acontece no RoomViewModel.onCleared() (cobre voltar, cancelar,
        // início e back de hardware de forma uniforme). Aqui só navegamos.
        onBack = onBack,
        onDismissError = viewModel::dismissError,
    )
}

@Composable
private fun RoomContent(
    state: RoomUiState,
    onSelectComodo: (Comodo) -> Unit,
    onAddTipo: (Long) -> Unit,
    onIncrementTipo: (Long) -> Unit,
    onDecrementTipo: (Long) -> Unit,
    onRemoveTipo: (Long) -> Unit,
    onContinue: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onDismissError: () -> Unit,
) {
    val trecho = state.trecho

    val canContinue = trecho != null && !state.selecionados.isEmpty() && !state.startingSale

    TotemScreenScaffold(
        step = 2,
        icon = Icons.Filled.KingBed,
        totalSteps = 4,
        title = stringRes(R.string.room_title),
        subtitle = stringRes(R.string.room_subtitle),
        footer = {
            TotemSecondaryButton(text = stringRes(R.string.room_back), onClick = onBack)
            Spacer(Modifier.width(TotemTheme.dimens.space12))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                TotemPrimaryButton(
                    text = if (state.startingSale) stringRes(R.string.room_starting_sale)
                    else stringRes(R.string.room_continue),
                    onClick = onContinue,
                    enabled = canContinue,
                )
            }
        },
        // R2: barra de total parcial sempre visível acima do rodapé quando há seleção.
        stickyBottom = if (trecho != null && !state.selecionados.isEmpty()) ({
            SelectedSection(trecho = trecho, selecionados = state.selecionados)
        }) else null,
    ) {
        when {
            trecho == null || state.content is RoomContentState.Loading ->
                TotemLoading(label = stringRes(R.string.room_loading))
            state.content is RoomContentState.Error -> TotemErrorState(
                title = stringRes(R.string.room_error_title),
                message = state.content.message ?: stringRes(R.string.room_error_message),
                actionLabel = stringRes(R.string.room_retry),
                onAction = onRetry,
            )
            else -> TotemScrollFadeColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
            ) {
                TripInfoBanner(trecho = trecho)
                if (state.content is RoomContentState.Poltronas) {
                    Legend()
                }
                if (trecho.poltronaLivre && state.content is RoomContentState.Livres) {
                    FreeSeatingNotice()
                }
                when (val c = state.content) {
                    is RoomContentState.Poltronas -> {
                        SeatGrid(
                            trecho = trecho,
                            assentos = c.assentos,
                            selectedIds = state.selecionados.porId.map { it.id }.toSet(),
                            onClick = onSelectComodo,
                        )
                        val items = buildRoomGridItems(
                            camarotes = emptyList(),
                            tipos = c.tiposLivres,
                        )
                        if (items.isNotEmpty()) {
                            RoomGrid(
                                items = items,
                                trecho = trecho,
                                selecionados = state.selecionados,
                                onSelectComodo = onSelectComodo,
                                onAdd = onAddTipo,
                                onIncrement = onIncrementTipo,
                                onDecrement = onDecrementTipo,
                            )
                        }
                    }
                    is RoomContentState.Camarotes -> {
                        RoomGrid(
                            items = buildRoomGridItems(
                                camarotes = c.camarotes,
                                tipos = c.tiposLivres,
                            ),
                            trecho = trecho,
                            selecionados = state.selecionados,
                            onSelectComodo = onSelectComodo,
                            onAdd = onAddTipo,
                            onIncrement = onIncrementTipo,
                            onDecrement = onDecrementTipo,
                        )
                    }
                    is RoomContentState.Livres -> RoomGrid(
                        items = buildRoomGridItems(
                            camarotes = emptyList(),
                            tipos = c.tipos,
                        ),
                        trecho = trecho,
                        selecionados = state.selecionados,
                        onSelectComodo = onSelectComodo,
                        onAdd = onAddTipo,
                        onIncrement = onIncrementTipo,
                        onDecrement = onDecrementTipo,
                    )
                    else -> Unit
                }
                if (state.erroTransitorio != null) {
                    TransientErrorBanner(
                        // Vazio = erro técnico/rede filtrado (FEAT 04) → texto genérico.
                        message = state.erroTransitorio.ifBlank { stringRes(R.string.room_error_transient) },
                        onDismiss = onDismissError,
                    )
                }
                Spacer(Modifier.height(TotemTheme.dimens.space12))
            }
        }
    }
}

@Composable
private fun Legend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space32, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
    ) {
        LegendDot(color = LegendColors.Free, icon = null, label = stringRes(R.string.room_legend_free))
        LegendDot(color = LegendColors.Selected, icon = SeatSelectedIcon, label = stringRes(R.string.room_legend_selected))
        LegendDot(color = LegendColors.Unavailable, icon = SeatUnavailableIcon, label = stringRes(R.string.room_legend_unavailable))
    }
}

@Composable
private fun LegendDot(color: Color, icon: ImageVector?, label: String) {
    // R3: cor + ícone (✓ selecionado, ✕ indisponível) — não depende só da cor.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = TotemPalette.Paper, modifier = Modifier.size(24.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
            color = TotemPalette.Ink2,
        )
    }
}

private val SeatSelectedIcon: ImageVector get() = Icons.Filled.Check
private val SeatUnavailableIcon: ImageVector get() = Icons.Filled.Close

@Composable
private fun FreeSeatingNotice() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(TotemTheme.dimens.space20),
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space4),
        ) {
            Text(
                text = stringRes(R.string.room_free_seating_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = stringRes(R.string.room_free_seating_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun SeatGrid(
    trecho: Trecho,
    assentos: List<Comodo>,
    selectedIds: Set<Long>,
    onClick: (Comodo) -> Unit,
) {
    val seatById = assentos.associateBy { (it.coluna ?: 0) to (it.linha ?: 0) }
    val rows = trecho.colunas
    val cols = trecho.linhas
    val aisleAfterCol = if (cols >= 4) cols / 2 else 0 // visual aisle gap for 4+ columns

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (rowIdx in 1..rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (colIdx in cols downTo 1) {
                    val key =  (rowIdx to colIdx)
                    val seat = seatById[key]
                    SeatChip(
                        comodo = seat,
                        selected = seat != null && seat.id in selectedIds,
                        onClick = if (seat != null && !seat.isOcupado) {
                            { onClick(seat) }
                        } else null,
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
    comodo: Comodo?,
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        comodo == null -> LegendColors.Empty
        comodo.isOcupado -> LegendColors.Unavailable
        selected -> LegendColors.Selected
        else -> LegendColors.Free
    }
    val fg = when {
        comodo == null -> Color.Transparent
        comodo.isOcupado -> SeatUnavailableText
        selected -> SeatSelectedText
        else -> SeatFreeText
    }
    val label = comodo?.let {
        it.nomeComodo ?: it.nome ?: it.numeracao?.let { n -> String.format(Locale.US, "%02d", n) }
    }.orEmpty()
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier
            .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (label.isNotEmpty()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = fg,
                )
            }
            // R3: mesmo ícone da legenda no canto (estado não só pela cor).
            val stateIcon = when {
                comodo == null -> null
                comodo.isOcupado -> SeatUnavailableIcon
                selected -> SeatSelectedIcon
                else -> null
            }
            if (stateIcon != null) {
                Icon(
                    imageVector = stateIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(20.dp),
                )
            }
        }
    }
}

private sealed interface RoomGridItem {
    val sortKey: Int
    val gridKey: String

    data class Individual(val comodo: Comodo) : RoomGridItem {
        override val sortKey: Int = sortKeyFor(comodo.nome.orEmpty())
        override val gridKey: String = "c-${comodo.id}"
    }

    data class Tipo(val bucket: TipoComodoBucket) : RoomGridItem {
        override val sortKey: Int = sortKeyFor(bucket.tipo.nome)
        override val gridKey: String = "t-${bucket.tipo.id}"
    }
}


private fun buildRoomGridItems(
    camarotes: List<Comodo>,
    tipos: List<TipoComodoBucket>,
): List<RoomGridItem> {
    val tipoItems = tipos
        .filter { it.tipo.id != TIPO_ID_VEICULO }
        .map { RoomGridItem.Tipo(it) }
    val individualItems = camarotes.map { RoomGridItem.Individual(it) }
    return (tipoItems + individualItems).sortedBy { it.sortKey }
}

@Composable
private fun RoomGrid(
    items: List<RoomGridItem>,
    trecho: Trecho,
    selecionados: SelecaoState,
    onSelectComodo: (Comodo) -> Unit,
    onAdd: (Long) -> Unit,
    onIncrement: (Long) -> Unit,
    onDecrement: (Long) -> Unit,
) {
    val selectedIds = selecionados.porId.map { it.id }.toSet()
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 900.dp),
    ) {
        items(items, key = { it.gridKey }) { item ->
            when (item) {
                is RoomGridItem.Individual -> {
                    val c = item.comodo
                    RoomCard(
                        name = (c.nomeComodo ?: c.nome ?: c.numeracao?.toString().orEmpty()).uppercase(),
                        capacity = c.quantidade,
                        price = formatMoney(trecho.precoDoComodo(c.valor, c.tipoComodidadeId) + trecho.taxaDeEmbarque),
                        disabled = c.isOcupado,
                        selected = c.id in selectedIds,
                        onClick = { onSelectComodo(c) },
                    )
                }
                is RoomGridItem.Tipo -> {
                    val bucket = item.bucket
                    val qty = selecionados.porTipo[bucket.tipo.id] ?: 0
                    RoomCard(
                        name = bucket.tipo.nome.uppercase(),
                        capacity = bucket.livre.quantidade,
                        price = formatMoney(trecho.precoDoComodo(null, bucket.tipo.id) + trecho.taxaDeEmbarque),
                        disabled = bucket.livre.quantidade == 0,
                        selected = qty > 0,
                        quantity = qty,
                        onClick = { if (qty == 0) onAdd(bucket.tipo.id) },
                        onIncrement = { onIncrement(bucket.tipo.id) },
                        onDecrement = { onDecrement(bucket.tipo.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomCard(
    name: String,
    capacity: Int,
    price: String,
    disabled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    quantity: Int = 0,
    onIncrement: (() -> Unit)? = null,
    onDecrement: (() -> Unit)? = null,
) {
    // Selecionado: fundo azul claro; borda fina na cor de destaque quando selecionado,
    // com o topo mais grosso que acompanha a curva dos cantos (como border-top no CSS).
    val borderColor = if (selected) TotemPalette.Accent else TotemPalette.Hairline
    val borderWidth = if (selected) 1.dp else 1.5.dp
    val bg = if (selected) TotemPalette.AccentTint else TotemPalette.Paper
    val cardRadius = TotemTheme.dimens.radiusLg
    val nameColor = if (disabled) TotemPalette.InkMuted else TotemPalette.Ink
    val priceColor = if (selected) TotemPalette.Accent else TotemPalette.Ink

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (disabled) 0.5f else 1f)
            .clip(RoundedCornerShape(TotemTheme.dimens.radiusLg))
            .drawWithContent {
                drawContent()
                drawCardBorder(
                    color = borderColor,
                    side = borderWidth.toPx(),
                    top = 4.dp.toPx(),
                    radius = cardRadius.toPx(),
                )
            }
            .clickable(enabled = !disabled, onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
    ) {
        Column(
            modifier = Modifier.padding(TotemTheme.dimens.space20),
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val isRede = "rede" in name.lowercase()
                Icon(
                    imageVector = if (isRede) {
                        ImageVector.vectorResource(R.drawable.ic_rede)
                    } else {
                        roomIcon(name)
                    },
                    contentDescription = null,
                    tint = if (selected) TotemPalette.Accent else TotemPalette.Ink,
                    modifier = if (isRede) Modifier.size(width = 54.dp, height = 28.dp) else Modifier.size(28.dp),
                )
                CapacityBadge(capacity = capacity)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                    ),
                    color = nameColor,
                )
                Text(
                    text = stringRes(R.string.room_value_label).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                    ),
                    color = TotemPalette.InkMuted,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = price,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = priceColor,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (selected && onIncrement != null && onDecrement != null) {
                    QtyStepper(
                        quantity = quantity,
                        onIncrement = onIncrement,
                        onDecrement = onDecrement,
                    )
                }
            }
        }
    }
}

@Composable
private fun CapacityBadge(capacity: Int) {
    Surface(
        color = TotemPalette.Accent,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusPill),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = TotemPalette.Paper,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = capacity.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TotemPalette.Paper,
            )
        }
    }
}

@Composable
private fun QtyStepper(
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        StepperButton(
            icon = Icons.Filled.Remove,
            filled = false,
            description = stringRes(R.string.room_decrement),
            onClick = onDecrement,
        )
        Text(
            text = quantity.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TotemPalette.Ink,
            modifier = Modifier.widthIn(min = 32.dp),
            textAlign = TextAlign.Center,
        )
        StepperButton(
            icon = Icons.Filled.Add,
            filled = true,
            description = stringRes(R.string.room_increment),
            onClick = onIncrement,
        )
    }
}

@Composable
private fun StepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    filled: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    // Padrão do site: "+" azul preenchido com símbolo branco; "−" azul só contorno.
    Surface(
        color = if (filled) TotemPalette.Accent else Color.Transparent,
        contentColor = if (filled) TotemPalette.Paper else TotemPalette.Accent,
        border = if (filled) null else BorderStroke(2.dp, TotemPalette.Accent),
        shape = CircleShape,
        // R1: alvo de toque de 64 dp (antes 36 dp).
        modifier = Modifier
            .size(TotemTheme.dimens.touchTarget)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

private fun roomIcon(name: String): androidx.compose.ui.graphics.vector.ImageVector {
    val lower = name.lowercase()
    return when {
        "rede" in lower -> Icons.Filled.Waves
        "camarote" in lower -> Icons.Filled.KingBed
        "suíte" in lower || "suite" in lower -> Icons.Filled.Bed
        "poltrona" in lower -> Icons.Filled.AirlineSeatReclineNormal
        else -> Icons.Filled.Bed
    }
}

/**
 * R2: barra de total parcial (fixa acima do rodapé): quantidade de lugares selecionados e soma
 * dos valores exibidos nos cards (mesmo cálculo: preço do cômodo + taxa de embarque). É parcial —
 * seguro e eventuais ajustes do backend entram depois.
 */
@Composable
private fun SelectedSection(
    trecho: Trecho,
    selecionados: SelecaoState,
) {
    val quantidade = selecionados.porId.size + selecionados.porTipo.values.sum()
    val total = selecionados.porId.sumOf { trecho.precoDoComodo(it.valor, it.tipoComodidadeId) + trecho.taxaDeEmbarque } +
        selecionados.porTipo.entries.sumOf { (tipoId, qtd) -> (trecho.precoDoComodo(null, tipoId) + trecho.taxaDeEmbarque) * qtd }
    Surface(color = TotemPalette.AccentTint, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TotemTheme.dimens.space32, vertical = TotemTheme.dimens.space16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = androidx.compose.ui.res.pluralStringResource(R.plurals.room_selected_count, quantidade, quantidade),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TotemPalette.Ink,
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8)) {
                Text(
                    text = stringRes(R.string.room_partial_total),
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

@Composable
private fun TransientErrorBanner(message: String, onDismiss: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TotemTheme.dimens.space16, vertical = TotemTheme.dimens.space8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

// Cores espelhadas do site (Tailwind em StepSelecionarComodo.vue): livre = green-500,
// selecionado = blue-500, indisponível/ocupado = gray-400. Célula vazia = gray-200.
private object LegendColors {
    val Free = Color(0xFF22C55E) // green-500
    val Selected = TotemPalette.Accent
    val Unavailable = Color(0xFF9CA3AF) // gray-400
    val Empty = Color(0xFFE5E7EB) // gray-200
}

// No site o número do assento é branco em todos os estados (!tw-text-white).
private val SeatFreeText = TotemPalette.Paper
private val SeatSelectedText = TotemPalette.Paper
private val SeatUnavailableText = TotemPalette.Paper

private fun formatMoney(value: Double): String {
    val formatted = String.format(Locale.forLanguageTag("pt-BR"), "%,.2f", value)
    return "R$ $formatted"
}

/**
 * Resumo da viagem (sem fundo, borda fina): header com a embarcação e, abaixo, saída à esquerda e chegada
 * prevista à direita (data, horário e cidade), ligadas por uma linha tracejada com a duração no meio.
 */
@Composable
private fun TripInfoBanner(trecho: Trecho) {
    val saida = LocalDateTime.of(trecho.dataEmbarque, trecho.horario)
    val chegada = saida.plusMinutes(trecho.tempoViagemMinutos.toLong())
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = TotemPalette.Paper,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
        border = BorderStroke(1.dp, TotemPalette.Hairline),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TotemTheme.dimens.space20, vertical = TotemTheme.dimens.space16),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
            ) {
                VesselChip(embarcacao = trecho.embarcacao)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = trecho.embarcacao.ifEmpty { "EMBARCAÇÃO" },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = TotemPalette.Ink,
                        maxLines = 1,
                    )
                    Text(
                        text = vesselLabel(trecho.embarcacao),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                        ),
                        color = TotemPalette.InkMuted,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TotemTheme.dimens.space20, vertical = TotemTheme.dimens.space20),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
            ) {
                TripEndpoint(
                    label = stringRes(R.string.room_departure),
                    moment = saida,
                    cidade = trecho.municipioOrigem.nome,
                    alignEnd = false,
                )
                DurationConnector(
                    duration = formatDuration(trecho.tempoViagemMinutos),
                    modifier = Modifier.weight(1f),
                )
                TripEndpoint(
                    label = stringRes(R.string.room_arrival_expected),
                    moment = chegada,
                    cidade = trecho.municipioDestino.nome,
                    alignEnd = true,
                )
            }
        }
    }
}

@Composable
private fun VesselChip(embarcacao: String) {
    Surface(
        color = TotemPalette.AccentTint,
        contentColor = TotemPalette.Accent,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusSm),
        modifier = Modifier.size(56.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = vesselIcon(embarcacao),
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

/** Uma ponta da viagem: rótulo, data, horário em destaque e cidade. */
@Composable
private fun TripEndpoint(label: String, moment: LocalDateTime, cidade: String, alignEnd: Boolean) {
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = TotemPalette.InkMuted,
        )
        Text(
            text = moment.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TotemPalette.Ink,
        )
        Text(
            text = moment.format(DateTimeFormatter.ofPattern("HH'H'mm")),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = TotemPalette.Ink,
        )
        Text(
            text = cidade,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = TotemPalette.Ink,
            maxLines = 1,
        )
    }
}

/** Linha tracejada da origem ao destino, com a duração da viagem numa pílula no meio. */
@Composable
private fun DurationConnector(duration: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.height(40.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().height(2.dp)) {
            drawLine(
                color = TotemPalette.Neutral400,
                start = Offset(0f, size.height / 2),
                end = Offset(size.width, size.height / 2),
                strokeWidth = size.height,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )
        }
        Surface(
            // Fundo opaco pra esconder a linha atrás da pílula.
            color = TotemPalette.Paper,
            shape = RoundedCornerShape(TotemTheme.dimens.radiusPill),
        ) {
            Text(
                text = duration,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TotemPalette.Ink2,
            )
        }
    }
}

// Mesmo formato do web (formatarTempoViagem): "48H00", "02H30".
private fun formatDuration(minutes: Int): String = "%02dH%02d".format(minutes / 60, minutes % 60)

private fun vesselIcon(embarcacao: String): androidx.compose.ui.graphics.vector.ImageVector =
    when (EmbarcacaoCategoria.deNome(embarcacao)) {
        EmbarcacaoCategoria.Lancha -> Icons.Filled.Sailing
        EmbarcacaoCategoria.Catamara -> Icons.Filled.DirectionsBoatFilled
        EmbarcacaoCategoria.Navio -> Icons.Filled.Anchor
        EmbarcacaoCategoria.FerryBoat -> Icons.Filled.DirectionsBoat
    }

private fun vesselLabel(embarcacao: String): String = EmbarcacaoCategoria.deNome(embarcacao).rotulo

@Composable
private fun stringRes(id: Int): String = androidx.compose.ui.res.stringResource(id)

/**
 * Borda do card de cômodo no estilo CSS `border: side; border-top-width: top`: anel entre o
 * contorno externo arredondado e um contorno interno recuado — no topo o recuo é maior, então a
 * faixa grossa vai afinando ao contornar os cantos até virar a borda lateral.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCardBorder(
    color: Color,
    side: Float,
    top: Float,
    radius: Float,
) {
    val w = size.width
    val h = size.height
    val outer = RoundRect(0f, 0f, w, h, CornerRadius(radius, radius))
    val topCorner = CornerRadius((radius - side).coerceAtLeast(0f), (radius - top).coerceAtLeast(0f))
    val bottomCorner = CornerRadius((radius - side).coerceAtLeast(0f), (radius - side).coerceAtLeast(0f))
    val inner = RoundRect(
        left = side,
        top = top,
        right = w - side,
        bottom = h - side,
        topLeftCornerRadius = topCorner,
        topRightCornerRadius = topCorner,
        bottomRightCornerRadius = bottomCorner,
        bottomLeftCornerRadius = bottomCorner,
    )
    val path = Path().apply {
        fillType = PathFillType.EvenOdd
        addRoundRect(outer)
        addRoundRect(inner)
    }
    drawPath(path, color)
}
