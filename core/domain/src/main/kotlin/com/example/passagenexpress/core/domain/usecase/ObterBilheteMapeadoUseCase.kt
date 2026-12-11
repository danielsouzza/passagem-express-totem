package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.BilheteMapeado
import com.example.passagenexpress.core.domain.repository.PedidoRepository
import kotlinx.coroutines.delay
import javax.inject.Inject

/**
 * Mapa do bilhete de uma passagem. Falha transitória ([ehFalhaTransitoria]) é tentada de novo
 * algumas vezes antes de virar erro na tela: logo após o pagamento real o backend ainda está
 * emitindo o BP-e e notificando o cliente na mesma requisição que aprovou o pedido (ver
 * [ObterPassagensDoPedidoUseCase]).
 */
class ObterBilheteMapeadoUseCase internal constructor(
    private val pedidoRepository: PedidoRepository,
    private val pausa: suspend (Long) -> Unit,
) {
    @Inject
    constructor(pedidoRepository: PedidoRepository) : this(pedidoRepository, { delay(it) })

    suspend operator fun invoke(passageiroViagemId: Long): AppResult<BilheteMapeado> {
        var tentativa = 1
        while (true) {
            val r = pedidoRepository.obterBilheteMapeado(passageiroViagemId)
            if (r is AppResult.Success || tentativa >= MAX_TENTATIVAS) return r
            if (!ehFalhaTransitoria((r as AppResult.Failure).error)) return r
            tentativa += 1
            pausa(INTERVALO_MS)
        }
    }

    companion object {
        const val MAX_TENTATIVAS = 4
        const val INTERVALO_MS = 3_000L
    }
}
