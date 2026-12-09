package com.example.passagenexpress.feature.passenger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import java.text.NumberFormat
import java.util.Locale

/**
 * Card de seguro (modelo do site): título, pergunta com escudo, benefícios com "Mais detalhes" (abre a
 * descrição da apólice) e, embaixo, checkbox "Sim, adicionar seguro" com o valor à direita.
 */
@Composable
internal fun SeguroCard(
    valor: Double,
    descricaoApolice: String,
    selecionado: Boolean,
    respondido: Boolean,
    onSelecionar: (Boolean) -> Unit,
) {
    val descricao = rememberDescricaoApolice(descricaoApolice)
    var detalhesAbertos by remember { mutableStateOf(false) }
    val padH = TotemTheme.dimens.space24
    Surface(
        shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
        color = TotemPalette.Paper,
        border = BorderStroke(1.5.dp, if (selecionado) TotemPalette.Accent else TotemPalette.Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Text(
                text = stringResource(R.string.passenger_insurance_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TotemPalette.Ink,
                modifier = Modifier.padding(horizontal = padH, vertical = TotemTheme.dimens.space16),
            )
            HorizontalDivider(color = TotemPalette.Hairline)
            Column(
                modifier = Modifier.padding(horizontal = padH, vertical = TotemTheme.dimens.space20),
                verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = TotemPalette.Accent,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = stringResource(R.string.passenger_insurance_subtitle),
                        style = MaterialTheme.typography.titleMedium,
                        color = TotemPalette.Ink,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SeguroBeneficios(modifier = Modifier.weight(1f))
                    if (descricao.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.passenger_insurance_details),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TotemPalette.Accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(TotemTheme.dimens.radiusPill))
                                .clickable { detalhesAbertos = true }
                                .padding(horizontal = TotemTheme.dimens.space12, vertical = TotemTheme.dimens.space12),
                        )
                    }
                }
                HorizontalDivider(color = TotemPalette.Hairline)
                // P5: escolha única com dois botões iguais (sem checkbox, sem pré-seleção).
                val preco = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(valor)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
                ) {
                    SeguroOpcaoButton(
                        text = stringResource(R.string.passenger_insurance_yes_include, preco),
                        selected = selecionado,
                        onClick = { onSelecionar(true) },
                        modifier = Modifier.weight(1f),
                    )
                    SeguroOpcaoButton(
                        text = stringResource(R.string.passenger_insurance_no_thanks),
                        selected = respondido && !selecionado,
                        onClick = { onSelecionar(false) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
    if (detalhesAbertos) {
        SeguroDetalhesDialog(descricao = descricao, onDismiss = { detalhesAbertos = false })
    }
}

/** Opção do seguro: selecionada = fundo Accent + texto branco; senão contorno Accent. Mesmo tamanho. */
@Composable
private fun SeguroOpcaoButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(TotemTheme.dimens.radiusPill),
        color = if (selected) TotemPalette.Accent else TotemPalette.Paper,
        contentColor = if (selected) TotemPalette.Paper else TotemPalette.Accent,
        border = BorderStroke(2.dp, TotemPalette.Accent),
        modifier = modifier
            .heightIn(min = TotemTheme.dimens.ctaHeight)
            .clip(RoundedCornerShape(TotemTheme.dimens.radiusPill))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TotemTheme.dimens.space16, vertical = TotemTheme.dimens.space12),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(TotemTheme.dimens.space8))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Descrição da apólice (texto do backend, sem HTML), aberta pelo "Mais detalhes". */
@Composable
private fun SeguroDetalhesDialog(descricao: String, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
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
                        text = stringResource(R.string.passenger_insurance_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TotemPalette.Ink,
                    )
                    Text(
                        text = descricao,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TotemPalette.Ink2,
                        modifier = Modifier
                            .heightIn(max = 480.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                    TotemPrimaryButton(
                        text = stringResource(R.string.passenger_insurance_details_close),
                        onClick = onDismiss,
                        trailingArrow = false,
                        modifier = Modifier.align(Alignment.End),
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberDescricaoApolice(html: String): String = remember(html) {
    android.text.Html.fromHtml(html, android.text.Html.FROM_HTML_MODE_COMPACT).toString().trim()
}

@Composable
private fun precoSeguro(valor: Double): String =
    stringResource(
        R.string.passenger_insurance_fixed,
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(valor),
    )

@Composable
internal fun SeguroDialog(
    valor: Double,
    descricaoApolice: String,
    onIncluir: () -> Unit,
    onRecusar: () -> Unit,
    onDismiss: () -> Unit,
) {
    val descricao = rememberDescricaoApolice(descricaoApolice)
    Dialog(
        onDismissRequest = onDismiss,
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
                    SeguroIcon(size = 72.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8)) {
                        Text(
                            text = stringResource(R.string.passenger_insurance_question),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = TotemPalette.Ink,
                        )
                        if (descricao.isNotBlank()) {
                            Text(
                                text = descricao,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TotemPalette.InkMuted,
                                maxLines = 3,
                            )
                        }
                    }
                    SeguroBeneficios()
                    Surface(
                        shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
                        color = TotemPalette.AccentTint,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(TotemTheme.dimens.space16),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.passenger_insurance_all_passengers),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TotemPalette.Ink2,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = precoSeguro(valor),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = TotemPalette.Accent,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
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
                                text = stringResource(R.string.passenger_insurance_decline),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                        TotemPrimaryButton(
                            text = stringResource(R.string.passenger_insurance_add),
                            onClick = onIncluir,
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
private fun SeguroBeneficios(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8)) {
        listOf(
            R.string.passenger_insurance_benefit_1,
            R.string.passenger_insurance_benefit_2,
            R.string.passenger_insurance_benefit_3,
        ).forEach { res ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = TotemPalette.Accent,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(res),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TotemPalette.Ink2,
                )
            }
        }
    }
}

@Composable
private fun SeguroIcon(size: androidx.compose.ui.unit.Dp = 48.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .background(TotemPalette.Primary100, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = null,
            tint = TotemPalette.Accent,
            modifier = Modifier.size(size * 0.58f),
        )
    }
}
