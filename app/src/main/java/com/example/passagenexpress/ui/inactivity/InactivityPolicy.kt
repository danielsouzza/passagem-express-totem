package com.example.passagenexpress.ui.inactivity

/** Estado do timeout de inatividade (C1), derivado do tempo desde o último toque. */
sealed interface InactivityState {
    data object Active : InactivityState

    /** "Ainda está aí?" aberto; [secondsLeft] até voltar ao Idle. */
    data class Warning(val secondsLeft: Int) : InactivityState

    /** Contagem acabou: resetar pro Idle. */
    data object Expired : InactivityState
}

/**
 * Regras puras do timeout de inatividade, sem dependência de Android (testável com JUnit).
 *
 * - Telas do fluxo (etapas 1–4) e configurações: 60 s sem toque.
 * - Pix aguardando pagamento: 90 s (a tela de pagamento declara isso).
 * - Depois do timeout, 20 s de "Ainda está aí?" antes de voltar ao Idle.
 * - Sem timeout no Idle, no setup, na impressão (a tela de falha tem retorno próprio) e no
 *   pagamento do ônibus (fluxo desativado em produção; sem regra fina de cartão/Pix lá).
 */
object InactivityPolicy {
    const val FLOW_TIMEOUT_MS = 60_000L
    const val PIX_TIMEOUT_MS = 90_000L
    const val SETTINGS_TIMEOUT_MS = 60_000L
    const val WARNING_MS = 20_000L

    private val semTimeout = setOf("idle", "setup")
    private val prefixosSemTimeout = listOf("print/", "bus/print", "bus/payment")

    /** Timeout padrão da rota, ou null se a rota não tem timeout. */
    fun defaultTimeoutFor(route: String?): Long? = when {
        route == null -> null
        route in semTimeout -> null
        prefixosSemTimeout.any { route.startsWith(it) } -> null
        route == "settings" -> SETTINGS_TIMEOUT_MS
        else -> FLOW_TIMEOUT_MS
    }

    /**
     * Início/Cancelar pedem "Cancelar a compra?" só dentro da compra. No Idle, setup,
     * configurações e impressão (já pago) a ação segue direta, como antes.
     */
    fun needsCancelConfirmation(route: String?): Boolean = when {
        route == null -> false
        route in semTimeout || route == "settings" -> false
        route.startsWith("print/") || route.startsWith("bus/print") -> false
        else -> true
    }

    fun evaluate(idleMs: Long, timeoutMs: Long?, warningMs: Long = WARNING_MS): InactivityState {
        if (timeoutMs == null || idleMs < timeoutMs) return InactivityState.Active
        val restante = timeoutMs + warningMs - idleMs
        if (restante <= 0) return InactivityState.Expired
        return InactivityState.Warning(secondsLeft = ((restante + 999) / 1000).toInt())
    }
}
