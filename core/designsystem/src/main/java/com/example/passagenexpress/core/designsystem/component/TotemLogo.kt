package com.example.passagenexpress.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.passagenexpress.core.designsystem.R
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

/**
 * Logo da Passagem Express (símbolo + "PASSAGEM EXPRESS") — ponto único da marca no app.
 *
 * @param width largura do logo; a altura segue a proporção do arquivo.
 */
@Composable
fun TotemLogo(
    modifier: Modifier = Modifier,
    width: Dp = 550.dp,
) {
    Image(
        painter = painterResource(R.drawable.logo_passagem_express),
        contentDescription = "Passagem Express",
        contentScale = ContentScale.Fit,
        modifier = modifier.width(width),
    )
}

/** Só o símbolo (balão + "E"), pra barras e espaços pequenos. */
@Composable
fun TotemLogoCompact(
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
) {
    Image(
        painter = painterResource(R.drawable.logo_simbolo),
        contentDescription = "Passagem Express",
        contentScale = ContentScale.Fit,
        modifier = modifier.height(height),
    )
}

/** Logo da Top Passagens, parceira na venda de ônibus. A altura segue a proporção do arquivo. */
@Composable
fun TopPassagensLogo(
    modifier: Modifier = Modifier,
    width: Dp = 160.dp,
) {
    Image(
        painter = painterResource(R.drawable.logo_top_passagens),
        contentDescription = "Top Passagens",
        contentScale = ContentScale.Fit,
        modifier = modifier.width(width),
    )
}

/**
 * Cabeçalho do fluxo de ônibus: "Passagem Express | Top Passagens". O traço vertical separa as
 * duas marcas sem dar peso a nenhuma.
 */
@Composable
fun TotemCoBrandLogo(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
    ) {
        TotemLogo(width = 170.dp)
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .width(TotemTheme.dimens.borderWide)
                .height(32.dp)
                .background(TotemPalette.Outline),
        )
        TopPassagensLogo(width = 150.dp)
    }
}

/** Rodapé da home quando o totem vende ônibus: "Techrios | Top Passagens". */
@Composable
fun TotemPartnersFooter(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
    ) {
        Image(
            painter = painterResource(R.drawable.logo_techrios),
            contentDescription = "Techrios",
            contentScale = ContentScale.Fit,
            modifier = Modifier.width(125.dp),
        )
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .width(TotemTheme.dimens.borderWide)
                .height(36.dp)
                .background(TotemPalette.Outline),
        )
        TopPassagensLogo(width = 190.dp)
    }
}

@Preview(widthDp = 800, heightDp = 400)
@Composable
private fun TotemLogoPreview() {
    TotemTheme { TotemLogo() }
}
