package com.example.passagenexpress.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.passagenexpress.core.designsystem.R as DsR
import com.example.passagenexpress.core.designsystem.component.TotemConfirmDialog
import com.example.passagenexpress.core.designsystem.component.TotemLoading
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
            when (destination) {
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
