package com.example.passagenexpress.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

@Composable
fun TotemPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailingArrow: Boolean = true,
    accent: Boolean = true,
) {
    val container = if (accent) TotemPalette.Accent else TotemPalette.Ink
    val disabled = TotemPalette.PaperDim
    val onContent = TotemPalette.Paper
    val onDisabled = TotemPalette.InkMuted
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .totemPressScale(interactionSource, enabled)
            .heightIn(min = TotemTheme.dimens.ctaHeight),
        shape = RoundedCornerShape(TotemTheme.dimens.radiusPill),
        contentPadding = PaddingValues(
            horizontal = TotemTheme.dimens.space36,
            vertical = TotemTheme.dimens.space16,
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = onContent,
            disabledContainerColor = disabled,
            disabledContentColor = onDisabled,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
        ) {
            if (leading != null) leading()
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            if (trailingArrow && enabled) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                )
            }
        }
    }
}

@Composable
fun TotemSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val cancelSlot = LocalFooterCancelSlot.current
    if (cancelSlot == null) {
        TotemTextActionButton(
            text = text,
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        )
        return
    }
    // No rodapé do scaffold com "Cancelar" ativo: Voltar | Cancelar lado a lado.
    DisposableEffect(cancelSlot) {
        cancelSlot.claimed = true
        onDispose { cancelSlot.claimed = false }
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
    ) {
        TotemTextActionButton(
            text = text,
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            onClick = onClick,
            modifier = Modifier,
            enabled = enabled,
        )
        Box(
            Modifier
                .width(1.dp)
                .height(32.dp)
                .background(TotemPalette.Hairline),
        )
        TotemCancelButton(text = cancelSlot.label, onClick = cancelSlot.onCancel)
    }
}

/**
 * "Cancelar" do rodapé do [TotemScreenScaffold]. O scaffold fornece isto dentro do rodapé; o
 * [TotemSecondaryButton] (Voltar) o reivindica e desenha "Voltar | Cancelar" juntos. Se a tela não
 * tiver Voltar no rodapé, [claimed] fica falso e o próprio scaffold desenha o Cancelar sozinho.
 */
@Stable
internal class FooterCancelSlot(val label: String, val onCancel: () -> Unit) {
    var claimed by mutableStateOf(false)
}

internal val LocalFooterCancelSlot = staticCompositionLocalOf<FooterCancelSlot?> { null }

/**
 * "Cancelar" destrutivo (C3/G3): pílula com contorno e texto vermelho (Error) e ícone ✕, distinto
 * do "Voltar" neutro. Padrão de "Cancelar compra"/"Cancelar pagamento" no totem. Para fechar um
 * diálogo sem efeito destrutivo (ex.: filtros), use `danger = false` (visual neutro do Voltar).
 */
@Composable
fun TotemCancelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = true,
) {
    TotemTextActionButton(
        text = text,
        icon = Icons.Filled.Close,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        color = if (danger) TotemPalette.Error else TotemPalette.Accent,
    )
}

@Composable
private fun TotemTextActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    color: androidx.compose.ui.graphics.Color = TotemPalette.Accent,
) {
    // Contorno azul em pílula: par "outline" do Avançar sólido (mesma cor, mesma altura).
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .totemPressScale(interactionSource, enabled)
            .heightIn(min = TotemTheme.dimens.ctaHeight),
        shape = RoundedCornerShape(TotemTheme.dimens.radiusPill),
        border = BorderStroke(1.5.dp, if (enabled) color else TotemPalette.Outline),
        contentPadding = PaddingValues(
            horizontal = TotemTheme.dimens.space24,
            vertical = TotemTheme.dimens.space12,
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = color,
            disabledContentColor = TotemPalette.InkMuted,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

@Preview(name = "Primary button", widthDp = 320, heightDp = 80)
@Composable
private fun TotemPrimaryButtonPreview() {
    TotemTheme {
        Row(modifier = Modifier.padding(16.dp)) {
            TotemPrimaryButton(text = "Continuar", onClick = {})
        }
    }
}

@Preview(name = "Secondary button", widthDp = 320, heightDp = 80)
@Composable
private fun TotemSecondaryButtonPreview() {
    TotemTheme {
        Row(modifier = Modifier.padding(16.dp)) {
            TotemSecondaryButton(text = "Voltar", onClick = {})
        }
    }
}
