package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.domain.repository.PointTapRepository
import javax.inject.Inject

/**
 * Cancela a order Point do pedido no backend e diz se a maquininha ficou livre (`true`) ou se o
 * cancelamento **não foi confirmado** (`false`: a cobrança pode seguir na tela do terminal e o
 * cliente precisa cancelar nela). Sem confirmação, o pedido entra em [PointTapPendencias] e a
 * próxima cobrança só sai depois de [VerificarTerminalPointLivreUseCase] liberar.
 */
class CancelarPointTapOrderUseCase @Inject constructor(
    private val repository: PointTapRepository,
    private val pendencias: PointTapPendencias,
) {
    suspend operator fun invoke(pedidoId: Long): Boolean {
        // Registra antes da chamada: se o processo/escopo morrer no meio, a pendência fica.
        pendencias.registrar(pedidoId)
        val liberou = repository.cancelarOrder(pedidoId).liberouTerminal()
        if (liberou) pendencias.resolver(pedidoId)
        return liberou
    }
}
