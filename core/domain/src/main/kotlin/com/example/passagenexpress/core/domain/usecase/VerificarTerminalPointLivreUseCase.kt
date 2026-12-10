package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.repository.PointTapRepository
import javax.inject.Inject

/**
 * Antes de mandar uma cobrança para a maquininha: tenta resolver as cobranças anteriores cujo
 * cancelamento não foi confirmado ([PointTapPendencias]). Para cada uma, consulta o status (o
 * backend atualiza o `mp_status` com o MP — order expirada vira CANCELED) e tenta cancelar de
 * novo. Retorna `true` quando não sobra nenhuma pendência (pode enviar).
 *
 * O backend não expõe "orders pendentes por terminal" (nem o MP, para Point): só dá para checar
 * os pedidos que o próprio totem criou.
 */
class VerificarTerminalPointLivreUseCase @Inject constructor(
    private val repository: PointTapRepository,
    private val pendencias: PointTapPendencias,
) {
    suspend operator fun invoke(): Boolean {
        for (pedidoId in pendencias.ativas()) {
            val status = repository.obterStatus(pedidoId)
            if (status is AppResult.Success && status.value.status.isTerminal) {
                pendencias.resolver(pedidoId)
                continue
            }
            if (repository.cancelarOrder(pedidoId).liberouTerminal()) {
                pendencias.resolver(pedidoId)
            }
        }
        return pendencias.ativas().isEmpty()
    }
}
