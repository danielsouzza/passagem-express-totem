package com.example.passagenexpress.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.passagenexpress.core.designsystem.R as DsR
import com.example.passagenexpress.core.designsystem.component.TotemConfirmDialog
import com.example.passagenexpress.core.designsystem.component.TotemLoading
import com.example.passagenexpress.core.designsystem.theme.TotemMotionTokens
import com.example.passagenexpress.feature.bus.navigation.BUS_GRAPH_ROUTE
import com.example.passagenexpress.feature.idle.navigation.IDLE_ROUTE
import com.example.passagenexpress.feature.setup.navigation.SETUP_ROUTE
import com.example.passagenexpress.ui.chrome.TotemAppChrome
import com.example.passagenexpress.ui.inactivity.InactivityPolicy
import com.example.passagenexpress.ui.inactivity.TotemInactivityHost
import com.example.passagenexpress.ui.locale.ProvideAppLocale
import com.example.passagenexpress.ui.navigation.TotemNavHost

@Composable
fun TotemApp(viewModel: TotemRootViewModel = hiltViewModel()) {
    val destination by viewModel.rootDestination.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    ProvideAppLocale(language = language) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            // Carregando → app: fade curto. Chaveado só em "está carregando" para nunca compor dois
            // NavHosts com o mesmo navController ao mesmo tempo (Setup ↔ Idle troca direto).
            Crossfade(
                targetState = destination == RootDestination.Loading,
                modifier = Modifier.fillMaxSize(),
                animationSpec = tween(TotemMotionTokens.DurationBase, easing = TotemMotionTokens.EaseInOut),
                label = "rootLoading",
            ) { loading ->
                if (loading) TotemLoading() else when (destination) {
                    RootDestination.Loading -> TotemLoading()
                    RootDestination.Setup -> TotemNavHost(
                        navController = navController,
                        startDestination = SETUP_ROUTE,
                    )
                    RootDestination.Idle -> {
                        // Volta ao Idle limpando a pilha da compra (descarta os ViewModels da venda).
                        val resetToIdle: () -> Unit = {
                            navController.navigate(IDLE_ROUTE) {
                                popUpTo(IDLE_ROUTE) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                        var confirmCancel by remember { mutableStateOf(false) }
                        // Início (topo) e Cancelar (rodapé) pedem confirmação durante a compra (C2).
                        // Fora da compra (Idle, configurações, impressão) voltam direto como antes.
                        val requestCancel: () -> Unit = {
                            val route = navController.currentBackStackEntry?.destination?.route
                            if (InactivityPolicy.needsCancelConfirmation(route)) confirmCancel = true else resetToIdle()
                        }
                        // Fluxo de ônibus (rotas "bus/..."): o topo mostra a marca da Top Passagens junto.
                        val backStackEntry by navController.currentBackStackEntryAsState()
                        val noOnibus = backStackEntry?.destination?.route?.startsWith(BUS_GRAPH_ROUTE) == true
                        // Chegou na home (fim, cancelar ou inatividade): próximo cliente começa no
                        // idioma padrão do totem.
                        val naHome = backStackEntry?.destination?.route == IDLE_ROUTE
                        // Pedido criado e não pago é cancelado no backend (silencioso).
                        LaunchedEffect(naHome) {
                            if (naHome) {
                                viewModel.resetSessionLanguage()
                                viewModel.cancelarPedidosEmAberto()
                            }
                        }
                        TotemInactivityHost(
                            navController = navController,
                            onExpired = {
                                confirmCancel = false
                                resetToIdle()
                            },
                        ) {
                            TotemAppChrome(
                                onHomeClick = requestCancel,
                                onCancel = requestCancel,
                                coBrand = noOnibus,
                            ) {
                                TotemNavHost(
                                    navController = navController,
                                    startDestination = IDLE_ROUTE,
                                )
                            }
                            if (confirmCancel) {
                                TotemConfirmDialog(
                                    title = stringResource(DsR.string.totem_cancel_confirm_title),
                                    message = stringResource(DsR.string.totem_cancel_confirm_message),
                                    primaryLabel = stringResource(DsR.string.totem_cancel_confirm_keep),
                                    onPrimary = { confirmCancel = false },
                                    dangerLabel = stringResource(DsR.string.totem_cancel_confirm_cancel),
                                    onDanger = {
                                        confirmCancel = false
                                        resetToIdle()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
