package com.example.passagenexpress.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.passagenexpress.core.designsystem.R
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

@Preview(widthDp = 800, heightDp = 400)
@Composable
private fun TotemLogoPreview() {
    TotemTheme { TotemLogo() }
}
