package com.example.passagenexpress.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Regra de inatividade declarada por uma tela (C1). A raiz do app aplica um timeout padrão por
 * rota; uma tela pode sobrescrever enquanto estiver em composição via [TotemInactivityRule].
 */
sealed interface InactivityRule {
    /** Sem timeout (ex.: pagamento com cartão em andamento, impressão). */
    data object Disabled : InactivityRule

    /** Timeout próprio, em ms, até abrir o "Ainda está aí?". */
    data class Timeout(val millis: Long) : InactivityRule
}

/**
 * Registro das regras declaradas pelas telas. Vale a última registrada (tela mais recente), o que
 * evita a tela que está saindo (animação de navegação) sobrescrever a que está entrando.
 */
@Stable
class InactivityRuleRegistry {
    private val entries = mutableStateListOf<Pair<Any, InactivityRule>>()

    val current: InactivityRule?
        get() = entries.lastOrNull()?.second

    internal fun set(key: Any, rule: InactivityRule) {
        val index = entries.indexOfFirst { it.first === key }
        if (index >= 0) entries[index] = key to rule else entries.add(key to rule)
    }

    internal fun remove(key: Any) {
        entries.removeAll { it.first === key }
    }
}

/** Notifica a raiz de que houve toque do usuário (zera o contador de inatividade). */
val LocalTotemUserActivity = staticCompositionLocalOf<() -> Unit> { {} }

/** Registro de regras de inatividade da raiz (null fora do app, ex.: previews). */
val LocalTotemInactivityRules = staticCompositionLocalOf<InactivityRuleRegistry?> { null }

/**
 * Declara a regra de inatividade da tela enquanto este composable estiver em composição.
 * `rule = null` não registra nada (vale o padrão da rota).
 */
@Composable
fun TotemInactivityRule(rule: InactivityRule?) {
    val registry = LocalTotemInactivityRules.current ?: return
    val key = remember { Any() }
    DisposableEffect(registry, rule) {
        if (rule != null) registry.set(key, rule) else registry.remove(key)
        onDispose { registry.remove(key) }
    }
}

/**
 * Observa qualquer toque (sem consumir) e chama [onActivity]. Usa o passe Initial pra ver o evento
 * antes dos filhos, então botões, listas e teclados continuam funcionando normalmente.
 */
fun Modifier.trackUserActivity(onActivity: () -> Unit): Modifier = pointerInput(onActivity) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial)
            onActivity()
        }
    }
}
