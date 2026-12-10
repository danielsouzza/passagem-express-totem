package com.example.passagenexpress.feature.idle

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.passagenexpress.core.designsystem.component.ModalidadeCard
import com.example.passagenexpress.core.designsystem.component.ModalidadeCardStyle
import com.example.passagenexpress.core.designsystem.component.ModalidadeHeroCard
import com.example.passagenexpress.core.designsystem.component.TotemLogo
import com.example.passagenexpress.core.designsystem.component.TotemPartnersFooter
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme
import com.example.passagenexpress.core.domain.model.AppLanguage
import com.example.passagenexpress.core.domain.model.Modalidade
import com.example.passagenexpress.feature.idle.R

private val SECRET_CORNER_SIZE = 120.dp

/**
 * Home do totem. Com uma modalidade só, "Toque para começar" em qualquer lugar leva direto ao fluxo
 * dela ([onStartModalidade] com a modalidade única). Com barco e ônibus, a própria home mostra os
 * dois cards e só o toque num card inicia a compra; o canto secreto e as configurações continuam.
 */
@Composable
fun IdleScreen(
    onStartModalidade: (Modalidade) -> Unit,
    onSecretLongPress: () -> Unit,
    onSettings: () -> Unit,
    viewModel: IdleViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    IdleContent(
        state = state,
        onStartModalidade = onStartModalidade,
        onSecretLongPress = onSecretLongPress,
        onSettings = onSettings,
    )
}

@Composable
private fun IdleContent(
    state: IdleUiState,
    onStartModalidade: (Modalidade) -> Unit,
    onSecretLongPress: () -> Unit,
    onSettings: () -> Unit,
) {
    // Modalidade única (vazio = legado, só barco).
    val unica = state.modalidades.singleOrNull() ?: Modalidade.Hidroviario
    val escolhe = state.escolheModalidade
    val cornerPx = with(LocalDensity.current) { SECRET_CORNER_SIZE.toPx() }
    Surface(modifier = Modifier.fillMaxSize(), color = TotemPalette.Paper) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TotemPalette.Paper)
                .pointerInput(escolhe, unica) {
                    detectTapGestures(
                        // Com os cards, o toque fora deles não faz nada (quem decide é o card).
                        onTap = { if (!escolhe) onStartModalidade(unica) },
                        // Acessos do operador, sem engrenagem pública: toque longo no canto superior
                        // esquerdo = setup; no canto superior direito = configurações (com PIN).
                        onLongPress = { offset: Offset ->
                            if (offset.y <= cornerPx) {
                                when {
                                    offset.x <= cornerPx -> onSecretLongPress()
                                    offset.x >= size.width - cornerPx -> onSettings()
                                }
                            }
                        },
                    )
                },
        ) {
            IdleTopBar(
                language = state.defaultLanguage,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = TotemTheme.dimens.space48),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (escolhe) {
                    Spacer(Modifier.weight(0.7f))
                    TotemLogo()
                    Spacer(Modifier.height(TotemTheme.dimens.space24))
                    Tagline()            
                    Spacer(Modifier.weight(0.5f))
                    ModalidadeChoice(onStartModalidade = onStartModalidade)
                    Spacer(Modifier.weight(0.9f))
                } else {
                    // Modalidade única: um card grande com animação de chamariz (respira, brilho,
                    // seta). Tocar em qualquer lugar da tela continua iniciando.
                    // Modalidade única: card grande (veículo, título, botão largo e "Toque para
                    // começar" dentro). Tocar em qualquer lugar da tela continua iniciando.
                    Spacer(Modifier.weight(0.5f))
                    TotemLogo(width = 560.dp)
                    Spacer(Modifier.height(TotemTheme.dimens.space16))
                    Tagline()
                    Spacer(Modifier.weight(0.5f))
                    HeroCard(modalidade = unica, onStart = { onStartModalidade(unica) })
                    Spacer(Modifier.weight(0.8f))
                }
            }

            // Rodapé com o terminal só quando o totem é só barco: com só ônibus não há porto, e com
            // as duas modalidades a home já mostra os cards (o nome do terminal sobra).
            if (!state.somenteRodoviario && !escolhe) {
                IdleFoot(
                    portoNome = state.portoNome,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
            // Vendendo ônibus, o rodapé mostra a parceria Techrios | Top Passagens.
            if (Modalidade.Rodoviario in state.modalidades) {
                TotemPartnersFooter(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(vertical = TotemTheme.dimens.space36),
                )
            }
        }
    }
}

@Composable
private fun IdleTopBar(
    language: AppLanguage,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = TotemTheme.dimens.space48,
                vertical = TotemTheme.dimens.space36,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
        ) {
            LanguagePill(language = language)
        }
    }
}

@Composable
private fun LanguagePill(language: AppLanguage) {
    // Azul nos dois idiomas (laranja não passa contraste como texto).
    val fg = TotemPalette.Accent
    Surface(
        color = TotemPalette.AccentTint,
        shape = RoundedCornerShape(TotemTheme.dimens.radiusPill),
    ) {
        Row(
            modifier = Modifier
                .height(TotemTheme.dimens.pillHeight)
                .padding(horizontal = TotemTheme.dimens.space16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
        ) {
            Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = if (language == AppLanguage.PtBr) "PT" else "EN",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
            )
        }
    }
}

/** Os dois cards (Barco / Ônibus), do mesmo tamanho, com pulso suave nos ícones. */
@Composable
private fun ModalidadeChoice(onStartModalidade: (Modalidade) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space24),
    ) {
        Text(
            text = stringResource(R.string.idle_choice_title),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 34.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = TotemPalette.Accent,
            textAlign = TextAlign.Center,
        )
        ModalidadeCard(
            style = ModalidadeCardStyle.Barco,
            title = stringResource(R.string.idle_choice_boat),
            description = stringResource(R.string.idle_choice_boat_desc),
            ctaLabel = stringResource(R.string.idle_choice_cta),
            onClick = { onStartModalidade(Modalidade.Hidroviario) },
        )
        ModalidadeCard(
            style = ModalidadeCardStyle.Onibus,
            title = stringResource(R.string.idle_choice_bus),
            description = stringResource(R.string.idle_choice_bus_desc),
            ctaLabel = stringResource(R.string.idle_choice_cta),
            onClick = { onStartModalidade(Modalidade.Rodoviario) },
        )
    }
}

@Composable
private fun Tagline() {
    Text(
        text = stringResource(R.string.idle_tagline),
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 24.sp, lineHeight = 32.sp),
        color = TotemPalette.Ink2,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(520.dp),
    )
}

/** Card único da home quando o totem vende uma modalidade só. */
@Composable
private fun HeroCard(modalidade: Modalidade, onStart: () -> Unit) {
    val barco = modalidade == Modalidade.Hidroviario
    ModalidadeHeroCard(
        style = if (barco) ModalidadeCardStyle.Barco else ModalidadeCardStyle.Onibus,
        title = stringResource(if (barco) R.string.idle_choice_boat else R.string.idle_choice_bus),
        description = stringResource(if (barco) R.string.idle_choice_boat_desc else R.string.idle_choice_bus_desc),
        ctaLabel = stringResource(R.string.idle_choice_cta),
        tapHint = stringResource(R.string.idle_tap_to_start),
        onClick = onStart,
    )
}

@Composable
private fun IdleFoot(portoNome: String, modifier: Modifier = Modifier) {
    val label = portoNome.ifEmpty { stringResource(R.string.idle_terminal_fallback) }
    Text(
        text = label,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
        color = TotemPalette.Ink2,
        modifier = modifier
            .padding(
                horizontal = TotemTheme.dimens.space48,
                vertical = TotemTheme.dimens.space36,
            ),
    )
}

@Preview(name = "Idle", widthDp = 800, heightDp = 1280)
@Composable
private fun IdleScreenPreview() {
    TotemTheme {
        IdleContent(
            state = IdleUiState(portoNome = "Porto de Salvador"),
            onStartModalidade = {},
            onSecretLongPress = {},
            onSettings = {},
        )
    }
}

@Preview(name = "Idle — barco e ônibus", widthDp = 800, heightDp = 1280)
@Composable
private fun IdleScreenChoicePreview() {
    TotemTheme {
        IdleContent(
            state = IdleUiState(modalidades = setOf(Modalidade.Hidroviario, Modalidade.Rodoviario)),
            onStartModalidade = {},
            onSecretLongPress = {},
            onSettings = {},
        )
    }
}
