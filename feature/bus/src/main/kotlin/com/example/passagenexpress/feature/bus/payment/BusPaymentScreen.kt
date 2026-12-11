package com.example.passagenexpress.feature.bus.payment

import kotlinx.coroutines.delay
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.material.icons.filled.Payments
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pix
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.passagenexpress.core.designsystem.component.TotemLoading
import com.example.passagenexpress.core.designsystem.component.TotemNumericKeypad
import com.example.passagenexpress.core.designsystem.component.TotemPrimaryButton
import com.example.passagenexpress.core.designsystem.component.TotemCompraAprovada
import com.example.passagenexpress.core.designsystem.component.TotemScreenScaffold
import com.example.passagenexpress.core.designsystem.component.TotemScrollFadeColumn
import com.example.passagenexpress.core.designsystem.component.TotemSecondaryButton
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.core.designsystem.theme.TotemTheme
import com.example.passagenexpress.core.domain.model.onibus.PrecoOnibus
import com.example.passagenexpress.core.domain.model.onibus.TipoDocOnibus
import com.example.passagenexpress.feature.bus.BusSaleState
import com.example.passagenexpress.feature.bus.SelecaoViagem
import com.example.passagenexpress.feature.bus.R
import com.example.passagenexpress.feature.bus.passengers.mascaraDocumento
import com.example.passagenexpress.feature.bus.search.TOTAL_STEPS
import com.example.passagenexpress.feature.bus.ui.BusSectionLabel
import com.example.passagenexpress.feature.bus.ui.BusVehicleBox
import com.example.passagenexpress.feature.bus.ui.ResumoRow
import com.example.passagenexpress.feature.bus.ui.RouteTimeline
import com.example.passagenexpress.feature.bus.ui.SummaryDivider
import com.example.passagenexpress.feature.bus.ui.TimelineParada
import com.example.passagenexpress.feature.bus.ui.formatMoney
import com.example.passagenexpress.feature.bus.ui.formatShortDate
import com.example.passagenexpress.feature.bus.ui.formatTime
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BusPaymentScreen(
    onPaid: (pedidoId: Long) -> Unit,
    /** Assento perdido na revalidação: volta pra escolher assentos de novo. */
    onSeatsLost: () -> Unit,
    onBack: () -> Unit,
    viewModel: BusPaymentViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Pago: mostra "Compra aprovada!" (mesma tela do barco) por um instante e segue pra impressão.
    val pago = state.stage is PagamentoStage.Pago
    LaunchedEffect(pago) {
        if (!pago) return@LaunchedEffect
        delay(SUCCESS_HOLD_MS)
        state.pedidoId?.let(onPaid)
    }
    if (pago) {
        TotemCompraAprovada(
            titulo = stringResource(R.string.bus_payment_approved),
            aviso = stringResource(R.string.bus_payment_await_ticket),
        )
        return
    }

    val aguardando = state.stage is PagamentoStage.Aguardando
    TotemScreenScaffold(
        step = 5,
        icon = Icons.Filled.Payments,
        totalSteps = TOTAL_STEPS,
        title = stringResource(R.string.bus_payment_title),
        // Sem subtítulo, como no barco: rota e valores já aparecem no resumo.
        footer = {
            // Durante a espera do Pix o Voltar fica escondido — evita abandonar um QR já pago.
            if (!aguardando) TotemSecondaryButton(text = stringResource(R.string.bus_back), onClick = onBack)
            // CPF do pagador pendente: o Pix sai pelo "Pagar agora" (sem "Gerar Pix" no teclado).
            if (state.stage is PagamentoStage.PrecisaCpf) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TotemPrimaryButton(
                        text = stringResource(R.string.bus_pay_now),
                        onClick = viewModel::onCpfConfirm,
                        accent = true,
                    )
                }
            }
        },
        stickyBottom = if (state.stage is PagamentoStage.PrecisaCpf) ({
            TotemNumericKeypad(
                label = stringResource(R.string.bus_payer_cpf),
                currentValue = mascaraDocumento(state.cpfPagador, TipoDocOnibus.Cpf),
                onDigit = viewModel::onCpfDigit,
                onBackspace = viewModel::onCpfBackspace,
                onClose = {},
                onDone = viewModel::onCpfValidar,
                doneLabel = stringResource(R.string.bus_keypad_done),
                closeContentDesc = stringResource(R.string.bus_keypad_close),
                deleteContentDesc = stringResource(R.string.bus_keypad_delete),
                // O teclado do CPF não fecha (é o único jeito de seguir): sem "X" que não faz nada.
                showClose = false,
            )
        }) else null,
    ) {
        // QR gerado: rola até o card do Pix (o resumo em cima empurra o QR pra fora da tela). Só na
        // transição pra Aguardando — o contador atualiza o estado a cada segundo e não pode re-rolar.
        val pixRequester = remember { BringIntoViewRequester() }
        val qrNaTela = state.stage is PagamentoStage.Aguardando
        LaunchedEffect(qrNaTela) {
            if (qrNaTela) {
                // Espera o card ser medido antes de pedir o scroll.
                delay(QR_SCROLL_DELAY_MS)
                pixRequester.bringIntoView()
            }
        }
        // Um embaixo do outro: resumo compacto em cima, pagamento embaixo.
        TotemScrollFadeColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space24),
        ) {
            // O total aparece uma vez só: com o QR gerado, é o valor efetivamente cobrado no Pix.
            val total = (state.stage as? PagamentoStage.Aguardando)?.pix?.amount ?: state.resumo.totalExibido
            Resumo(state.resumo, total = total, modifier = Modifier.fillMaxWidth())
            Box(
                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(pixRequester),
                contentAlignment = Alignment.Center,
            ) {
                when (val stage = state.stage) {
                    PagamentoStage.CriandoPedido -> TotemLoading(label = stringResource(R.string.bus_creating_order))
                    PagamentoStage.GerandoPix -> TotemLoading(label = stringResource(R.string.bus_generating_pix))
                    PagamentoStage.PrecisaCpf -> PixSection { PrecisaCpf(state.cpfErro) }
                    is PagamentoStage.Aguardando -> PixSection { PixPanel(stage) }
                    PagamentoStage.Expirado -> Aviso(
                        icon = { Icon(Icons.Filled.TimerOff, null, tint = TotemPalette.WarningDark, modifier = Modifier.size(56.dp)) },
                        titulo = stringResource(R.string.bus_pix_expired_title),
                        mensagem = stringResource(R.string.bus_pix_expired_message),
                        acao = stringResource(R.string.bus_pix_new_qr),
                        onAcao = viewModel::onRetry,
                    )
                    // Tratado acima (tela cheia de compra aprovada).
                    PagamentoStage.Pago -> Unit
                    is PagamentoStage.Erro -> when (stage.falha) {
                        FalhaPagamento.AssentoIndisponivel -> Aviso(
                            icon = { Icon(Icons.Filled.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(56.dp)) },
                            titulo = stringResource(R.string.bus_seat_lost_title),
                            mensagem = stringResource(R.string.bus_seat_lost_message),
                            acao = stringResource(R.string.bus_choose_seats_again),
                            onAcao = onSeatsLost,
                        )
                        FalhaPagamento.Recusado -> Aviso(
                            icon = { Icon(Icons.Filled.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(56.dp)) },
                            titulo = stringResource(R.string.bus_payment_refused_title),
                            mensagem = stringResource(R.string.bus_payment_refused_message),
                            acao = stringResource(R.string.bus_retry),
                            onAcao = viewModel::onRetry,
                        )
                        // Mensagem técnica do back não aparece pro cliente (vai pro logcat no VM).
                        else -> Aviso(
                            icon = { Icon(Icons.Filled.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(56.dp)) },
                            titulo = stringResource(R.string.bus_payment_error_title),
                            mensagem = stringResource(R.string.bus_payment_error_message),
                            acao = stringResource(R.string.bus_retry),
                            onAcao = viewModel::onRetry,
                        )
                    }
                }
            }
            // Respiro no fim: o card do Pix não cola na linha do rodapé (spacedBy já soma 24dp).
            Spacer(Modifier.height(0.dp))
        }
    }
}

/**
 * Resumo da compra no mesmo padrão do barco (PaymentScreen.ResumoCard): rótulo fora do box; dentro,
 * veículo / linha do tempo da rota / valores / total. Ida e volta = um bloco veículo + rota por
 * sentido. Ônibus não tem seguro nem taxa de embarque — só a taxa de conveniência.
 */
@Composable
private fun Resumo(resumo: BusSaleState, total: Double, modifier: Modifier = Modifier) {
    val selecoes = listOfNotNull(
        resumo.ida?.let { stringResource(R.string.bus_outbound) to it },
        resumo.volta?.let { stringResource(R.string.bus_return) to it },
    )
    val idaEVolta = selecoes.size > 1
    val assentos = resumo.todasPernas.flatMap { it.assentos }
    val base = PrecoOnibus.arredondar(assentos.sumOf { it.valor })
    // Conveniência = total cobrado − passagens (bate com o total, mesmo quando vem do Pix).
    val conveniencia = PrecoOnibus.arredondar((total - base).coerceAtLeast(0.0))

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12)) {
        BusSectionLabel(stringResource(R.string.bus_summary_title))
        Surface(
            shape = RoundedCornerShape(TotemTheme.dimens.radiusXl),
            color = TotemPalette.Paper,
            border = BorderStroke(1.5.dp, TotemPalette.Outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = TotemTheme.dimens.space24, vertical = TotemTheme.dimens.space20),
                verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
            ) {
                selecoes.forEachIndexed { i, (rotulo, selecao) ->
                    if (i > 0) SummaryDivider()
                    BusVehicleBox(
                        empresa = selecao.viagem.empresaNome,
                        classe = selecao.viagem.classe,
                        tag = if (idaEVolta) rotulo else null,
                    )
                    SummaryDivider()
                    RouteTimeline(paradas = paradasDe(selecao))
                }
                SummaryDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ResumoRow(
                        label = pluralStringResource(R.plurals.bus_summary_tickets, assentos.size, assentos.size),
                        value = formatMoney(base),
                    )
                    ResumoRow(label = stringResource(R.string.bus_summary_fee), value = formatMoney(conveniencia))
                }
                SummaryDivider()
                val rotuloTotal = stringResource(R.string.bus_total)
                val dicaTotal = stringResource(R.string.bus_total_hint)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = TotemPalette.Ink)) {
                                append(rotuloTotal)
                            }
                            append(" ")
                            append(dicaTotal)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TotemPalette.InkMuted,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = formatMoney(total),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TotemPalette.Accent,
                    )
                }
            }
        }
    }
}

/**
 * Paradas da linha do tempo de um sentido: a saída de cada perna (com data e poltronas) e, por
 * fim, o destino com a chegada prevista (data só quando cai em outro dia, como no barco).
 */
@Composable
private fun paradasDe(selecao: SelecaoViagem): List<TimelineParada> {
    val pernas = selecao.pernas
    if (pernas.isEmpty()) return emptyList()
    val saidas = pernas.map { p ->
        val data = stringResource(R.string.bus_summary_departure, formatShortDate(p.saida.toLocalDate()))
        val poltronas = stringResource(R.string.bus_seats_list, p.assentos.joinToString { it.label })
        TimelineParada(hora = formatTime(p.saida), local = p.origemNome, detalhe = "$data · $poltronas")
    }
    val ultima = pernas.last()
    val chegada = selecao.viagem.chegada
    val detalheChegada = chegada
        ?.takeIf { it.toLocalDate() != pernas.first().saida.toLocalDate() }
        ?.let { stringResource(R.string.bus_summary_arrival, formatShortDate(it.toLocalDate())) }
    return saidas + TimelineParada(
        hora = chegada?.let { formatTime(it) }.orEmpty(),
        local = ultima.destinoNome,
        detalhe = detalheChegada,
    )
}

/** Card do Pix — mesmo box do `PixSection` do barco, com o cabeçalho do método no topo. */
@Composable
private fun PixSection(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(TotemTheme.dimens.radiusXl),
        color = TotemPalette.Paper,
        border = BorderStroke(1.5.dp, TotemPalette.Outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(TotemTheme.dimens.space28),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
        ) {
            PixHeader()
            content()
        }
    }
}

@Composable
private fun PixHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        Surface(
            color = TotemPalette.AccentTint,
            shape = RoundedCornerShape(TotemTheme.dimens.radiusSm),
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Pix, contentDescription = null, tint = TotemPalette.Accent)
            }
        }
        Column {
            Text(
                text = stringResource(R.string.bus_method_pix),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TotemPalette.Ink,
            )
            Text(
                text = stringResource(R.string.bus_method_pix_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = TotemPalette.InkMuted,
            )
        }
    }
}

@Composable
private fun PixPanel(stage: PagamentoStage.Aguardando) {
    val qr: ImageBitmap? = remember(stage.pix.copiaECola, stage.pix.qrCodeDataUri) {
        gerarQr(stage.pix.copiaECola) ?: decodeDataUri(stage.pix.qrCodeDataUri)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        Text(
            text = stringResource(R.string.bus_pix_scan),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TotemPalette.Ink,
            textAlign = TextAlign.Center,
        )
        Surface(
            color = TotemPalette.Paper,
            shape = RoundedCornerShape(TotemTheme.dimens.radiusLg),
            border = BorderStroke(2.dp, TotemPalette.Hairline),
        ) {
            Box(modifier = Modifier.padding(TotemTheme.dimens.space16).size(320.dp), contentAlignment = Alignment.Center) {
                if (qr != null) {
                    Image(bitmap = qr, contentDescription = stringResource(R.string.bus_pix_qr_desc), modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Filled.QrCode2, null, tint = TotemPalette.InkSoft, modifier = Modifier.size(120.dp))
                }
            }
        }
        val min = stage.segundosRestantes / 60
        val seg = stage.segundosRestantes % 60
        Text(
            text = stringResource(R.string.bus_pix_expires_in, "%02d:%02d".format(min, seg)),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (stage.segundosRestantes < 120) TotemPalette.WarningDark else TotemPalette.Ink2,
        )
        // G8: passo a passo numerado pra quem nunca pagou Pix por QR.
        Column(
            verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space8),
            modifier = Modifier.widthIn(max = 520.dp),
        ) {
            listOf(R.string.bus_pix_step_1, R.string.bus_pix_step_2, R.string.bus_pix_step_3).forEachIndexed { i, res ->
                PixStep(numero = i + 1, texto = stringResource(res))
            }
        }
        // G6: dica em 18 sp Ink2 (não InkMuted miúdo).
        Text(
            text = stringResource(R.string.bus_pix_waiting),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
            color = TotemPalette.Ink2,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 520.dp),
        )
    }
}

@Composable
private fun PixStep(numero: Int, texto: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        Box(
            modifier = Modifier.size(36.dp).background(TotemPalette.Accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = numero.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TotemPalette.Paper,
            )
        }
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
            color = TotemPalette.Ink,
        )
    }
}

@Composable
private fun PrecisaCpf(erro: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space12),
    ) {
        Text(
            text = stringResource(R.string.bus_payer_cpf_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TotemPalette.Ink,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.bus_payer_cpf_message),
            style = MaterialTheme.typography.bodyLarge,
            color = TotemPalette.InkMuted,
            textAlign = TextAlign.Center,
        )
        if (erro) {
            Text(
                text = stringResource(R.string.bus_error_cpf),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun Aviso(
    icon: @Composable () -> Unit,
    titulo: String,
    mensagem: String,
    acao: String,
    onAcao: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TotemTheme.dimens.space16),
        modifier = Modifier.widthIn(max = 520.dp),
    ) {
        Box(
            modifier = Modifier.size(110.dp).background(TotemPalette.PaperDim, CircleShape),
            contentAlignment = Alignment.Center,
        ) { icon() }
        Text(
            text = titulo,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TotemPalette.Ink,
            textAlign = TextAlign.Center,
        )
        Text(
            text = mensagem,
            style = MaterialTheme.typography.bodyLarge,
            color = TotemPalette.InkMuted,
            textAlign = TextAlign.Center,
        )
        TotemPrimaryButton(text = acao, onClick = onAcao, trailingArrow = false)
    }
}

/** QR a partir do "copia e cola" (mesma técnica do pagamento de barco). */
private fun gerarQr(content: String, sizePx: Int = 640): ImageBitmap? {
    if (content.isBlank()) return null
    return runCatching {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
        )
        val m = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(m.width * m.height) { i ->
            if (m.get(i % m.width, i / m.width)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
        android.graphics.Bitmap.createBitmap(pixels, m.width, m.height, android.graphics.Bitmap.Config.ARGB_8888)
            .asImageBitmap()
    }.getOrNull()
}

/** Fallback: o PNG que o back manda em `qr_code` (data URI). */
private fun decodeDataUri(dataUri: String?): ImageBitmap? {
    if (dataUri.isNullOrBlank()) return null
    return runCatching {
        val raw = Base64.decode(dataUri.substringAfter(",").filterNot { it.isWhitespace() }, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(raw, 0, raw.size)?.asImageBitmap()
    }.getOrNull()
}

private const val QR_SCROLL_DELAY_MS = 150L

/** Tempo da tela de compra aprovada antes da impressão (igual ao barco). */
private const val SUCCESS_HOLD_MS = 3_000L
