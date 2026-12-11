package com.example.passagenexpress.core.designsystem.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.passagenexpress.core.designsystem.R
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

/**
 * Tela cheia de pagamento aprovado, igual para barco e ônibus: fundo com wash verde, Lottie de
 * aprovado (toca uma vez), título em destaque e o aviso de aguardar o bilhete. Sem botão — quem
 * chama segue sozinho para a impressão depois de um instante.
 *
 * @param titulo ex.: "Compra aprovada!".
 * @param aviso ex.: "Aguarde a impressão do seu bilhete…".
 * @param animar false = mostra o check já pronto, sem tocar a animação de novo (quando a tela
 *   continua em outra rota, ex.: impressão do ônibus logo depois do pagamento).
 */
@Composable
fun TotemCompraAprovada(titulo: String, aviso: String, animar: Boolean = true) {
    Surface(modifier = Modifier.fillMaxSize(), color = TotemPalette.Paper) {
        Box(modifier = Modifier.fillMaxSize()) {
            FundoSucesso()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = TotemTheme.dimens.stagePaddingH, vertical = TotemTheme.dimens.space32),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Mesmo slot do timer da tela de espera: o conteúdo não pula ao aprovar.
                Spacer(Modifier.fillMaxWidth().height(64.dp))
                Spacer(Modifier.weight(1f))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
                ) {
                    LottieAprovado(animar)
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                        // Lottie de sucesso usa azul como cor principal — título acompanha.
                        color = TotemPalette.Accent,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(TotemTheme.dimens.space24))
                Text(
                    text = aviso,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = TotemPalette.InkMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Lottie de pagamento aprovado — toca uma vez (halo + circle + check + estrelas). */
@Composable
private fun LottieAprovado(animar: Boolean) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.payment_approved))
    val progress by animateLottieCompositionAsState(composition = composition, iterations = 1, isPlaying = animar)
    LottieAnimation(
        composition = composition,
        progress = { if (animar) progress else 1f },
        modifier = Modifier.size(440.dp),
    )
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.FundoSucesso() {
    val transition = rememberInfiniteTransition(label = "success-ambient")
    val s1 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "s1",
    )
    val brush = remember {
        Brush.radialGradient(colors = listOf(TotemPalette.SuccessLight, Color.Transparent), center = Offset.Unspecified)
    }
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .size(900.dp)
            .graphicsLayer { scaleX = s1; scaleY = s1; alpha = 0.7f }
            .background(brush = brush),
    )
}
