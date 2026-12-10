package com.example.passagenexpress.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.passagenexpress.core.designsystem.R
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme
import com.example.passagenexpress.core.designsystem.theme.rememberTotemReducedMotion

/** Cenário do card grande: rio/estrada ampliados de cima a baixo. */
private val ModalidadeCardStyle.cenarioAlto: Int
    @DrawableRes get() = when (this) {
        ModalidadeCardStyle.Barco -> R.drawable.ilustracao_rio_alto
        ModalidadeCardStyle.Onibus -> R.drawable.ilustracao_estrada_alta
    }

/** Veículo isolado das ilustrações originais (mesmos paths do rio/estrada, recortados). */
private val ModalidadeCardStyle.icone: Int
    @DrawableRes get() = when (this) {
        ModalidadeCardStyle.Barco -> R.drawable.ilustracao_barco_icone
        ModalidadeCardStyle.Onibus -> R.drawable.ilustracao_onibus_icone
    }

/**
 * Card grande da home quando o totem vende uma modalidade só: cenário de fundo de cima a baixo,
 * veículo num círculo no topo, título e descrição centralizados, botão branco largo "Comprar
 * passagem" e "Toque para começar" pulsando embaixo. Com [attract], respira, recebe a faixa de
 * brilho e a seta do botão dá o empurrão (mesmo chamariz do [ModalidadeCard]).
 */
@Composable
fun ModalidadeHeroCard(
    style: ModalidadeCardStyle,
    title: String,
    description: String,
    ctaLabel: String,
    tapHint: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 600.dp,
    attract: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val reduzido = rememberTotemReducedMotion()
    val chamariz = rememberChamariz(enabled = attract && !reduzido, maxScale = 1.015f)
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                scaleX = chamariz.scale
                scaleY = chamariz.scale
            }
            .totemPressScale(interactionSource, pressedScale = TotemTheme.motion.pressedScaleLarge),
        color = style.container,
        shape = RoundedCornerShape(40.dp),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .brilhoChamariz(chamariz),
        ) {
            Image(
                painter = painterResource(style.cenarioAlto),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 48.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .background(Color.White.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(style.icone),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.width(130.dp),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 64.sp,
                    lineHeight = 72.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = description,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(36.dp))
                HeroCta(label = ctaLabel, ink = style.ctaInk, onClick = onClick, arrowNudge = chamariz.seta)
                Spacer(Modifier.height(24.dp))
                TapHint(text = tapHint, animate = attract && !reduzido)
            }
        }
    }
}

@Composable
private fun HeroCta(label: String, ink: Color, onClick: () -> Unit, arrowNudge: Float) {
    Surface(
        onClick = onClick,
        color = Color.White,
        shape = RoundedCornerShape(100.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp),
    ) {
        Box(Modifier.fillMaxSize().padding(horizontal = 40.dp)) {
            Text(
                text = label,
                color = ink,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center),
            )
            Icon(
                painter = painterResource(R.drawable.ic_seta_direita),
                contentDescription = null,
                tint = ink,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = (arrowNudge * 10f).dp)
                    .size(30.dp),
            )
        }
    }
}

@Composable
private fun TapHint(text: String, animate: Boolean) {
    val alpha = if (animate) {
        val t = rememberInfiniteTransition(label = "heroTapHint")
        val a by t.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = TotemTheme.motion.easeInOut),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "heroTapHintAlpha",
        )
        a
    } else {
        0.85f
    }
    Text(
        text = text.uppercase(),
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 3.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.alpha(alpha),
    )
}

@Preview(widthDp = 800, heightDp = 700)
@Composable
private fun ModalidadeHeroCardPreview() {
    TotemTheme {
        Box(Modifier.background(TotemPalette.Paper).padding(48.dp)) {
            ModalidadeHeroCard(
                style = ModalidadeCardStyle.Barco,
                title = "Barco",
                description = "Viagens hidroviárias regionais",
                ctaLabel = "Comprar passagem",
                tapHint = "Toque para começar",
                onClick = {},
                attract = false,
            )
        }
    }
}
