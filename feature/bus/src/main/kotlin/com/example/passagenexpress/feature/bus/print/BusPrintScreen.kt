package com.example.passagenexpress.feature.bus.print

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.passagenexpress.core.designsystem.component.TotemCompraAprovada
import com.example.passagenexpress.core.designsystem.component.TotemEnviadoAoTelefone
import com.example.passagenexpress.core.designsystem.component.TotemPrimaryButton
import com.example.passagenexpress.core.designsystem.component.TotemScreenScaffold
import com.example.passagenexpress.core.designsystem.component.TotemSecondaryButton
import com.example.passagenexpress.core.designsystem.theme.TotemPalette
import com.example.passagenexpress.feature.bus.R
import kotlinx.coroutines.delay

@Composable
fun BusPrintScreen(
    onFinished: () -> Unit,
    viewModel: BusPrintViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Contagem automática + toque no botão podem disparar juntos: sai do fluxo uma vez só.
    var saiu by remember { mutableStateOf(false) }
    val finalizar: () -> Unit = {
        if (!saiu) {
            saiu = true
            onFinished()
        }
    }
    // Compra paga: o Voltar do sistema não leva de volta às telas de compra.
    BackHandler(enabled = true) {}
    // Emitindo/imprimindo: continua a tela cheia de "Compra aprovada!" do pagamento (sem
    // cabeçalho), como no barco — a emissão do BP-e do ônibus pode levar um tempo.
    if (state == BusPrintState.Emitindo || state == BusPrintState.Imprimindo) {
        TotemCompraAprovada(
            titulo = stringResource(R.string.bus_payment_approved),
            aviso = stringResource(R.string.bus_payment_await_ticket),
            animar = false,
        )
        return
    }
    TotemScreenScaffold(title = stringResource(R.string.bus_print_title), showCancel = false) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (state) {
                BusPrintState.Emitindo, BusPrintState.Imprimindo -> Unit
                BusPrintState.Concluido -> Concluido(finalizar)
                BusPrintState.Falhou -> Falhou(onRetry = viewModel::onRetry, onFinish = finalizar, destino = viewModel.destinoEnvio)
                BusPrintState.SemImpressora -> SemImpressora(finalizar, destino = viewModel.destinoEnvio)
            }
        }
    }
}

// Mesmo layout da tela final do barco (feature/print/PrintScreen): título, mensagem,
// "Voltando em Xs…" e "Continuar comprando".
@Composable
private fun Concluido(onFinished: () -> Unit) {
    val restante = contagemRegressiva(AUTO_FINISH_SECONDS, onFinished)
    CenteredColumn {
        Text(
            text = stringResource(R.string.bus_print_done_title),
            style = MaterialTheme.typography.headlineMedium,
            color = TotemPalette.Ink,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.bus_print_done_message),
            style = MaterialTheme.typography.bodyLarge,
            color = TotemPalette.InkMuted,
            textAlign = TextAlign.Center,
        )
        AutoReturn(restante)
        TotemPrimaryButton(
            text = stringResource(R.string.bus_print_continue),
            onClick = onFinished,
            trailingArrow = false,
        )
    }
}

/** Sem impressora: sucesso com destaque pro envio ao telefone/e-mail + aviso de impressão não realizada. */
@Composable
private fun SemImpressora(onFinished: () -> Unit, destino: String?) {
    val restante = contagemRegressiva(AUTO_FINISH_SECONDS, onFinished)
    CenteredColumn {
        TotemEnviadoAoTelefone(
            titulo = stringResource(R.string.bus_print_sent_title),
            destino = destino,
            aviso = stringResource(R.string.bus_print_no_printer),
        )
        AutoReturn(restante)
        TotemPrimaryButton(
            text = stringResource(R.string.bus_print_continue),
            onClick = onFinished,
            trailingArrow = false,
        )
    }
}

@Composable
private fun Falhou(onRetry: () -> Unit, onFinish: () -> Unit, destino: String?) {
    // I1: cliente que foi embora não deixa o totem preso aqui — volta ao início sozinho.
    // Reinicia a contagem a cada "Tentar novamente" (a tela sai e volta pra este estado).
    val restante = contagemRegressiva(FAIL_AUTO_FINISH_SECONDS, onFinish)
    // Sem detalhe técnico pro cliente: destaque no envio ao telefone/e-mail; a falha vira aviso.
    CenteredColumn {
        TotemEnviadoAoTelefone(
            titulo = stringResource(R.string.bus_print_sent_title),
            destino = destino,
            aviso = stringResource(R.string.bus_print_failed_title),
        )
        Text(
            text = stringResource(R.string.bus_print_failed_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = TotemPalette.Ink,
            textAlign = TextAlign.Center,
        )
        TotemPrimaryButton(text = stringResource(R.string.bus_retry), onClick = onRetry, trailingArrow = false)
        TotemSecondaryButton(text = stringResource(R.string.bus_print_finish), onClick = onFinish)
        AutoReturn(restante)
    }
}

/** Conta de [segundos] até 0 e chama [onFim]; devolve o tempo restante pra exibir. */
@Composable
private fun contagemRegressiva(segundos: Int, onFim: () -> Unit): Int {
    var restante by remember { mutableIntStateOf(segundos) }
    LaunchedEffect(Unit) {
        while (restante > 0) {
            delay(1_000)
            restante--
        }
        onFim()
    }
    return restante
}

@Composable
private fun AutoReturn(segundos: Int) {
    Text(
        text = stringResource(R.string.bus_print_auto_return, segundos),
        style = MaterialTheme.typography.titleMedium,
        color = TotemPalette.InkMuted,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun CenteredColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) { content() }
}

// Mesmos tempos do barco: 10 s no sucesso; 60 s na falha (tempo de ler e tentar de novo).
private const val AUTO_FINISH_SECONDS = 10
private const val FAIL_AUTO_FINISH_SECONDS = 60
