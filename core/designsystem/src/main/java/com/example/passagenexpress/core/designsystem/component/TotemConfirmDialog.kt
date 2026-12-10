package com.example.passagenexpress.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

/**
 * Diálogo de confirmação do totem. A ação segura ([primaryLabel], ex.: "Continuar comprando") é o
 * botão principal; a destrutiva ([dangerLabel], ex.: "Cancelar compra") fica em vermelho, abaixo.
 * Tocar fora equivale à ação segura.
 */
@Composable
fun TotemConfirmDialog(
    title: String,
    message: String?,
    primaryLabel: String,
    onPrimary: () -> Unit,
    dangerLabel: String?,
    onDanger: () -> Unit,
    countdown: Int? = null,
) {
    Dialog(
        onDismissRequest = onPrimary,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // Entrada: fade + leve crescimento (0,94 → 1), curta. Indica "isto apareceu por cima".
        val motion = TotemTheme.motion
        val appear = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            appear.animateTo(1f, tween(motion.durationBase, easing = motion.easeOut))
        }
        ProvideDialogLocale {
            Surface(
                shape = RoundedCornerShape(TotemTheme.dimens.radiusXl),
                color = TotemPalette.Paper,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .graphicsLayer {
                        val t = appear.value
                        alpha = t
                        val s = 0.94f + 0.06f * t
                        scaleX = s
                        scaleY = s
                    }
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(0.9f),
            ) {
                Column(
                    modifier = Modifier.padding(TotemTheme.dimens.space32),
                    verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = TotemPalette.Ink,
                    )
                    if (!message.isNullOrBlank()) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TotemPalette.Ink2,
                        )
                    }
                    if (countdown != null) {
                        Text(
                            text = countdown.toString(),
                            style = MaterialTheme.typography.displayLarge,
                            color = TotemPalette.Accent,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                    }
                    TotemPrimaryButton(
                        text = primaryLabel,
                        onClick = onPrimary,
                        trailingArrow = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (dangerLabel != null) {
                        TotemCancelButton(
                            text = dangerLabel,
                            onClick = onDanger,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
