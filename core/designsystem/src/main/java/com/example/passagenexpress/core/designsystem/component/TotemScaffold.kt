package com.example.passagenexpress.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.passagenexpress.core.designsystem.R
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

/**
 * Ação de cancelar a compra e voltar ao início. Provida pelo chrome (`TotemAppChrome`) e
 * consumida por [TotemScreenScaffold], que desenha um botão sutil no rodapé de toda flow screen.
 * null = sem cancelar (ex.: fora do chrome).
 */
val LocalTotemCancelAction = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * Wraps a screen with optional title/subtitle header + body + sticky footer slot.
 *
 * Com `step` (ex.: `2`), o cabeçalho vira o de etapa: chip "Etapa 2 de 4" + barra segmentada de
 * progresso e, abaixo, o ícone da etapa ([icon], num quadrado colorido) ao lado do título e do
 * subtítulo, alinhados à esquerda. Sem `step`, cabeçalho centralizado simples (`eyebrow` só
 * aparece nesse modo).
 */
@Composable
fun TotemScreenScaffold(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    eyebrow: String? = null,
    step: Int? = null,
    totalSteps: Int = 6,
    icon: ImageVector? = null,
    onFilterClick: (() -> Unit)? = null,
    showCancel: Boolean = true,
    footer: (@Composable () -> Unit)? = null,
    stickyBottom: (@Composable () -> Unit)? = null,
    body: @Composable () -> Unit,
) {
    val cancelAction = LocalTotemCancelAction.current
    val statusBar = LocalTotemStatusBar.current?.let { base ->
        var merged = base
        if (step != null) merged = merged.copy(currentStep = step, totalSteps = totalSteps)
        if (onFilterClick != null) merged = merged.copy(onFilterClick = onFilterClick)
        merged
    }
    val showInlineEyebrow = eyebrow != null && step == null
    Surface(
        modifier = modifier.fillMaxSize(),
        color = TotemPalette.Paper,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (statusBar != null) {
                TotemStatusBar(state = statusBar)
            }
            if (step != null && title != null) {
                StepHeader(
                    step = step,
                    totalSteps = totalSteps,
                    icon = icon,
                    title = title,
                    subtitle = subtitle,
                )
            } else if (showInlineEyebrow || title != null) {
                ScaffoldHeader(
                    eyebrow = if (showInlineEyebrow) eyebrow else null,
                    title = title,
                    subtitle = subtitle,
                )

            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = TotemTheme.dimens.stagePaddingH),
                contentAlignment = Alignment.TopStart,
            ) { body() }
            if (stickyBottom != null) {
                Box(modifier = Modifier.fillMaxWidth()) { stickyBottom() }
            }
            if (footer != null) {
                HorizontalDivider(color = TotemPalette.Hairline)
                val cancelLabel = stringResource(R.string.totem_cancel)
                val cancelSlot = remember(cancelAction, showCancel, cancelLabel) {
                    if (showCancel && cancelAction != null) FooterCancelSlot(cancelLabel, cancelAction) else null
                }
                Surface(color = TotemPalette.Paper) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = TotemTheme.dimens.stagePaddingH,
                                vertical = TotemTheme.dimens.space20,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
                    ) {
                        // Cancelar fica ao lado do Voltar (ver TotemSecondaryButton). Sem Voltar
                        // no rodapé, aparece sozinho à esquerda.
                        if (cancelSlot != null && !cancelSlot.claimed) {
                            TotemCancelButton(text = cancelSlot.label, onClick = cancelSlot.onCancel)
                        }
                        CompositionLocalProvider(LocalFooterCancelSlot provides cancelSlot) {
                            footer()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cabeçalho das telas de etapa: chip "Etapa x de y" + barra segmentada (azul = concluída,
 * laranja = atual, cinza = pendente),
 * e o ícone da etapa num quadrado ao lado do título/subtítulo. O quadrado é sempre azul claro com
 * o ícone azul, padronizado em todas as etapas.
 */
@Composable
private fun StepHeader(
    step: Int,
    totalSteps: Int,
    icon: ImageVector?,
    title: String,
    subtitle: String?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TotemTheme.dimens.stagePaddingH)
            .padding(top = TotemTheme.dimens.space24, bottom = TotemTheme.dimens.space24),
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
        ) {
            Surface(
                color = TotemPalette.HighlightTint,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.totem_step_label, step, totalSteps),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    // Laranja da marca não passa contraste como texto: usa o laranja escurecido.
                    color = TotemPalette.HighlightInk,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(totalSteps) { i ->
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(12.dp)
                            .background(
                                // Concluídas em azul, atual em laranja, pendentes em cinza visível.
                                color = when {
                                    i < step - 1 -> TotemPalette.Accent
                                    i == step - 1 -> TotemPalette.BrandOrange
                                    else -> TotemPalette.ProgressPending
                                },
                                shape = RoundedCornerShape(50),
                            ),
                    )
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(
                            color = TotemPalette.Accent,
                            shape = RoundedCornerShape(18.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = TotemPalette.Paper,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = TotemPalette.Ink,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TotemPalette.InkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ScaffoldHeader(eyebrow: String?, title: String?, subtitle: String?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = TotemTheme.dimens.stagePaddingH,
                vertical = TotemTheme.dimens.space24,
            ),
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (eyebrow != null) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TotemPalette.Accent,
                textAlign = TextAlign.Center,
            )
        }
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = TotemPalette.Ink,
                textAlign = TextAlign.Center,
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = TotemPalette.InkMuted,
                textAlign = TextAlign.Center,
            )
        }
        HorizontalDivider(color = TotemPalette.Hairline, modifier = Modifier.padding(vertical = TotemTheme.dimens.space20))
    }
}
