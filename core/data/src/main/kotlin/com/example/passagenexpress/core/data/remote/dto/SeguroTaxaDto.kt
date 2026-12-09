package com.example.passagenexpress.core.data.remote.dto

import com.example.passagenexpress.core.data.remote.parse.parseDecimal
import com.example.passagenexpress.core.domain.model.SeguroOferta
import com.example.passagenexpress.core.domain.model.TaxaServico
import kotlinx.serialization.Serializable

/** `Seguro::paraVenda()` do backend: `valor` (fixo) ou `percentual`, nunca os dois. */
@Serializable
data class SeguroOfertaDto(
    val id: Long = 0L,
    val valor: String? = null,
    val percentual: String? = null,
    val descricao: String? = null,
)

fun SeguroOfertaDto.toDomain(): SeguroOferta = SeguroOferta(
    id = id,
    valor = valor?.takeIf { it.isNotBlank() }?.parseDecimal(),
    percentual = percentual?.takeIf { it.isNotBlank() }?.parseDecimal(),
    descricao = descricao.orEmpty(),
)

/** `TaxaServicoEmpresa::paraVenda()`: `tipo` = "percentual" | "fixo". */
@Serializable
data class TaxaServicoDto(
    val id: Long = 0L,
    val nome: String? = null,
    val tipo: String? = null,
    val valor: String? = null,
)

fun TaxaServicoDto.toDomain(): TaxaServico = TaxaServico(
    id = id,
    nome = nome.orEmpty(),
    percentual = tipo.equals("percentual", ignoreCase = true),
    valor = valor.parseDecimal(),
)
