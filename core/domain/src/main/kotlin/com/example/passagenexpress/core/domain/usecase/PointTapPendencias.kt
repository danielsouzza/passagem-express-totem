package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.common.result.AppError
import com.example.passagenexpress.core.common.result.AppResult
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pedidos cuja cobrança na maquininha Point **não teve o cancelamento confirmado** (cliente
 * abandonou, tempo esgotou, o backend não conseguiu cancelar porque a order já estava na tela do
 * terminal). Enquanto houver pendência, o totem não manda outra cobrança: a nova ficaria em fila
 * atrás da anterior (o MP só aceita uma order pendente por terminal) e o próximo cliente poderia
 * pagar a cobrança do anterior achando que é a dele.
 *
 * Fica em memória do processo: a order Point do backend expira sozinha (hoje `PT60S`), então uma
 * pendência mais velha que [TTL_MS] não segura mais o terminal.
 */
@Singleton
class PointTapPendencias @Inject constructor() {

    private val pendentes = ConcurrentHashMap<Long, Long>()

    fun registrar(pedidoId: Long, agoraMs: Long = System.currentTimeMillis()) {
        pendentes[pedidoId] = agoraMs
    }

    fun resolver(pedidoId: Long) {
        pendentes.remove(pedidoId)
    }

    /** Pendências ainda válidas (descarta as que passaram do [TTL_MS]). */
    fun ativas(agoraMs: Long = System.currentTimeMillis()): List<Long> {
        pendentes.entries.removeIf { agoraMs - it.value > TTL_MS }
        return pendentes.keys.toList()
    }

    companion object {
        /** Bem acima da expiração da order no backend (60 s): margem para `action_required`. */
        const val TTL_MS = 10 * 60 * 1000L
    }
}

/**
 * Resultado do cancelamento no backend, do ponto de vista da maquininha: [liberou] = não há mais
 * order aberta deste pedido (cancelada agora, já finalizada/cancelada/expirada, ou nunca existiu).
 *
 * Mapeamento do `POST /api/payments/{pedidoId}/cancel`:
 * - 200 → cancelada.
 * - 409 "Order já está com status …" / 422 "Nenhuma order aberta" (AppError.Validation) e 404 →
 *   nada para cancelar.
 * - 502 (o MP recusou: order `at_terminal`, que só cancela na própria maquininha), rede, timeout →
 *   **não confirmado**: a cobrança pode continuar na tela do terminal.
 */
internal fun AppResult<Unit>.liberouTerminal(): Boolean = when (this) {
    is AppResult.Success -> true
    is AppResult.Failure -> error is AppError.Validation || error is AppError.NotFound
}
