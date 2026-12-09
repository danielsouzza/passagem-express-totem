package com.example.passagenexpress.ui.inactivity

import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.passagenexpress.core.designsystem.R as DsR
import com.example.passagenexpress.core.designsystem.component.InactivityRule
import com.example.passagenexpress.core.designsystem.component.InactivityRuleRegistry
import com.example.passagenexpress.core.designsystem.component.LocalTotemInactivityRules
import com.example.passagenexpress.core.designsystem.component.LocalTotemUserActivity
import com.example.passagenexpress.core.designsystem.component.TotemConfirmDialog
import com.example.passagenexpress.core.designsystem.component.trackUserActivity
import kotlinx.coroutines.delay

/**
 * Timeout global de inatividade (C1). Observa todo toque (raiz + Dialogs, via ProvideDialogLocale),
 * escolhe o timeout pela rota atual (ou pela regra declarada pela tela) e, esgotado o tempo, abre
 * "Ainda está aí?" com 20 s. Sem resposta, chama [onExpired] (volta ao Idle limpando a pilha, o que
 * descarta os ViewModels da compra).
 */
@Composable
fun TotemInactivityHost(
    navController: NavHostController,
    onExpired: () -> Unit,
    content: @Composable () -> Unit,
) {
    val registry = remember { InactivityRuleRegistry() }
    // Não é State de propósito: cada toque só grava o horário, sem recompor nada.
    val lastActivity = remember { longArrayOf(SystemClock.elapsedRealtime()) }
    val reportActivity: () -> Unit = remember { { lastActivity[0] = SystemClock.elapsedRealtime() } }
    val currentOnExpired by rememberUpdatedState(onExpired)

    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val timeoutMs = when (val rule = registry.current) {
        null -> InactivityPolicy.defaultTimeoutFor(route)
        InactivityRule.Disabled -> null
        is InactivityRule.Timeout -> rule.millis
    }

    var state by remember { mutableStateOf<InactivityState>(InactivityState.Active) }

    LaunchedEffect(route, timeoutMs) {
        // Troca de tela ou de regra (ex.: Pix começou) recomeça a contagem.
        reportActivity()
        state = InactivityState.Active
        while (true) {
            val novo = InactivityPolicy.evaluate(
                idleMs = SystemClock.elapsedRealtime() - lastActivity[0],
                timeoutMs = timeoutMs,
            )
            if (novo is InactivityState.Expired) {
                reportActivity()
                state = InactivityState.Active
                currentOnExpired()
            } else {
                state = novo
            }
            delay(if (state is InactivityState.Warning) 250L else 1_000L)
        }
    }

    CompositionLocalProvider(
        LocalTotemUserActivity provides reportActivity,
        LocalTotemInactivityRules provides registry,
    ) {
        Box(modifier = Modifier.fillMaxSize().trackUserActivity(reportActivity)) {
            content()
        }
        val warning = state as? InactivityState.Warning
        if (warning != null) {
            val continuar = {
                reportActivity()
                state = InactivityState.Active
            }
            TotemConfirmDialog(
                title = stringResource(DsR.string.totem_inactivity_title),
                message = stringResource(DsR.string.totem_inactivity_message, warning.secondsLeft),
                primaryLabel = stringResource(DsR.string.totem_inactivity_continue),
                onPrimary = continuar,
                dangerLabel = null,
                onDanger = {},
                countdown = warning.secondsLeft,
            )
        }
    }
}
