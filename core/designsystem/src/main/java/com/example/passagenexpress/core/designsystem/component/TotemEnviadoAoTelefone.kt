package com.example.passagenexpress.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.PrintDisabled
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

/**
 * Destaque "Bilhete enviado para o seu telefone" da etapa final (impressão). Usado quando não há
 * impressora (sucesso sem papel) e quando a impressão falha — o cliente sempre fica sabendo que o
 * bilhete chegou no telefone.
 *
 * @param titulo texto principal (ex.: "Bilhete enviado para o seu telefone").
 * @param destino telefone/e-mail mascarado; null = não exibe.
 * @param aviso aviso secundário sobre a impressão (ex.: "Impressão não realizada: …"); null = sem aviso.
 */
@Composable
fun TotemEnviadoAoTelefone(
    titulo: String,
    destino: String?,
    aviso: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(TotemPalette.SuccessLight, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.PhoneIphone, contentDescription = null, tint = TotemPalette.Success, modifier = Modifier.size(68.dp))
        }
        Text(
            text = titulo,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TotemPalette.Ink,
            textAlign = TextAlign.Center,
        )
        if (!destino.isNullOrBlank()) {
            Text(
                text = destino,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TotemPalette.Accent,
                textAlign = TextAlign.Center,
            )
        }
        if (!aviso.isNullOrBlank()) {
            Surface(
                color = TotemPalette.WarningLight,
                shape = RoundedCornerShape(TotemTheme.dimens.radiusSm),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = TotemTheme.dimens.space16, vertical = TotemTheme.dimens.space12),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
                ) {
                    Icon(Icons.Filled.PrintDisabled, contentDescription = null, tint = TotemPalette.WarningDark, modifier = Modifier.size(24.dp))
                    Text(
                        text = aviso,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TotemPalette.WarningDark,
                    )
                }
            }
        }
    }
}

/** Telefone só com dígitos → "(92) •••••-1234" (esconde o meio). Vazio/curto → null. */
fun mascararTelefone(digitos: String): String? {
    val d = digitos.filter(Char::isDigit)
    if (d.length < 10) return null
    val ddd = d.substring(0, 2)
    val fim = d.takeLast(4)
    val meio = "•".repeat(d.length - 6)
    return "($ddd) $meio-$fim"
}
