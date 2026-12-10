package com.example.passagenexpress.feature.bus.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme
import com.example.passagenexpress.feature.bus.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

internal val LocaleBR: Locale = Locale.forLanguageTag("pt-BR")

internal fun formatMoney(value: Double): String =
    "R$ " + String.format(LocaleBR, "%,.2f", value)

internal fun formatTime(dt: LocalDateTime): String = dt.format(DateTimeFormatter.ofPattern("HH:mm"))

/**
 * T3: duração em minutos. O back manda texto livre ("6h 30m", "06:30", "6h", "45m", "390 min");
 * se não der pra ler, calcula pela saída/chegada. Null quando não há como saber.
 */
internal fun duracaoMinutos(raw: String, saida: LocalDateTime? = null, chegada: LocalDateTime? = null): Int? {
    val txt = raw.trim().lowercase(Locale.ROOT)
    val porTexto: Int? = when {
        txt.isEmpty() -> null
        Regex("^(\\d{1,3}):(\\d{2})(:\\d{2})?$").matches(txt) -> {
            val (h, m) = txt.split(":").let { it[0].toInt() to it[1].toInt() }
            h * 60 + m
        }
        else -> {
            val h = Regex("(\\d+)\\s*h").find(txt)?.groupValues?.get(1)?.toIntOrNull()
            val m = Regex("(\\d+)\\s*m").find(txt)?.groupValues?.get(1)?.toIntOrNull()
            if (h == null && m == null) null else (h ?: 0) * 60 + (m ?: 0)
        }
    }
    if (porTexto != null && porTexto > 0) return porTexto
    if (saida != null && chegada != null && chegada.isAfter(saida)) {
        return java.time.Duration.between(saida, chegada).toMinutes().toInt()
    }
    return null
}

/** T3: "6 h 30 min" / "6 h" / "45 min". Null se [minutos] for null. */
@Composable
internal fun duracaoLegivel(minutos: Int?): String? {
    if (minutos == null || minutos <= 0) return null
    val h = minutos / 60
    val m = minutos % 60
    return when {
        h == 0 -> stringResource(R.string.bus_duration_m, m)
        m == 0 -> stringResource(R.string.bus_duration_h, h)
        else -> stringResource(R.string.bus_duration_hm, h, m)
    }
}

internal fun formatShortDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEE, dd/MM", LocaleBR)).replaceFirstChar { it.uppercase(LocaleBR) }

internal fun formatLongDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM", LocaleBR)).replaceFirstChar { it.uppercase(LocaleBR) }

// ---------------------------------------------------------------------------
// Calendário — cópia do calendário do fluxo de barco (TripScreen), mantido separado pra não
// mexer no fluxo hidroviário já validado.
// ---------------------------------------------------------------------------

private val ORDERED_DOW = listOf(
    DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY,
)

@Composable
internal fun BusCalendar(
    selected: LocalDate?,
    visibleMonth: YearMonth,
    minDate: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
    /** Dia marcado como referência (ex.: a ida, quando escolhendo a volta). */
    highlighted: LocalDate? = null,
    /** false quando o calendário vai dentro de outro card (sem borda própria). */
    bordered: Boolean = true,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = TotemPalette.Paper,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
        border = if (bordered) BorderStroke(1.5.dp, TotemPalette.Hairline) else null,
    ) {
        Column(
            modifier = Modifier.padding(TotemTheme.dimens.space12),
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
        ) {
            val monthLabel = visibleMonth.month.getDisplayName(TextStyle.FULL, LocaleBR)
                .replaceFirstChar { it.uppercase(LocaleBR) } + " " + visibleMonth.year
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
                ) {
                    Icon(Icons.Filled.CalendarMonth, null, tint = TotemPalette.Ink, modifier = Modifier.size(20.dp))
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TotemPalette.Ink,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8)) {
                    CalendarArrow(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        description = stringResource(R.string.bus_calendar_prev),
                        enabled = YearMonth.from(minDate) < visibleMonth,
                        onClick = onPrevMonth,
                    )
                    CalendarArrow(
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        description = stringResource(R.string.bus_calendar_next),
                        enabled = true,
                        onClick = onNextMonth,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ORDERED_DOW.forEach { dow ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            // C10: dia da semana legível (18 sp, Ink2), sem caixa-alta miúda.
                            text = dow.getDisplayName(TextStyle.SHORT_STANDALONE, LocaleBR)
                                .take(3)
                                .replaceFirstChar { it.uppercase(LocaleBR) },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
                            color = TotemPalette.Ink2,
                        )
                    }
                }
            }
            val firstOfMonth = visibleMonth.atDay(1)
            val leading = firstOfMonth.dayOfWeek.value % 7
            val days = visibleMonth.lengthOfMonth()
            val totalCells = ((leading + days + 6) / 7) * 7
            // T7: 8 dp entre os dias (dedo grande não acerta o vizinho).
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                var cell = 0
                while (cell < totalCells) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(7) { col ->
                            val dayNumber = cell + col - leading + 1
                            val cellMod = Modifier.weight(1f).aspectRatio(1.6f)
                            if (dayNumber in 1..days) {
                                val date = visibleMonth.atDay(dayNumber)
                                DayCell(
                                    modifier = cellMod,
                                    date = date,
                                    isSelected = date == selected,
                                    isHighlighted = date == highlighted,
                                    isToday = date == LocalDate.now(),
                                    selectable = !date.isBefore(minDate),
                                    onClick = { onSelect(date) },
                                )
                            } else {
                                Box(modifier = cellMod)
                            }
                        }
                    }
                    cell += 7
                }
            }
        }
    }
}

@Composable
private fun CalendarArrow(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        color = TotemPalette.Paper,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, TotemPalette.Outline),
        modifier = Modifier
            // T7: seta do mês com alvo de toque de 64 dp.
            .size(TotemTheme.dimens.touchTarget)
            .clip(RoundedCornerShape(10.dp))
            .alpha(if (enabled) 1f else 0.35f)
            .let { if (enabled) it.clickable(onClick = onClick) else it },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = TotemPalette.Ink, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun DayCell(
    modifier: Modifier,
    date: LocalDate,
    isSelected: Boolean,
    isHighlighted: Boolean,
    isToday: Boolean,
    selectable: Boolean,
    onClick: () -> Unit,
) {
    val bg = when {
        isSelected -> TotemPalette.Accent
        isHighlighted -> TotemPalette.AccentTint
        else -> Color.Transparent
    }
    val fg = when {
        isSelected -> TotemPalette.Paper
        !selectable -> TotemPalette.InkSoft
        isToday -> TotemPalette.Accent
        else -> TotemPalette.Ink
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .let { if (selectable) it.clickable(onClick = onClick) else it }
            .alpha(if (selectable || isSelected) 1f else 0.45f),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fg,
        )
    }
}

/** Faixa de resumo da rota (origem → destino · data) usada no topo das telas do fluxo. */
@Composable
internal fun RouteBanner(
    origem: String,
    destino: String,
    detalhe: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = TotemPalette.AccentTint,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusSm),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TotemTheme.dimens.space16, vertical = TotemTheme.dimens.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
        ) {
            Text(
                text = "$origem → $destino",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TotemPalette.Ink,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            if (detalhe != null) {
                Text(
                    text = detalhe,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TotemPalette.Accent,
                )
            }
        }
    }
}

internal fun formatFullDate(dt: LocalDateTime): String = dt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

// ---------------------------------------------------------------------------
// Banner da viagem — mesmo visual do `TripInfoBanner` do barco (RoomScreen): sem fundo, borda
// fina; header com a viação e, abaixo, saída à esquerda e chegada à direita ligadas por uma
// linha tracejada com a duração no meio.
// ---------------------------------------------------------------------------

@Composable
internal fun BusTripInfoBanner(
    empresa: String,
    classe: String,
    origem: String,
    destino: String,
    saida: LocalDateTime,
    /** null = chegada desconhecida (ex.: perna intermediária de conexão) — mostra só a cidade. */
    chegada: LocalDateTime?,
    /** Duração formatada pelo back; null/vazia = só a linha tracejada. */
    duracao: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = TotemPalette.Paper,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
        border = BorderStroke(1.5.dp, TotemPalette.Outline),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TotemTheme.dimens.space20, vertical = TotemTheme.dimens.space16),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
            ) {
                BusChip()
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = empresa.ifBlank { stringResource(R.string.bus_vehicle_fallback) },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
                        color = TotemPalette.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (classe.isNotBlank()) {
                        Text(
                            text = classe,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TotemPalette.Ink2,
                        )
                    }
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
                    label = stringResource(R.string.bus_label_departure),
                    moment = saida,
                    cidade = origem,
                    alignEnd = false,
                )
                DurationConnector(duration = duracao?.takeIf { it.isNotBlank() }, modifier = Modifier.weight(1f))
                TripEndpoint(
                    label = stringResource(R.string.bus_label_arrival_expected),
                    moment = chegada,
                    cidade = destino,
                    alignEnd = true,
                )
            }
        }
    }
}

/** Ícone do ônibus em azul claro — par do `VesselChip` do barco. */
@Composable
internal fun BusChip(modifier: Modifier = Modifier) {
    Surface(
        color = TotemPalette.AccentTint,
        contentColor = TotemPalette.Accent,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusSm),
        modifier = modifier.size(56.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.DirectionsBus, contentDescription = null, modifier = Modifier.size(28.dp))
        }
    }
}

/** Uma ponta da viagem: rótulo, data, horário em destaque e cidade (sem data/hora se desconhecidas). */
@Composable
private fun TripEndpoint(label: String, moment: LocalDateTime?, cidade: String, alignEnd: Boolean) {
    Column(
        // Nome de terminal pode ser longo: limita a largura pra sobrar espaço pra linha da duração.
        modifier = Modifier.widthIn(max = 280.dp),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = TotemPalette.InkMuted)
        if (moment != null) {
            Text(
                text = formatFullDate(moment),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TotemPalette.Ink,
            )
            Text(
                text = formatTime(moment),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = TotemPalette.Ink,
            )
        }
        Text(
            text = cidade,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = TotemPalette.Ink,
            textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Linha tracejada da origem ao destino, com a duração numa pílula no meio (quando conhecida). */
@Composable
private fun DurationConnector(duration: String?, modifier: Modifier = Modifier) {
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
        if (duration != null) {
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
                    maxLines = 1,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Resumo da compra — mesmos blocos do `ResumoCard` do pagamento de barco (PaymentScreen).
// ---------------------------------------------------------------------------

/** Rótulo de seção pequeno e em caixa alta, fora do box ("RESUMO DA COMPRA"). */
@Composable
internal fun BusSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
        color = TotemPalette.InkMuted,
        modifier = modifier,
    )
}

/** Linha do veículo: ícone em azul claro + viação + classe; [tag] opcional à direita (Ida/Volta). */
@Composable
internal fun BusVehicleBox(empresa: String, classe: String, tag: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(TotemPalette.Primary100, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.DirectionsBus, null, tint = TotemPalette.Accent, modifier = Modifier.size(28.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = empresa.ifBlank { stringResource(R.string.bus_vehicle_fallback) },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TotemPalette.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (classe.isNotBlank()) {
                Text(text = classe, style = MaterialTheme.typography.bodySmall, color = TotemPalette.InkMuted)
            }
        }
        if (tag != null) {
            Surface(color = TotemPalette.AccentTint, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = tag.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = TotemPalette.Accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/** Parada da linha do tempo do resumo. [hora] vazia = horário desconhecido. */
internal data class TimelineParada(val hora: String, val local: String, val detalhe: String?)

/**
 * Linha do tempo partida → chegada: bolinha vazada nas saídas, cheia no destino final, traço
 * ligando. Em conexões entram as paradas intermediárias (uma por perna).
 */
@Composable
internal fun RouteTimeline(paradas: List<TimelineParada>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        paradas.forEachIndexed { i, p ->
            val ultima = i == paradas.lastIndex
            if (i > 0) {
                // Trecho do trilho entre as paradas; emenda com as pontas desenhadas em cada TimelineStop.
                Box(
                    modifier = Modifier
                        .padding(start = TIMELINE_TIME_WIDTH + 7.dp)
                        .width(2.dp)
                        .height(TotemTheme.dimens.space12)
                        .background(TotemPalette.AccentSoft),
                )
            }
            TimelineStop(
                hora = p.hora,
                local = p.local,
                filled = ultima,
                detalhe = p.detalhe,
                lineAbove = i > 0,
                lineBelow = !ultima,
            )
        }
    }
}

private val TIMELINE_TIME_WIDTH = 72.dp

@Composable
private fun TimelineStop(
    hora: String,
    local: String,
    filled: Boolean,
    detalhe: String?,
    lineAbove: Boolean,
    lineBelow: Boolean,
) {
    // Altura intrínseca: o trilho (coluna da bolinha) estica até o fim do texto, sem buraco.
    Row(modifier = Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
        Text(
            text = hora,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TotemPalette.Ink,
            modifier = Modifier.width(TIMELINE_TIME_WIDTH),
        )
        Column(
            modifier = Modifier.width(16.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(4.dp)
                    .background(if (lineAbove) TotemPalette.AccentSoft else Color.Transparent),
            )
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .then(
                        if (filled) {
                            Modifier.background(TotemPalette.Accent, CircleShape)
                        } else {
                            Modifier.border(2.5.dp, TotemPalette.Accent, CircleShape)
                        },
                    ),
            )
            if (lineBelow) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(TotemPalette.AccentSoft),
                )
            }
        }
        Column(modifier = Modifier.padding(start = TotemTheme.dimens.space16)) {
            Text(
                text = local,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TotemPalette.Ink,
            )
            if (detalhe != null) {
                Text(text = detalhe, style = MaterialTheme.typography.bodyMedium, color = TotemPalette.InkMuted)
            }
        }
    }
}

@Composable
internal fun SummaryDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(TotemPalette.Hairline),
    )
}

@Composable
internal fun ResumoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = TotemPalette.Ink2)
        Spacer(Modifier.width(TotemTheme.dimens.space12))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = TotemPalette.Ink,
        )
    }
}
