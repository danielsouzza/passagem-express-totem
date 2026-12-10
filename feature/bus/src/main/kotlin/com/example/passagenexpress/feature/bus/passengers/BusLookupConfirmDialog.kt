package com.example.passagenexpress.feature.bus.passengers

import com.example.passagenexpress.feature.bus.R

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.passagenexpress.core.designsystem.component.ProvideDialogLocale
import com.example.passagenexpress.core.designsystem.component.TotemPrimaryButton
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

/**
 * "É você?" (LGPD): cadastro achado pelo documento mostra o nome e, embaixo, documento e telefone
 * mascarados. Nada é preenchido antes da confirmação.
 */
@Composable
internal fun BusLookupConfirmDialog(
    nome: String,
    documentoMascarado: String,
    telefoneMascarado: String,
    onConfirmar: () -> Unit,
    onRecusar: () -> Unit,
) {
    Dialog(
        onDismissRequest = onRecusar,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ProvideDialogLocale {
            Surface(
                shape = RoundedCornerShape(TotemTheme.dimens.radiusXl),
                color = TotemPalette.Paper,
                shadowElevation = 12.dp,
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(0.9f),
            ) {
                Column(
                    modifier = Modifier.padding(TotemTheme.dimens.space32),
                    verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
                ) {
                    Text(
                        text = stringResource(R.string.bus_lookup_confirm_title),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = TotemPalette.Ink,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8)) {
                        Text(
                            text = nome,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TotemPalette.Accent,
                        )
                        if (documentoMascarado.isNotEmpty()) {
                            DadoLinha(stringResource(R.string.bus_lookup_confirm_documento), documentoMascarado)
                        }
                        if (telefoneMascarado.isNotEmpty()) {
                            DadoLinha(stringResource(R.string.bus_lookup_confirm_telefone), telefoneMascarado)
                        }
                    }
                    Text(
                        text = stringResource(R.string.bus_lookup_confirm_message),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TotemPalette.Ink2,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
                    ) {
                        OutlinedButton(
                            onClick = onRecusar,
                            shape = RoundedCornerShape(percent = 50),
                            border = BorderStroke(1.5.dp, TotemPalette.Accent),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TotemPalette.Accent),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = TotemTheme.dimens.ctaHeight),
                        ) {
                            Text(
                                text = stringResource(R.string.bus_lookup_confirm_no),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                        TotemPrimaryButton(
                            text = stringResource(R.string.bus_lookup_confirm_yes),
                            onClick = onConfirmar,
                            trailingArrow = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DadoLinha(rotulo: String, valor: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8)) {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.titleMedium,
            color = TotemPalette.Ink2,
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TotemPalette.Ink,
        )
    }
}
