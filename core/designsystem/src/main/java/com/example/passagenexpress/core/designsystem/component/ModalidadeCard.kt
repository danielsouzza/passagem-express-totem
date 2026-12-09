package com.example.passagenexpress.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.passagenexpress.core.designsystem.R
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

/** Altura fixa dos cards de modalidade (layout do Figma: 702×244) — todos do mesmo tamanho. */
val ModalidadeCardHeight: Dp = 244.dp

/** Visual de cada modalidade: cor do card, ilustração à direita e cor do texto do botão. */
enum class ModalidadeCardStyle(
    val container: Color,
    val ctaInk: Color,
    @DrawableRes val illustration: Int,
) {
    Barco(TotemPalette.BoatCard, TotemPalette.BoatCardInk, R.drawable.ilustracao_rio),
    Onibus(TotemPalette.BusCard, TotemPalette.BusCardInk, R.drawable.ilustracao_estrada),
}

/**
 * Card de escolha de modalidade (Barco / Ônibus) da home: card colorido de largura total com a
 * ilustração ocupando o fundo (rio/estrada à direita), título, descrição e o botão branco
 * "Comprar passagem". O card inteiro é tocável. Altura fixa ([height]) — descrições de tamanhos
 * diferentes não deformam um card em relação ao outro (2 linhas reservadas).
 */
@Composable
fun ModalidadeCard(
    style: ModalidadeCardStyle,
    title: String,
    description: String,
    ctaLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = ModalidadeCardHeight,
    titleFontSize: TextUnit = 51.sp,
    titleMaxLines: Int = 1,
    descriptionLines: Int = 2,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        color = style.container,
        shape = RoundedCornerShape(31.dp),
    ) {
        Box(Modifier.fillMaxSize()) {
            // A ilustração foi desenhada no tamanho do card (702×244): estica junto com ele.
            Image(
                painter = painterResource(style.illustration),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                modifier = Modifier.padding(start = 40.dp, top = 18.dp, end = 40.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Texto limitado à metade esquerda, pra não cobrir a ilustração.
                Column(Modifier.widthIn(max = 320.dp)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = titleFontSize,
                        lineHeight = titleFontSize * 1.2f,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.02).sp,
                        maxLines = titleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = description,
                        color = Color.White,
                        fontSize = 21.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        minLines = descriptionLines,
                        maxLines = descriptionLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ComprarButton(label = ctaLabel, ink = style.ctaInk, onClick = onClick)
            }
        }
    }
}

@Composable
private fun ComprarButton(label: String, ink: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.White,
        shape = RoundedCornerShape(100.dp),
    ) {
        Row(
            // ≥ 56 dp de altura: é um botão de verdade (toque confiável).
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = label,
                color = ink,
                fontSize = 19.5.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
            )
            Icon(
                painter = painterResource(R.drawable.ic_seta_direita),
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Preview(widthDp = 800, heightDp = 560)
@Composable
private fun ModalidadeCardPreview() {
    TotemTheme {
        Column(
            modifier = Modifier.padding(horizontal = 48.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            ModalidadeCard(
                style = ModalidadeCardStyle.Barco,
                title = "Barco",
                description = "Lanchas, ferry boat e barcos regionais",
                ctaLabel = "Comprar passagem",
                onClick = {},
            )
            ModalidadeCard(
                style = ModalidadeCardStyle.Onibus,
                title = "Ônibus",
                description = "Viagens rodoviárias para todo o Brasil",
                ctaLabel = "Comprar passagem",
                onClick = {},
            )
        }
    }
}
