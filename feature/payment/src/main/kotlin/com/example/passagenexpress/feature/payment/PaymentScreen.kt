package com.example.passagenexpress.feature.payment

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Payments
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.passagenexpress.core.designsystem.component.ProvideDialogLocale
import com.example.passagenexpress.core.designsystem.component.TotemCancelButton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.example.passagenexpress.core.domain.model.EmbarcacaoCategoria
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Pix
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.passagenexpress.core.designsystem.component.InactivityRule
import com.example.passagenexpress.core.designsystem.component.TotemAlphaKeypad
import com.example.passagenexpress.core.designsystem.component.TotemErrorState
import com.example.passagenexpress.core.designsystem.component.TotemInputField
import com.example.passagenexpress.core.designsystem.component.TotemNumericKeypad
import com.example.passagenexpress.core.designsystem.component.TotemInactivityRule
import com.example.passagenexpress.core.designsystem.component.TotemLoading
import com.example.passagenexpress.core.designsystem.component.TotemPrimaryButton
import com.example.passagenexpress.core.designsystem.component.TotemScreenScaffold
import com.example.passagenexpress.core.designsystem.component.TotemScrollFadeColumn
import com.example.passagenexpress.core.designsystem.component.TotemSecondaryButton
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PaymentScreen(
    onPaid: (PaymentApproved) -> Unit,
    onBack: () -> Unit,
    onPedidoCriado: (Long) -> Unit = {},
    onExpiredExit: () -> Unit = onBack,
    viewModel: PaymentViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pedidoId = state.pedido?.id
    LaunchedEffect(pedidoId) {
        pedidoId?.let(onPedidoCriado)
    }
    val approved = state.paymentApproved
    // Pagamento aprovado: mostra "Compra aprovada! Aguarde seu bilhete" por um instante e
    // segue automaticamente pra etapa de impressão (sem countdown e sem botão aqui — o
    // "Continuar comprando" só aparece depois que o bilhete é impresso).
    LaunchedEffect(approved?.pedidoId) {
        if (approved == null) return@LaunchedEffect
        kotlinx.coroutines.delay(SUCCESS_HOLD_MS)
        onPaid(approved)
    }
    TotemInactivityRule(inactivityRuleFor(state))
    // G2: Pix expirado mostra "Nenhum valor foi cobrado" e volta sozinho ao Idle em 15 s
    // (tocar em "Tentar novamente" troca o estágio e cancela a contagem).
    val pixExpirado = state.selectedMethod == PaymentMethod.Pix && state.pixStage is PixStage.Expired
    LaunchedEffect(pixExpirado) {
        if (!pixExpirado) return@LaunchedEffect
        kotlinx.coroutines.delay(PIX_EXPIRED_EXIT_MS)
        onExpiredExit()
    }
    // Atendimento pendente (maquininha falhou): o cliente vai à agência. Voltar (sistema) ou ficar
    // parado leva ao início — nunca de volta ao pagamento, para não pagar de novo.
    val atendimentoPendente = state.selectedMethod == PaymentMethod.Card &&
        state.card.stage is CardStage.AtendimentoPendente
    BackHandler(enabled = atendimentoPendente) { onExpiredExit() }
    LaunchedEffect(atendimentoPendente) {
        if (!atendimentoPendente) return@LaunchedEffect
        kotlinx.coroutines.delay(PENDING_EXIT_MS)
        onExpiredExit()
    }
    if (state.orderStage is OrderStage.Ready && isWaitingActive(state)) {
        PaymentWaitingScreen(
            state = state,
            onCancel = viewModel::onCancelarPagamento,
            onRetryPix = viewModel::onGerarPix,
            onRetryCard = viewModel::onRetryCard,
            onConcluir = onExpiredExit,
        )
        return
    }
    PaymentContent(
        state = state,
        onRetryCreateOrder = viewModel::onRetryCreateOrder,
        onSelectMethod = viewModel::onSelectMethod,
        onOpenNameKeypad = viewModel::onOpenContactNameKeypad,
        onCloseNameKeypad = viewModel::onCloseContactNameKeypad,
        onNameChar = viewModel::onContactNameChar,
        onNameBackspace = viewModel::onContactNameBackspace,
        onOpenKeypad = viewModel::onOpenContactKeypad,
        onCloseKeypad = viewModel::onCloseContactKeypad,
        onKeypadDigit = viewModel::onContactKeypadDigit,
        onKeypadBackspace = viewModel::onContactKeypadBackspace,
        onGerarPix = viewModel::onGerarPix,
        onPagarComCartao = viewModel::onPagarComCartao,
        onPagarAgora = viewModel::onPagarAgora,
        onSelectCardType = viewModel::onSelectCardType,
        onSelectInstallments = viewModel::onSelectInstallments,
        onBack = onBack,
    )
    if (state.selectedMethod == PaymentMethod.Card && state.card.confirmOpen) {
        CardConfirmDialog(
            total = state.total,
            options = state.card.options,
            onConfirm = viewModel::onConfirmarCartao,
            onDismiss = viewModel::onFecharConfirmacaoCartao,
        )
    }
}

/**
 * `true` quando o usuário já disparou um fluxo de pagamento (PIX ou cartão).
 * Nesse caso a tela cede o lugar pro `PaymentWaitingScreen`. Idle volta pro seletor.
 */
private fun isWaitingActive(state: PaymentUiState): Boolean = when (state.selectedMethod) {
    PaymentMethod.Pix -> state.pixStage !is PixStage.Idle
    PaymentMethod.Card -> state.card.stage !is CardStage.Idle
}

/**
 * Inatividade (C1): cobrança em andamento ou pagamento aprovado não disparam o "Ainda está aí?".
 * - Cartão: o cliente está na maquininha (o timer do cartão governa e cancela a cobrança).
 * - Pix com QR na tela: o cliente está no app do banco, sem tocar no totem. Antes eram 90 s, e a
 *   volta ao início no meio do pagamento matava o polling — o Pix caía e o bilhete não saía. O
 *   próprio QR expira em 10 min e a tela de expirado volta sozinha ao início.
 * Demais estados (inclui "cancele na maquininha"/"maquininha ocupada": a pendência fica guardada
 * e a próxima cobrança confere antes): padrão da rota.
 */
private fun inactivityRuleFor(state: PaymentUiState): InactivityRule? = when {
    state.paymentApproved != null -> InactivityRule.Disabled
    state.selectedMethod == PaymentMethod.Card && state.card.stage.let {
        it is CardStage.Checking || it is CardStage.Creating || it is CardStage.Waiting ||
            it is CardStage.Processing || it is CardStage.Success || it is CardStage.Canceling
    } -> InactivityRule.Disabled
    state.selectedMethod == PaymentMethod.Pix && (state.pixStage is PixStage.Active || state.pixStage is PixStage.Generating) ->
        InactivityRule.Disabled
    else -> null
}
private const val PIX_EXPIRED_EXIT_MS = 15_000L

/** Tela de atendimento pendente volta sozinha ao início depois deste tempo. */
private const val PENDING_EXIT_MS = 90_000L

/** Tempo que a tela de "Compra aprovada" fica visível antes de ir pra impressão. */
private const val SUCCESS_HOLD_MS = 3_000L

@Composable
private fun PaymentContent(
    state: PaymentUiState,
    onRetryCreateOrder: () -> Unit,
    onSelectMethod: (PaymentMethod) -> Unit,
    onOpenNameKeypad: () -> Unit,
    onCloseNameKeypad: () -> Unit,
    onNameChar: (Char) -> Unit,
    onNameBackspace: () -> Unit,
    onOpenKeypad: () -> Unit,
    onCloseKeypad: () -> Unit,
    onKeypadDigit: (Char) -> Unit,
    onKeypadBackspace: () -> Unit,
    onGerarPix: () -> Unit,
    onPagarComCartao: () -> Unit,
    onPagarAgora: () -> Unit = {},
    onSelectCardType: (CardType) -> Unit,
    onSelectInstallments: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val trecho = state.trecho
    TotemScreenScaffold(
        step = 4,
        icon = Icons.Filled.Payments,
        totalSteps = 4,
        title = stringRes(R.string.payment_title),
        // Sem subtítulo de rota: origem → destino já aparece no resumo.
        footer = {
            TotemSecondaryButton(text = stringRes(R.string.payment_back), onClick = onBack)
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                // "Pagar agora" no lugar do valor: dispara o método escolhido (Pix ou cartão).
                // O total continua visível no resumo. Só com o pedido criado no backend.
                if (trecho != null && state.orderStage is OrderStage.Ready) {
                    TotemPrimaryButton(
                        text = stringRes(R.string.payment_pay_now),
                        onClick = onPagarAgora,
                        accent = true,
                    )
                }
            }
        },
        // Teclados sobem por cima do rodapé, igual à tela de passageiros (não no meio do conteúdo).
        stickyBottom = if (
            state.selectedMethod == PaymentMethod.Pix &&
            (state.contactForm.nameKeypadOpen || state.contactForm.keypadOpen)
        ) ({
            if (state.contactForm.nameKeypadOpen) {
                TotemAlphaKeypad(
                    label = stringRes(R.string.payment_contact_name),
                    currentValue = state.contactForm.nome,
                    onChar = onNameChar,
                    onBackspace = onNameBackspace,
                    onClose = onCloseNameKeypad,
                    onDone = onCloseNameKeypad,
                    doneLabel = stringRes(R.string.payment_keypad_done),
                    closeContentDesc = stringRes(R.string.payment_keypad_close),
                    deleteContentDesc = stringRes(R.string.payment_keypad_delete),
                    spaceContentDesc = stringRes(R.string.payment_keypad_space),
                    shiftContentDesc = stringRes(R.string.payment_keypad_shift),
                )
            }
            if (state.contactForm.keypadOpen) {
                TotemNumericKeypad(
                    label = stringRes(R.string.payment_contact_cpf),
                    currentValue = state.contactForm.cpfDisplay,
                    onDigit = onKeypadDigit,
                    onBackspace = onKeypadBackspace,
                    onClose = onCloseKeypad,
                    onDone = onCloseKeypad,
                    doneLabel = stringRes(R.string.payment_keypad_done),
                    closeContentDesc = stringRes(R.string.payment_keypad_close),
                    deleteContentDesc = stringRes(R.string.payment_keypad_delete),
                )
            }
        }) else null,
    ) {
        when (val stage = state.orderStage) {
            is OrderStage.Creating -> TotemLoading(label = stringRes(R.string.payment_creating_order))
            is OrderStage.Failed -> TotemErrorState(
                title = stringRes(R.string.payment_error_create_order),
                message = stage.message,
                actionLabel = stringRes(R.string.payment_retry),
                onAction = onRetryCreateOrder,
            )
            is OrderStage.Ready -> TotemScrollFadeColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
            ) {
                ResumoCard(state = state)
                // Backend ajustou o valor de um ocupante do camarote: avisa antes de cobrar.
                state.pedido?.warning?.let { AvisoPedido(it) }
                // Um método só (Configurações): sem seletor, já entra nele.
                if (state.metodosDisponiveis.size > 1) {
                    MethodSelector(
                        selected = state.selectedMethod,
                        onSelect = onSelectMethod,
                    )
                }
                when (state.selectedMethod) {
                    PaymentMethod.Pix -> {
                        PixSection(
                            state = state,
                            onOpenNameKeypad = onOpenNameKeypad,
                            onOpenKeypad = onOpenKeypad,
                            onGerarPix = onGerarPix,
                        )
                    }
                    PaymentMethod.Card -> CardSection(
                        options = state.card.options,
                        total = state.total,
                        onSelectCardType = onSelectCardType,
                        onSelectInstallments = onSelectInstallments,
                        onPagarComCartao = onPagarComCartao,
                    )
                }
                Spacer(Modifier.height(TotemTheme.dimens.space24))
            }
        }
    }
}

@Composable
private fun MethodSelector(
    selected: PaymentMethod,
    onSelect: (PaymentMethod) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12)) {
        Text(
            text = stringRes(R.string.payment_method_section).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            ),
            color = TotemPalette.InkMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12)) {
            MethodChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Pix,
                title = stringRes(R.string.payment_method_pix),
                hint = stringRes(R.string.payment_method_pix_hint),
                selected = selected == PaymentMethod.Pix,
                onClick = { onSelect(PaymentMethod.Pix) },
            )
            MethodChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.CreditCard,
                title = stringRes(R.string.payment_method_card),
                hint = stringRes(R.string.payment_method_card_hint),
                selected = selected == PaymentMethod.Card,
                onClick = { onSelect(PaymentMethod.Card) },
            )
        }
    }
}

@Composable
private fun MethodChip(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    hint: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) TotemPalette.Accent else TotemPalette.Hairline
    val bgColor = if (selected) TotemPalette.AccentTint else TotemPalette.Paper
    Surface(
        modifier = modifier
            .heightIn(min = TotemTheme.dimens.touchTarget)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(TotemTheme.dimens.radiusXl),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 2.dp else 1.5.dp,
            borderColor,
        ),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = TotemTheme.dimens.space20,
                vertical = TotemTheme.dimens.space16,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) TotemPalette.Accent else TotemPalette.Ink,
                modifier = Modifier.size(28.dp),
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TotemPalette.Ink,
                )
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = TotemPalette.InkMuted,
                )
            }
        }
    }
}

/** Aviso do `POST /api/pedidos` (`data.warning`), ex.: valor de ocupante ajustado pelo servidor. */
@Composable
private fun AvisoPedido(mensagem: String) {
    Surface(
        shape = RoundedCornerShape(TotemTheme.dimens.radiusXl),
        color = TotemPalette.WarningLight,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = mensagem,
            style = MaterialTheme.typography.bodyLarge,
            color = TotemPalette.WarningDark,
            modifier = Modifier.padding(
                horizontal = TotemTheme.dimens.space24,
                vertical = TotemTheme.dimens.space16,
            ),
        )
    }
}

@Composable
private fun ResumoCard(state: PaymentUiState) {
    val trecho = state.trecho ?: return
    val locale = LocalConfiguration.current.locales[0]
    val partida = trecho.dataEmbarque.atTime(trecho.horario)
    val chegada = partida.plusMinutes(trecho.tempoViagemMinutos.toLong())
    val dataLonga = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", locale)
        .takeIf { locale.language == "pt" }
        ?: DateTimeFormatter.ofPattern("EEEE, MMMM d", locale)
    val hora = DateTimeFormatter.ofPattern("HH:mm")

    // Rótulo fora do box, no mesmo padrão de "Forma de pagamento".
    Column(verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12)) {
        Text(
            text = stringRes(R.string.payment_summary_title).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            ),
            color = TotemPalette.InkMuted,
        )
        Surface(
            shape = RoundedCornerShape(TotemTheme.dimens.radiusXl),
            color = TotemPalette.Paper,
            border = BorderStroke(1.5.dp, TotemPalette.Hairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = TotemTheme.dimens.space24,
                    vertical = TotemTheme.dimens.space20,
                ),
                verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
            ) {
                VesselBox(nome = trecho.embarcacao)
                SummaryDivider()
                RouteTimeline(
                    horaPartida = partida.format(hora),
                    origem = trecho.municipioOrigem.nome,
                    saidaLabel = stringResFmt(
                        R.string.payment_summary_departure,
                        partida.format(dataLonga).replaceFirstChar { it.lowercase() },
                    ),
                    horaChegada = chegada.format(hora),
                    destino = trecho.municipioDestino.nome,
                    chegadaLabel = if (chegada.toLocalDate() != partida.toLocalDate()) {
                        stringResFmt(
                            R.string.payment_summary_arrival,
                            chegada.format(dataLonga).replaceFirstChar { it.lowercase() },
                        )
                    } else {
                        null
                    },
                )
                SummaryDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ResumoRow(
                        label = pluralStringResource(
                            R.plurals.payment_summary_tickets,
                            state.totalPassageiros,
                            state.totalPassageiros,
                        ),
                        value = formatMoney(state.totalPassagens),
                    )
                    ResumoRow(
                        label = stringRes(R.string.payment_summary_total_fees),
                        value = formatMoney(state.totalTaxas),
                    )
                    if (state.valorSeguro > 0.0) {
                        ResumoRow(
                            label = stringRes(R.string.payment_summary_insurance),
                            value = formatMoney(state.valorSeguro),
                        )
                    }
                    if (state.valorTaxaServico > 0.0) {
                        ResumoRow(
                            label = stringRes(R.string.payment_summary_service_fee),
                            value = formatMoney(state.valorTaxaServico),
                        )
                    }
                }
                SummaryDivider()
                // Total vem do backend (o mesmo valor cobrado no Pix/cartão).
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = TotemPalette.Ink)) {
                                append(stringRes(R.string.payment_summary_total))
                            }
                            append(" ")
                            append(stringRes(R.string.payment_summary_total_hint))
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TotemPalette.InkMuted,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = formatMoney(state.total),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TotemPalette.Accent,
                    )
                }
            }
        }
    }
}

/** Linha da embarcação: ícone em azul claro + nome + categoria (Lancha, Ferry boat…). Sem caixa, pra economizar altura. */
@Composable
private fun VesselBox(nome: String) {
    val categoria = EmbarcacaoCategoria.deNome(nome).rotulo
        .lowercase().replaceFirstChar { it.uppercase() }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(TotemPalette.Primary100, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.DirectionsBoat,
                contentDescription = null,
                tint = TotemPalette.Accent,
                modifier = Modifier.size(28.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = nome,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TotemPalette.Ink,
            )
            Text(
                text = categoria,
                style = MaterialTheme.typography.bodySmall,
                color = TotemPalette.InkMuted,
            )
        }
    }
}

/** Linha do tempo partida → chegada: bolinha vazada na origem, cheia no destino, traço ligando. */
@Composable
private fun RouteTimeline(
    horaPartida: String,
    origem: String,
    saidaLabel: String,
    horaChegada: String,
    destino: String,
    chegadaLabel: String?,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        TimelineStop(hora = horaPartida, local = origem, filled = false, detalhe = saidaLabel, lineBelow = true)
        // Trecho do trilho entre as paradas; emenda com as pontas desenhadas em cada TimelineStop.
        Box(
            modifier = Modifier
                .padding(start = TIMELINE_TIME_WIDTH + 7.dp)
                .width(2.dp)
                .height(TotemTheme.dimens.space12)
                .background(TotemPalette.AccentSoft),
        )
        TimelineStop(hora = horaChegada, local = destino, filled = true, detalhe = chegadaLabel, lineAbove = true)
    }
}

private val TIMELINE_TIME_WIDTH = 72.dp

@Composable
private fun TimelineStop(
    hora: String,
    local: String,
    filled: Boolean,
    detalhe: String? = null,
    lineAbove: Boolean = false,
    lineBelow: Boolean = false,
) {
    // Altura intrínseca: o trilho (coluna da bolinha) estica até o fim do texto, sem buraco.
    Row(modifier = Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
        Text(
            text = hora,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TotemPalette.Ink,
            modifier = Modifier.width(TIMELINE_TIME_WIDTH),
        )
        Column(
            modifier = Modifier.width(16.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(4.dp)
                    .background(if (lineAbove) TotemPalette.AccentSoft else Color.Transparent),
            )
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .then(
                        if (filled) {
                            Modifier.background(TotemPalette.Accent, CircleShape)
                        } else {
                            Modifier.border(2.5.dp, TotemPalette.Accent, CircleShape)
                        },
                    ),
            )
            if (lineBelow) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(TotemPalette.AccentSoft),
                )
            }
        }
        Column(modifier = Modifier.padding(start = TotemTheme.dimens.space16)) {
            Text(
                text = local,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TotemPalette.Ink,
            )
            if (detalhe != null) {
                Text(
                    text = detalhe,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TotemPalette.InkMuted,
                )
            }
        }
    }
}

@Composable
private fun SummaryDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(TotemPalette.Hairline),
    )
}

@Composable
private fun ResumoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = TotemPalette.Ink2,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = TotemPalette.Ink,
        )
    }
}


@Composable
private fun PixSection(
    state: PaymentUiState,
    onOpenNameKeypad: () -> Unit,
    onOpenKeypad: () -> Unit,
    onGerarPix: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(TotemTheme.dimens.radiusXl),
        color = TotemPalette.Paper,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, TotemPalette.Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(TotemTheme.dimens.space28),
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
        ) {
            PixHeader()
            ContactFormBlock(
                form = state.contactForm,
                onOpenNameKeypad = onOpenNameKeypad,
                onOpenKeypad = onOpenKeypad,
            )
            // Sem "Gerar PIX": o pagamento sai pelo "Pagar agora" do rodapé.
        }
    }
}

@Composable
private fun CardSection(
    options: CardOptions,
    total: Double,
    onSelectCardType: (CardType) -> Unit,
    onSelectInstallments: (Int) -> Unit,
    onPagarComCartao: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(TotemTheme.dimens.radiusXl),
        color = TotemPalette.Paper,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, TotemPalette.Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(TotemTheme.dimens.space28),
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
        ) {
            CardHeader()
            TerminalChargeWarning()
            CardTypeSelector(selected = options.type, onSelect = onSelectCardType)
            if (options.type == CardType.Credit) {
                InstallmentsSelector(
                    selected = options.installments,
                    total = total,
                    onSelect = onSelectInstallments,
                )
            }
            // Sem botão próprio: a cobrança sai pelo "Pagar agora" do rodapé.
        }
    }
}

/**
 * Aviso pré-pagamento: a maquininha (terminal externo) pode ficar com uma cobrança pendurada
 * de uma tentativa anterior. Não é o ideal, mas pedimos pro operador/cliente conferir e cancelar
 * no próprio terminal antes de iniciar uma nova cobrança.
 */
/**
 * Aviso (não erro): cor de warning âmbar (`WarningLight`/`WarningDark`), não o vermelho de erro.
 * Título em destaque + corpo para o operador/cliente realmente ler antes de iniciar a cobrança.
 */
@Composable
private fun TerminalChargeWarning() {
    Surface(
        shape = RoundedCornerShape(TotemTheme.dimens.radiusSm),
        color = TotemPalette.WarningLight,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(TotemTheme.dimens.space16),
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = TotemPalette.Warning,
                modifier = Modifier.size(28.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space4),
            ) {
                Text(
                    text = stringRes(R.string.payment_card_terminal_warning_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TotemPalette.WarningDark,
                )
                Text(
                    text = stringRes(R.string.payment_card_terminal_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TotemPalette.WarningDark,
                )
            }
        }
    }
}

@Composable
private fun CardTypeSelector(selected: CardType, onSelect: (CardType) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12)) {
        Text(
            text = stringRes(R.string.payment_card_type_section).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            ),
            color = TotemPalette.InkMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12)) {
            OptionPill(
                modifier = Modifier.weight(1f),
                label = stringRes(R.string.payment_card_type_credit),
                selected = selected == CardType.Credit,
                onClick = { onSelect(CardType.Credit) },
            )
            OptionPill(
                modifier = Modifier.weight(1f),
                label = stringRes(R.string.payment_card_type_debit),
                selected = selected == CardType.Debit,
                onClick = { onSelect(CardType.Debit) },
            )
        }
    }
}

@Composable
private fun InstallmentsSelector(
    selected: Int,
    total: Double,
    onSelect: (Int) -> Unit,
) {
    val max = PaymentViewModel.MAX_INSTALLMENTS
    val canPrev = selected > 1
    val canNext = selected < max
    val perInstallment = total / selected

    Column(verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12)) {
        Text(
            text = stringRes(R.string.payment_card_installments_section).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            ),
            color = TotemPalette.InkMuted,
        )
        // Stepper: [←] valor central [→]. Decrementa/incrementa entre 1..MAX, sem ciclar
        // (não faz sentido ir de 1x pra 12x num toque acidental).
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
        ) {
            StepperArrow(
                direction = ArrowDirection.Left,
                enabled = canPrev,
                onClick = { if (canPrev) onSelect(selected - 1) },
            )
            InstallmentsValue(
                installments = selected,
                perInstallment = perInstallment,
                total = total,
                modifier = Modifier.weight(1f),
            )
            StepperArrow(
                direction = ArrowDirection.Right,
                enabled = canNext,
                onClick = { if (canNext) onSelect(selected + 1) },
            )
        }
    }
}

private enum class ArrowDirection { Left, Right }

@Composable
private fun StepperArrow(direction: ArrowDirection, enabled: Boolean, onClick: () -> Unit) {
    // Visual neutro: sem cor de "selecionado". Apenas borda fina e ícone em Ink quando
    // pode ser tocado, opacificado quando no limite (1× ou 12×).
    val tint = if (enabled) TotemPalette.Ink else TotemPalette.InkSoft
    Surface(
        modifier = Modifier
            .size(TotemTheme.dimens.touchTarget)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(TotemTheme.dimens.radius),
        color = TotemPalette.Paper,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, TotemPalette.Hairline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = when (direction) {
                    ArrowDirection.Left -> Icons.AutoMirrored.Filled.ArrowBack
                    ArrowDirection.Right -> Icons.AutoMirrored.Filled.ArrowForward
                },
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun InstallmentsValue(
    installments: Int,
    perInstallment: Double,
    total: Double,
    modifier: Modifier = Modifier,
) {
    // Valor central sem container — só texto centralizado. Quantidade de parcelas em
    // titleLarge (vs headlineMedium antes) e a moeda como sub-info; mais clean.
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space4),
    ) {
        Text(
            text = if (installments == 1) {
                stringRes(R.string.payment_card_installments_single)
            } else {
                stringResFmt(R.string.payment_card_installments_chip, installments)
            },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = TotemPalette.Ink,
        )
        Text(
            text = if (installments == 1) {
                formatMoney(total)
            } else {
                stringResFmt(
                    R.string.payment_card_installments_preview,
                    installments,
                    formatMoney(perInstallment),
                )
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TotemPalette.InkMuted,
        )
    }
}

@Composable
private fun OptionPill(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) TotemPalette.Accent else TotemPalette.Hairline
    val bgColor = if (selected) TotemPalette.AccentTint else TotemPalette.Paper
    val textColor = if (selected) TotemPalette.Accent else TotemPalette.Ink
    Surface(
        modifier = modifier
            .heightIn(min = TotemTheme.dimens.touchTarget)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(TotemTheme.dimens.radiusSm),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 2.dp else 1.5.dp,
            borderColor,
        ),
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = TotemTheme.dimens.space16,
                vertical = TotemTheme.dimens.space12,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = textColor,
            )
        }
    }
}

@Composable
private fun CardHeader() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        Surface(
            color = TotemPalette.AccentTint,
            shape = RoundedCornerShape(TotemTheme.dimens.radiusSm),
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.CreditCard,
                    contentDescription = null,
                    tint = TotemPalette.Accent,
                )
            }
        }
        Column {
            Text(
                text = stringRes(R.string.payment_method_card),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TotemPalette.Ink,
            )
            Text(
                text = stringRes(R.string.payment_method_card_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = TotemPalette.InkMuted,
            )
        }
    }
}

@Composable
private fun ContactFormBlock(
    form: ContactForm,
    onOpenNameKeypad: () -> Unit,
    onOpenKeypad: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12)) {
        Text(
            text = stringRes(R.string.payment_contact_section).uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            ),
            color = TotemPalette.InkMuted,
        )
        // Campos do totem (G1): sem teclado nativo; tocar abre o teclado na tela.
        TotemInputField(
            label = stringRes(R.string.payment_contact_name),
            value = form.nome,
            onClick = onOpenNameKeypad,
            error = nameErrorFor(form.nomeError),
            focused = form.nameKeypadOpen,
            modifier = Modifier.fillMaxWidth(),
        )
        TotemInputField(
            label = stringRes(R.string.payment_contact_cpf),
            value = form.cpfDisplay,
            onClick = onOpenKeypad,
            error = cpfErrorFor(form.cpfError),
            focused = form.keypadOpen,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun nameErrorFor(code: String?): String? = when (code) {
    PaymentViewModel.ERROR_NAME_REQUIRED -> stringRes(R.string.payment_contact_name_error)
    null -> null
    else -> null
}

@Composable
private fun cpfErrorFor(code: String?): String? = when (code) {
    PaymentViewModel.ERROR_CPF_INVALID -> stringRes(R.string.payment_contact_cpf_error)
    null -> null
    else -> null
}

@Composable
private fun PixHeader() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        Surface(
            color = TotemPalette.AccentTint,
            shape = RoundedCornerShape(TotemTheme.dimens.radiusSm),
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Pix,
                    contentDescription = null,
                    tint = TotemPalette.Accent,
                )
            }
        }
        Column {
            Text(
                text = stringRes(R.string.payment_method_pix),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TotemPalette.Ink,
            )
            Text(
                text = stringRes(R.string.payment_method_pix_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = TotemPalette.InkMuted,
            )
        }
    }
}

/**
 * Confirmação antes de acionar a maquininha: explica que a cobrança vai aparecer nela e mostra o
 * valor em destaque para o cliente conferir. Se a maquininha mostrar outro valor, é cobrança de
 * outra pessoa — não pagar.
 */
@Composable
private fun CardConfirmDialog(
    total: Double,
    options: CardOptions,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ProvideDialogLocale {
            Surface(
                shape = RoundedCornerShape(TotemTheme.dimens.radiusXl),
                color = TotemPalette.Paper,
                shadowElevation = 12.dp,
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(0.9f),
            ) {
                Column(
                    modifier = Modifier.padding(TotemTheme.dimens.space32),
                    verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space20),
                ) {
                    Text(
                        text = stringRes(R.string.payment_card_confirm_title),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = TotemPalette.Ink,
                    )
                    Text(
                        text = stringRes(R.string.payment_card_confirm_message),
                        style = MaterialTheme.typography.titleMedium,
                        color = TotemPalette.Ink2,
                    )
                    Surface(
                        shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
                        color = TotemPalette.AccentTint,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(TotemTheme.dimens.space20),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space4),
                        ) {
                            Text(
                                text = stringRes(R.string.payment_waiting_card_check_amount).uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp,
                                ),
                                color = TotemPalette.InkMuted,
                            )
                            Text(
                                text = formatMoney(total),
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = TotemPalette.Ink,
                            )
                            Text(
                                text = when {
                                    options.type == CardType.Debit -> stringRes(R.string.payment_card_type_debit)
                                    options.installments <= 1 -> stringRes(R.string.payment_card_type_credit) +
                                        " · " + stringRes(R.string.payment_card_installments_single)
                                    else -> stringRes(R.string.payment_card_type_credit) + " · " +
                                        stringResFmt(
                                            R.string.payment_card_installments_preview,
                                            options.installments,
                                            formatMoney(total / options.installments),
                                        )
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TotemPalette.Ink2,
                            )
                        }
                    }
                    Text(
                        text = stringRes(R.string.payment_card_confirm_warning),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TotemPalette.WarningDark,
                    )
                    TotemPrimaryButton(
                        text = stringRes(R.string.payment_card_confirm_send),
                        onClick = onConfirm,
                        trailingArrow = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TotemCancelButton(
                        text = stringRes(R.string.payment_card_confirm_back),
                        onClick = onDismiss,
                        danger = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun formatMoney(value: Double): String = "R$ ${formatMoneyValue(value)}"

private fun formatMoneyValue(value: Double): String =
    String.format(Locale.forLanguageTag("pt-BR"), "%,.2f", value)

@Composable
private fun stringRes(id: Int): String = androidx.compose.ui.res.stringResource(id)

@Composable
private fun stringResFmt(id: Int, vararg args: Any): String =
    androidx.compose.ui.res.stringResource(id, *args)
