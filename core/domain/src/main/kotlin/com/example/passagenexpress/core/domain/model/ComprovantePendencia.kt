package com.example.passagenexpress.core.domain.model

import java.time.LocalDateTime

/**
 * Comprovante de "atendimento pendente": a maquininha falhou (sem comunicação, sem resposta a
 * tempo ou status do pagamento indefinido) e o cliente precisa ir à agência ao lado concluir o
 * atendimento. Só leva o código do pedido e a hora — nada de detalhe técnico no papel.
 */
data class ComprovantePendencia(
    /** Código do pedido como o atendente vai procurar (hoje, o id do pedido). */
    val codigoPedido: String,
    val emitidoEm: LocalDateTime,
)
