package com.example.passagenexpress.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

/**
 * Select do totem: campo com rótulo + valor e seta que gira ao abrir; o menu abre logo abaixo,
 * na mesma largura do campo, com itens altos (toque fácil) e o item atual destacado em azul com ✓.
 *
 * O menu é um popup (subcomposição própria), então o idioma é reaplicado via [ProvideDialogLocale].
 */
@Composable
fun <T> TotemSelect(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(if (expanded) 180f else 0f, label = "selectArrow")
    val shape = RoundedCornerShape(16.dp)

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val fieldWidth = maxWidth
        Surface(
            shape = shape,
            color = TotemPalette.Paper,
            border = BorderStroke(
                width = if (expanded) 2.dp else 1.5.dp,
                color = if (expanded) TotemPalette.Accent else TotemPalette.Hairline,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TotemTheme.dimens.touchTarget)
                .clip(shape)
                .clickable { expanded = true },
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = TotemTheme.dimens.space16,
                    vertical = TotemTheme.dimens.space12,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TotemPalette.InkMuted,
                    )
                    Text(
                        text = optionLabel(selected),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TotemPalette.Ink,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(TotemPalette.Primary100, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TotemPalette.Accent,
                        modifier = Modifier.rotate(arrowRotation),
                    )
                }
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            offset = DpOffset(0.dp, 8.dp),
            shape = shape,
            containerColor = TotemPalette.Paper,
            border = BorderStroke(1.dp, TotemPalette.Hairline),
            shadowElevation = 8.dp,
            tonalElevation = 0.dp,
            modifier = Modifier.width(fieldWidth),
        ) {
            ProvideDialogLocale {
                Column(
                    modifier = Modifier.padding(horizontal = TotemTheme.dimens.space8),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    options.forEach { option ->
                        SelectOption(
                            text = optionLabel(option),
                            selected = option == selected,
                            onClick = {
                                onSelect(option)
                                expanded = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectOption(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(if (selected) TotemPalette.Primary100 else TotemPalette.Paper, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = TotemTheme.dimens.space16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) TotemPalette.Accent else TotemPalette.Ink,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = TotemPalette.Accent,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
