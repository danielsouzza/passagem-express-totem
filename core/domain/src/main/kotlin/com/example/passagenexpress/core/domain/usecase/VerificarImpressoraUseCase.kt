package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.domain.printer.TicketPrinter
import javax.inject.Inject

/** `true` se há impressora conectada; sem ela, a etapa final só confirma o envio ao telefone. */
class VerificarImpressoraUseCase @Inject constructor(
    private val printer: TicketPrinter,
) {
    suspend operator fun invoke(): Boolean = runCatching { printer.isConnected() }.getOrDefault(false)
}
