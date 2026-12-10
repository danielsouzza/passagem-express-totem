package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.common.result.AppError
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.ComprovantePendencia
import com.example.passagenexpress.core.domain.printer.TicketPrinter
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * Imprime o comprovante de atendimento pendente (falha da maquininha). Best-effort: qualquer erro
 * vira [AppResult.Failure] — a tela mostra a mesma orientação de qualquer jeito. Sem impressora,
 * em debug a implementação salva o ESC/POS em arquivo (igual ao bilhete).
 */
class ImprimirComprovantePendenciaUseCase @Inject constructor(
    private val printer: TicketPrinter,
) {
    suspend operator fun invoke(
        pedidoId: Long,
        agora: LocalDateTime = LocalDateTime.now(),
    ): AppResult<Unit> = runCatching {
        printer.printComprovantePendencia(
            ComprovantePendencia(codigoPedido = pedidoId.toString(), emitidoEm = agora),
        )
    }.getOrElse { e ->
        if (e is kotlinx.coroutines.CancellationException) throw e
        AppResult.Failure(AppError.Unknown(message = e.message, cause = e))
    }
}
