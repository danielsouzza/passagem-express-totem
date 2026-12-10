package com.example.passagenexpress.core.data.remote.dto

import com.example.passagenexpress.core.data.remote.parse.IntBooleanSerializer
import com.example.passagenexpress.core.domain.model.Tema
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TemaDto(
    @Serializable(with = IntBooleanSerializer::class)
    @SerialName("is_super") val isSuper: Boolean = false,
    /** Taxa de conveniência do ônibus em % (ex.: 13.0 = 13%). Ausente em backend antigo. */
    @SerialName("taxa_conveniencia_onibus") val taxaConvenienciaOnibus: Double? = null,
)

fun TemaDto.toDomain(): Tema = Tema(isSuper = isSuper, taxaConvenienciaOnibus = taxaConvenienciaOnibus)
