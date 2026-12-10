package com.example.passagenexpress.core.designsystem.component

import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme
import kotlinx.coroutines.launch

/** Fração da área visível rolada a cada toque na seta (deixa um pedaço do conteúdo anterior). */
private const val PAGE_FRACTION = 0.8f

/**
 * Indica que a área rolável tem mais conteúdo abaixo: um gradiente `Paper → transparente` no rodapé
 * e, opcionalmente, uma seta ↓ animada que rola uma página ao ser tocada. Os dois só aparecem
 * enquanto dá pra rolar mais ([LazyListState.canScrollForward]); no fim da lista somem.
 *
 * Use em volta do `LazyColumn` (passe o mesmo [state]).
 */
@Composable
fun TotemScrollFade(
    state: LazyListState,
    modifier: Modifier = Modifier,
    showArrow: Boolean = true,
    fadeColor: Color = TotemPalette.Paper,
    content: @Composable BoxScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    TotemScrollFadeBox(
        canScrollForward = state.canScrollForward,
        onArrowClick = if (showArrow) {
            {
                scope.launch {
                    state.animateScrollBy(state.layoutInfo.viewportSize.height * PAGE_FRACTION)
                }
            }
        } else {
            null
        },
        modifier = modifier,
        fadeColor = fadeColor,
        content = content,
    )
}

/** Variante para `Column.verticalScroll(state)` — mesmo comportamento da versão de lista. */
@Composable
fun TotemScrollFade(
    state: ScrollState,
    modifier: Modifier = Modifier,
    showArrow: Boolean = true,
    fadeColor: Color = TotemPalette.Paper,
    content: @Composable BoxScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    TotemScrollFadeBox(
        canScrollForward = state.canScrollForward,
        onArrowClick = if (showArrow) {
            { scope.launch { state.animateScrollBy(state.viewportSize * PAGE_FRACTION) } }
        } else {
            null
        },
        modifier = modifier,
        fadeColor = fadeColor,
        content = content,
    )
}

/**
 * Atalho para a tela rolável mais comum: `Column` com `verticalScroll` já envolvida no scrollfade
 * (fade + seta ↓ enquanto houver conteúdo abaixo). Substitui
 * `Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()))`.
 */
@Composable
fun TotemScrollFadeColumn(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    showArrow: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    TotemScrollFade(state = scroll, modifier = modifier, showArrow = showArrow) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}

/**
 * Base do scrollfade: desenha [content] e, por cima, o gradiente do rodapé + a seta quando
 * [canScrollForward]. [onArrowClick] null = só o fade (sem seta).
 */
@Composable
fun TotemScrollFadeBox(
    canScrollForward: Boolean,
    onArrowClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    fadeColor: Color = TotemPalette.Paper,
    fadeHeight: Dp = 96.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier) {
        content()
        AnimatedVisibility(
            visible = canScrollForward,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(fadeHeight)
                    .background(
                        Brush.verticalGradient(
                            0f to fadeColor.copy(alpha = 0f),
                            1f to fadeColor,
                        ),
                    ),
                contentAlignment = Alignment.BottomCenter,
            ) {
                if (onArrowClick != null) {
                    ScrollMoreArrow(
                        onClick = onArrowClick,
                        modifier = Modifier.padding(bottom = TotemTheme.dimens.space8),
                    )
                }
            }
        }
    }
}

/** Seta ↓ que "cutuca" pra baixo, chamando atenção pra rolagem. */
@Composable
private fun ScrollMoreArrow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val nudge = rememberInfiniteTransition(label = "scrollFadeArrow").animateFloat(
        initialValue = 0f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = TotemTheme.motion.easeInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scrollFadeArrowNudge",
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            // Lido na fase de layout (offset com lambda): não recompõe a cada quadro.
            .offset { IntOffset(0, nudge.value.dp.roundToPx()) }
            .size(44.dp),
        shape = CircleShape,
        color = TotemPalette.Primary100,
        contentColor = TotemPalette.Accent,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
