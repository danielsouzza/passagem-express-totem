package com.example.passagenexpress.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.passagenexpress.core.designsystem.R
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme

enum class TotemLanguageOption { Pt, En }

@Immutable
data class TotemStatusBarState(
    val brand: String,
    val portoNome: String,
    val time: String,
    val language: TotemLanguageOption,
    val onLanguageChange: (TotemLanguageOption) -> Unit,
    val currentStep: Int? = null,
    val totalSteps: Int = 6,
    val onHomeClick: (() -> Unit)? = null,
    val onFilterClick: (() -> Unit)? = null,
    /** Fluxo de ônibus: mostra "Passagem Express | Top Passagens" no lugar do logo sozinho. */
    val coBrand: Boolean = false,
)

val LocalTotemStatusBar = staticCompositionLocalOf<TotemStatusBarState?> { null }

@Composable
fun TotemStatusBar(state: TotemStatusBarState, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
    ) {
        // Logo pequeno à esquerda, ações à direita (a etapa fica no cabeçalho da tela, ver
        // TotemScreenScaffold). A pílula de local/hora saiu.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = TotemTheme.dimens.space24)
                .padding(horizontal = TotemTheme.dimens.stagePaddingH),
        ) {
            if (state.coBrand) {
                TotemCoBrandLogo(modifier = Modifier.align(Alignment.CenterStart))
            } else {
                TotemLogo(
                    width = 170.dp,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
            }
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
            ) {
                if (state.onHomeClick != null) {
                    CircleActionButton(
                        icon = Icons.Filled.Home,
                        description = stringResource(R.string.totem_home),
                        onClick = state.onHomeClick,
                    )
                }
                if (state.onFilterClick != null) {
                    CircleActionButton(
                        icon = Icons.Filled.FilterAlt,
                        description = stringResource(R.string.totem_filters),
                        onClick = state.onFilterClick,
                    )
                }
                LanguageToggle(
                    language = state.language,
                    onLanguageChange = state.onLanguageChange,
                )
            }
        }
    }
}

@Composable
private fun CircleActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Surface(
        color = TotemPalette.AccentTint,
        shape = CircleShape,
        modifier = Modifier
            .size(TotemTheme.dimens.touchTarget)
            .clip(CircleShape),
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = TotemPalette.Ink,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun LanguageToggle(
    language: TotemLanguageOption,
    onLanguageChange: (TotemLanguageOption) -> Unit,
) {
    // Fundo branco com contorno; idioma ativo em pílula azul com texto branco (nunca laranja com
    // texto branco: não passa contraste).
    val pt = language == TotemLanguageOption.Pt
    Surface(
        color = TotemPalette.Paper,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusPill),
        border = androidx.compose.foundation.BorderStroke(TotemTheme.dimens.borderWide, TotemPalette.Outline),
    ) {
        Row(
            modifier = Modifier
                .height(TotemTheme.dimens.touchTarget)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LanguagePill(
                label = "PT",
                active = pt,
                activeColor = TotemPalette.Accent,
                onClick = { onLanguageChange(TotemLanguageOption.Pt) },
            )
            Spacer(Modifier.width(2.dp))
            LanguagePill(
                label = "EN",
                active = !pt,
                activeColor = TotemPalette.Accent,
                onClick = { onLanguageChange(TotemLanguageOption.En) },
            )
        }
    }
}

@Composable
private fun LanguagePill(label: String, active: Boolean, activeColor: Color, onClick: () -> Unit) {
    val container = if (active) activeColor else Color.Transparent
    val content = if (active) TotemPalette.Paper else TotemPalette.Ink2
    Surface(
        color = container,
        contentColor = content,
        shape = CircleShape,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .height(54.dp)
                .padding(horizontal = TotemTheme.dimens.space20),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Preview(name = "Totem status bar", widthDp = 800, heightDp = 96)
@Composable
private fun TotemStatusBarPreview() {
    TotemTheme {
        TotemStatusBar(
            state = TotemStatusBarState(
                brand = "Passagens Express",
                portoNome = "Term. Marítimo",
                time = "18:10",
                language = TotemLanguageOption.Pt,
                onLanguageChange = {},
            ),
        )
    }
}
