package com.example.passagenexpress.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.ContentTransform
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.example.passagenexpress.core.designsystem.theme.TotemMotionTokens
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

/**
 * Feedback de pressão: o elemento "afunda" levemente enquanto o dedo está nele (soma ao ripple).
 * Passe o MESMO [interactionSource] dado ao Button/Card/Surface. A escala é aplicada na fase de
 * desenho (graphicsLayer com lambda): não recompõe a cada quadro.
 */
@Composable
fun Modifier.totemPressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = TotemTheme.motion.pressedScale,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val motion = TotemTheme.motion
    val scale = animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = tween(motion.durationPress, easing = motion.easeOut),
        label = "totemPressScale",
    )
    return this.graphicsLayer {
        val s = scale.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Troca curta entre estados de uma tela (carregando → conteúdo → erro): fade cruzado, sem
 * deslocamento nem animação de tamanho. Por padrão só anima quando muda o TIPO do estado
 * (`Loading` → `Content`), não quando os dados de um mesmo estado atualizam.
 *
 * Ex.: `TotemStateCrossfade(state.viagens) { s -> when (s) { Loading -> ...; is Error -> ... } }`
 */
@Composable
fun <S> TotemStateCrossfade(
    targetState: S,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    contentKey: (S) -> Any? = { state -> state?.let { it::class } },
    label: String = "TotemStateCrossfade",
    content: @Composable (S) -> Unit,
) {
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        contentAlignment = contentAlignment,
        contentKey = contentKey,
        transitionSpec = {
            ContentTransform(
                targetContentEnter = fadeIn(tween(TotemMotionTokens.DurationBase, easing = TotemMotionTokens.EaseOut)),
                initialContentExit = fadeOut(tween(TotemMotionTokens.DurationFast, easing = TotemMotionTokens.EaseIn)),
                sizeTransform = null,
            )
        },
        label = label,
    ) { state -> content(state) }
}
