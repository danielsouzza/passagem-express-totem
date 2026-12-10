package com.example.passagenexpress.core.designsystem.theme

import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Tokens de movimento do totem. Público: idosos e baixo letramento — o movimento existe para
 * mostrar de onde a tela veio e para onde foi, nunca para enfeitar. Regras:
 * - curto (180–280 ms), desacelerando no fim (easeOut); nada de quicar/girar;
 * - texto nunca se move sozinho em loop (ver docs/ux-analise-totem.md);
 * - animações em loop só em elementos pequenos e decorativos, lendo o valor na fase de desenho.
 *
 * Valores constantes (usáveis fora de @Composable, ex.: transições do NavHost). O Android já
 * zera a duração quando "Remover animações"/escala de animação 0 está ligado (Compose respeita
 * `ANIMATOR_DURATION_SCALE`); [rememberTotemReducedMotion] serve para pular efeitos que não são
 * tween (atrasos, deslocamentos iniciais).
 */
object TotemMotionTokens {
    /** Desaceleração forte: entra rápido e assenta suave. Padrão para elementos que chegam. */
    val EaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val EaseInOut = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
    /** Para elementos que saem (acelera no fim). */
    val EaseIn = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    /** Feedback de toque (pressionar/soltar). */
    const val DurationPress = 100
    /** Saídas, sumir de teclado, fades curtos. */
    const val DurationFast = 180
    /** Entradas de tela, diálogo, teclado. */
    const val DurationBase = 240
    /** Deslocamento do conteúdo ao trocar de tela. */
    const val DurationSlow = 280

    /** Escala ao pressionar botões. */
    const val PressedScale = 0.97f
    /** Escala ao pressionar cards grandes (largura total): mais sutil. */
    const val PressedScaleLarge = 0.985f

    /** Quanto o conteúdo da tela nova desliza ao entrar (direita = avançar, esquerda = voltar). */
    val ScreenShift: Dp = 48.dp
}

@Immutable
data class TotemMotion(
    val easeOut: CubicBezierEasing = TotemMotionTokens.EaseOut,
    val easeInOut: CubicBezierEasing = TotemMotionTokens.EaseInOut,
    val durationFast: Int = TotemMotionTokens.DurationFast,
    val durationBase: Int = TotemMotionTokens.DurationBase,
    val durationSlow: Int = TotemMotionTokens.DurationSlow,
    val easeIn: CubicBezierEasing = TotemMotionTokens.EaseIn,
    val durationPress: Int = TotemMotionTokens.DurationPress,
    val pressedScale: Float = TotemMotionTokens.PressedScale,
    val pressedScaleLarge: Float = TotemMotionTokens.PressedScaleLarge,
)

val LocalTotemMotion = staticCompositionLocalOf { TotemMotion() }

/**
 * true quando o sistema está com animações desligadas (escala de duração = 0, que é o que
 * "Remover animações" da acessibilidade faz). Lido uma vez por composição.
 */
@Composable
fun rememberTotemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** Sentido da última navegação: decide de que lado o conteúdo da tela nova entra. */
enum class TotemNavDirection { None, Forward, Back, Reset }

/**
 * Guarda o sentido da última navegação. O app atualiza no listener do NavController (antes da
 * tela nova compor); o [com.example.passagenexpress.core.designsystem.component.TotemScreenScaffold]
 * consome uma vez ao compor pela primeira vez e desliza o conteúdo (não o topo/rodapé, que ficam
 * parados — eles se repetem entre telas e deslizar junto parece "pular").
 * Não é estado observável de propósito: é lido uma única vez, sem recomposição.
 */
class TotemNavDirectionHolder {
    private var direction: TotemNavDirection = TotemNavDirection.None
    private var changedAt: Long = 0L

    fun update(value: TotemNavDirection) {
        direction = value
        changedAt = SystemClock.uptimeMillis()
    }

    /** Retorna o sentido se a navegação acabou de acontecer, e zera (só a 1ª tela nova usa). */
    fun consume(): TotemNavDirection {
        val fresh = SystemClock.uptimeMillis() - changedAt <= CONSUME_WINDOW_MS
        val result = if (fresh) direction else TotemNavDirection.None
        direction = TotemNavDirection.None
        return result
    }

    private companion object {
        const val CONSUME_WINDOW_MS = 500L
    }
}

val LocalTotemNavDirection = staticCompositionLocalOf { TotemNavDirectionHolder() }
