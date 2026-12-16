package com.example.passagenexpress.core.domain.model

import java.time.LocalDateTime

data class Pedido(
    val id: Long,
    val status: PedidoStatus,
    val totalPassagens: Double,
    val totalTaxas: Double,
    /** O que o cliente paga, calculado pelo backend: passagens + taxas + seguro + taxa de serviço. */
    val total: Double,
    val criadoEm: LocalDateTime,
    /** Soma dos seguros contratados (já incluída em [total]). */
    val valorSeguro: Double = 0.0,
    /** Taxa de serviço do pedido (já incluída em [total]). */
    val valorTaxaServico: Double = 0.0,
    /** Apólice oferecida na perna (`passagens_agrupadas[].seguro`); null = não oferecer seguro. */
    val seguroOferta: SeguroOferta? = null,
    val itens: List<ItemPedido> = emptyList(),
    /** Aviso do backend (ex.: valor de ocupante do camarote ajustado); null = sem aviso. */
    val warning: String? = null,
)

enum class PedidoStatus { Aberto, Pago, Cancelado, Expirado }

data class ItemPedido(
    val comodoId: Long,
    val tipoComodidadeId: Long,
    val passageiro: Passageiro,
    val valor: Double,
    val taxaEmbarque: Double,
    val descontoId: Long? = null,
    val isContact: Boolean = false,
    val comodoRelacionado: Long? = null,
    /** Capacidade física do camarote (no pivô); 1 nos filhos e em cômodos simples. */
    val comodosFilhos: Int = 1,
    /** Ocupantes efetivos do camarote (no pivô); 1 nos filhos e em cômodos simples. */
    val qtdComodosFilhos: Int = 1,
    /** Passageiro pediu o seguro da perna (`dataComodos[].seguro`). */
    val seguro: Boolean = false,
)
