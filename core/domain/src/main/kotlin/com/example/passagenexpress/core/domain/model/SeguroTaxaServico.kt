package com.example.passagenexpress.core.domain.model

import kotlin.math.roundToLong

/**
 * Apólice de seguro que o canal pode vender numa perna (`seguro` de `api/reservas/comecar-venda` e
 * de cada grupo de `passagens_agrupadas` do pedido). null na perna = não oferecer "Incluir seguro".
 * O seguro é contratado por passageiro (`dataComodos[].seguro`); o valor final é sempre o que o
 * backend calcula — [valorPara] é só a estimativa exibida.
 */
data class SeguroOferta(
    val id: Long,
    /** Valor fixo por passagem; null quando a apólice é percentual. */
    val valor: Double?,
    /** Percentual sobre a passagem (com desconto, sem taxa de embarque); null quando fixo. */
    val percentual: Double?,
    val descricao: String = "",
) {
    /** Estimativa do seguro para uma passagem de [base] (mesma regra do backend: centavos, nunca negativo). */
    fun valorPara(base: Double): Double {
        val bruto = when {
            percentual != null -> base.coerceAtLeast(0.0) * percentual / 100.0
            valor != null -> valor
            else -> 0.0
        }
        return (bruto * 100).roundToLong() / 100.0
    }

    companion object {
        /** Veículo (tipo 6) não pode contratar seguro (`Seguro::itemPodeContratar`). */
        fun itemPodeContratar(tipoComodidadeId: Long): Boolean = tipoComodidadeId != 6L
    }
}

/**
 * Taxa de serviço cobrada em cada passagem de uma perna (`taxa_servico`; null = não cobra).
 * O backend trata a venda do totem como canal online. O valor cobrado vem no pedido
 * (`valor_taxa_servico`), já somado no `total`.
 */
data class TaxaServico(
    val id: Long,
    val nome: String,
    val percentual: Boolean,
    val valor: Double,
)
