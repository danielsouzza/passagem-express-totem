package com.example.passagenexpress.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.example.passagenexpress.core.designsystem.theme.LocalTotemNavDirection
import com.example.passagenexpress.core.designsystem.theme.TotemMotionTokens
import com.example.passagenexpress.core.designsystem.theme.TotemNavDirection
import com.example.passagenexpress.core.designsystem.theme.TotemNavDirectionHolder
import com.example.passagenexpress.core.designsystem.theme.rememberTotemReducedMotion
import com.example.passagenexpress.core.domain.model.Modalidade
import com.example.passagenexpress.feature.bus.navigation.BUS_GRAPH_ROUTE
import com.example.passagenexpress.feature.bus.navigation.busGraph
import com.example.passagenexpress.feature.idle.navigation.IDLE_ROUTE
import com.example.passagenexpress.feature.idle.navigation.idleScreen
import com.example.passagenexpress.feature.passenger.navigation.PASSENGER_ROUTE
import com.example.passagenexpress.feature.passenger.navigation.passengerRoute
import com.example.passagenexpress.feature.passenger.navigation.passengerScreen
import com.example.passagenexpress.feature.payment.navigation.paymentRoute
import com.example.passagenexpress.feature.payment.navigation.paymentScreen
import com.example.passagenexpress.feature.print.navigation.printRoute
import com.example.passagenexpress.feature.print.navigation.printScreen
import com.example.passagenexpress.feature.room.navigation.roomRoute
import com.example.passagenexpress.feature.room.navigation.roomScreen
import com.example.passagenexpress.feature.settings.navigation.SETTINGS_ROUTE
import com.example.passagenexpress.feature.settings.navigation.settingsScreen
import com.example.passagenexpress.feature.setup.navigation.SETUP_ROUTE
import com.example.passagenexpress.feature.setup.navigation.setupScreen
import com.example.passagenexpress.feature.trip.navigation.TRIP_ROUTE
import com.example.passagenexpress.feature.trip.navigation.tripScreen

@Composable
fun TotemNavHost(
    navController: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier,
) {
    // Volta ao Idle limpando a pilha da compra (mesmo efeito do botão Início).
    val voltarAoIdle: () -> Unit = {
        navController.navigate(IDLE_ROUTE) {
            popUpTo(IDLE_ROUTE) { inclusive = false }
            launchSingleTop = true
        }
    }
    // Sentido da navegação para o TotemScreenScaffold deslizar só o conteúdo (ver Motion.kt).
    // O listener roda dentro do navigate(), antes da tela nova compor.
    val navDirection = remember { TotemNavDirectionHolder() }
    DisposableEffect(navController) {
        var lastEntryId: String? = null
        val listener = NavController.OnDestinationChangedListener { controller, destination, _ ->
            val entryId = controller.currentBackStackEntry?.id
            val direction = when {
                destination.route.isCrossfadeRoute() -> TotemNavDirection.Reset
                lastEntryId == null || entryId == lastEntryId -> TotemNavDirection.None
                controller.previousBackStackEntry?.id == lastEntryId -> TotemNavDirection.Forward
                else -> TotemNavDirection.Back
            }
            lastEntryId = entryId
            navDirection.update(direction)
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }
    val reducedMotion = rememberTotemReducedMotion()
    CompositionLocalProvider(LocalTotemNavDirection provides navDirection) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = modifier,
            // O NavHost só faz fade: topo (status bar) e rodapé se repetem entre telas e não devem
            // deslizar. O deslocamento lateral (direita = avançar, esquerda = voltar) é do conteúdo,
            // feito pelo TotemScreenScaffold. A tela de baixo fica opaca até a de cima terminar, então
            // o topo não "pisca" nem aparece tela branca no meio.
            enterTransition = { if (reducedMotion) EnterTransition.None else totemEnter() },
            exitTransition = { if (reducedMotion) ExitTransition.None else totemExit() },
            popEnterTransition = { if (reducedMotion) EnterTransition.None else totemPopEnter() },
            popExitTransition = { if (reducedMotion) ExitTransition.None else totemPopExit() },
        ) {
            setupScreen(
                onSetupCompleted = {
                    navController.navigate(IDLE_ROUTE) {
                        popUpTo(SETUP_ROUTE) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
            idleScreen(
                // A home já resolve a modalidade: com uma só, o "Toque para começar" chega aqui com
                // ela; com as duas, o card tocado. Barco → lista de viagens; ônibus → busca de destino
                // (a lista de viagens de ônibus depende de destino + data).
                onStartModalidade = { modalidade ->
                    val destino = when (modalidade) {
                        Modalidade.Rodoviario -> BUS_GRAPH_ROUTE
                        Modalidade.Hidroviario -> TRIP_ROUTE
                    }
                    navController.navigate(destino) {
                        launchSingleTop = true
                    }
                },
                onSecretLongPress = {
                    navController.navigate(SETUP_ROUTE) {
                        popUpTo(IDLE_ROUTE) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onSettings = {
                    navController.navigate(SETTINGS_ROUTE) {
                        launchSingleTop = true
                    }
                },
            )
            busGraph(
                navController = navController,
                onExit = { navController.voltarSeguro() },
                onFinished = voltarAoIdle,
            )
            settingsScreen(
                onBack = {
                    if (navController.telaAtualPronta()) navController.popBackStack(IDLE_ROUTE, inclusive = false)
                },
            )
            tripScreen(
                onTripConfirmed = { trecho ->
                    navController.navigate(roomRoute(trecho)) {
                        launchSingleTop = true
                    }
                },
                onBack = {
                    navController.voltarSeguro()
                },
            )
            roomScreen(
                onSaleStarted = { sale, rawTrechoArg ->
                    navController.navigate(passengerRoute(sale, rawTrechoArg)) {
                        launchSingleTop = true
                    }
                },
                onBack = {
                    navController.voltarSeguro()
                },
            )
            passengerScreen(
                onPassengersCompleted = { completed ->
                    val pedidoId = navController.currentBackStackEntry?.savedStateHandle?.get<Long>(PEDIDO_ID)
                    navController.navigate(
                        paymentRoute(completed.rawTrechoArg, completed.passageiros, completed.contato, pedidoId)
                    ) {
                        launchSingleTop = true
                    }
                },
                onBack = {
                    navController.voltarSeguro()
                },
            )
            paymentScreen(
                onPedidoCriado = { pedidoId ->
                    navController.previousBackStackEntry
                        ?.takeIf { it.destination.route == PASSENGER_ROUTE }
                        ?.savedStateHandle?.set(PEDIDO_ID, pedidoId)
                },
                // Pagamento aprovado: segue pra etapa de impressão dos bilhetes (última do fluxo).
                onPaid = { approved ->
                    // Tira passageiros/pagamento da pilha: um back do sistema na impressão não
                    // pode voltar a uma tela de pagamento já concluída.
                    navController.navigate(printRoute(approved.pedidoId)) {
                        popUpTo(PASSENGER_ROUTE) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBack = {
                    navController.voltarSeguro()
                },
                // Pix expirado (G2): volta ao Idle limpando a compra.
                onExpiredExit = voltarAoIdle,
            )
            printScreen(
                // Bilhetes impressos (ou cliente concluiu): limpa a pilha da compra e volta pro Idle.
                onFinished = {
                    navController.navigate(IDLE_ROUTE) {
                        popUpTo(IDLE_ROUTE) { inclusive = false }
                        launchSingleTop = true
                    }
                },
            )
        }
    }
}

private const val PEDIDO_ID = "pedidoId"

// ---- Transições de tela ----------------------------------------------------------------------

/** Início/configuração inicial: troca por fade cruzado, sem deslizar (reset, inatividade). */
private fun String?.isCrossfadeRoute(): Boolean = this == IDLE_ROUTE || this == SETUP_ROUTE

/** Impressão (fim da compra, barco ou ônibus): entrada "de conclusão" com leve crescimento. */
private fun String?.isPrintRoute(): Boolean =
    this != null && (startsWith("print/") || startsWith("bus/print/"))

private val NavBackStackEntry.routeName: String? get() = destination.route

/** Chegar no Início/config (reset, inatividade, fim da compra) ou sair da config inicial. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isCrossfade(): Boolean =
    targetState.routeName.isCrossfadeRoute() || initialState.routeName == SETUP_ROUTE

/** Fade cruzado simétrico (de/para Início). As duas telas têm fundo branco: sem flash. */
private val crossfadeIn = fadeIn(tween(TotemMotionTokens.DurationBase, easing = TotemMotionTokens.EaseInOut))
private val crossfadeOut = fadeOut(tween(TotemMotionTokens.DurationBase, easing = TotemMotionTokens.EaseInOut))

/** Tela nova (por cima) aparece rápido; a de baixo fica opaca até ela cobrir tudo e só então some. */
private val forwardIn = fadeIn(tween(TotemMotionTokens.DurationFast + 20, easing = TotemMotionTokens.EaseOut))
private val holdThenOut = fadeOut(tween(durationMillis = 1, delayMillis = TotemMotionTokens.DurationBase))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.totemEnter(): EnterTransition = when {
    isCrossfade() -> crossfadeIn
    targetState.routeName.isPrintRoute() ->
        fadeIn(tween(TotemMotionTokens.DurationBase, easing = TotemMotionTokens.EaseOut)) +
            scaleIn(tween(TotemMotionTokens.DurationBase, easing = TotemMotionTokens.EaseOut), initialScale = 0.96f)
    else -> forwardIn
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.totemExit(): ExitTransition =
    if (isCrossfade()) crossfadeOut else holdThenOut

/** Voltar: a tela anterior já está embaixo, opaca; a atual (por cima) some com fade. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.totemPopEnter(): EnterTransition =
    if (isCrossfade()) crossfadeIn else EnterTransition.None

private fun AnimatedContentTransitionScope<NavBackStackEntry>.totemPopExit(): ExitTransition =
    if (isCrossfade()) {
        crossfadeOut
    } else {
        fadeOut(tween(TotemMotionTokens.DurationFast + 20, easing = TotemMotionTokens.EaseIn))
    }


/**
 * A tela do topo já terminou de entrar (RESUMED). Durante a animação de troca, a tela que está
 * saindo ainda recebe toque; sem essa checagem, vários toques rápidos em "Voltar" faziam um
 * popBackStack por toque, tirando até o Início da pilha e deixando o NavHost em branco.
 */
internal fun NavController.telaAtualPronta(): Boolean =
    currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED

/** Voltar protegido contra toque repetido: só volta com a tela pronta e se houver tela anterior. */
internal fun NavController.voltarSeguro(): Boolean =
    telaAtualPronta() && previousBackStackEntry != null && popBackStack()
