package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.common.result.AppError
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.PointTapPaymentResult
import com.example.passagenexpress.core.domain.model.PointTapStatus

/**
 * Regras que separam uma falha **comum** do cartão (recusa, cliente cancelou, regra de negócio —
 * o cliente pode tentar de novo) de uma falha da **maquininha** em que o totem não sabe se o
 * pagamento passou (sem comunicação, sem resposta a tempo, status indefinido). Nesse segundo caso
 * o totem imprime o comprovante de atendimento pendente e manda o cliente à agência ao lado.
 */
object FalhaMaquininha {

    /**
     * Tentativas seguidas em que a maquininha continua presa (outra cobrança na tela que não sai,
     * "Já cancelei" sem confirmar) antes de desistir e mandar o cliente à agência.
     */
    const val MAX_TENTATIVAS_MAQUININHA_PRESA = 3

    /**
     * Falha ao criar a cobrança é de comunicação com a maquininha? Rede/timeout (a order pode ter
     * sido criada sem a resposta chegar), 5xx (o backend devolve 502 quando o MP recusa, ex.:
     * `already_queued_order_for_terminal`) e erro inesperado → sim. 4xx de regra de negócio
     * (recusa, "Pedido já foi pago", validação) → não: segue o fluxo normal de falha.
     */
    fun ehFalhaDeComunicacao(erro: AppError): Boolean = when (erro) {
        is AppError.Network, is AppError.Timeout, is AppError.Server, is AppError.Unknown -> true
        is AppError.Unauthorized, is AppError.NotFound, is AppError.Validation -> false
    }

    /** Desfecho de um cancelamento de cobrança (cliente cancelou, tempo esgotou, polling caiu). */
    enum class DesfechoCancelamento {
        /** O cliente pagou no último instante: segue para a impressão do bilhete. */
        Pago,

        /** Cancelamento confirmado: nada foi cobrado, a maquininha está livre. */
        Liberado,

        /**
         * Cancelamento não confirmado, mas o status é conhecido (ainda pendente): o cliente
         * cancela na própria maquininha (tela "cancele na maquininha").
         */
        CancelarNaMaquininha,

        /**
         * Nem o cancelamento foi confirmado nem o status pôde ser lido: o totem não sabe se o
         * pagamento passou → atendimento pendente (agência ao lado).
         */
        Indefinido,
    }

    fun desfechoCancelamento(
        liberou: Boolean,
        status: AppResult<PointTapPaymentResult>,
    ): DesfechoCancelamento = when {
        status is AppResult.Success && status.value.status == PointTapStatus.Paid -> DesfechoCancelamento.Pago
        liberou -> DesfechoCancelamento.Liberado
        status is AppResult.Failure -> DesfechoCancelamento.Indefinido
        else -> DesfechoCancelamento.CancelarNaMaquininha
    }
}
