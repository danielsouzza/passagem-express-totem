package com.example.passagenexpress.core.domain.model

/** Espelha `api/empresa/tema`. */
data class Tema(
    /** Empresa/agência "super" usa meios de pagamento próprios — reflete em `venda_super`. */
    val isSuper: Boolean,
    /** Taxa de conveniência do ônibus em % (13.0 = 13%); null quando o backend não manda. */
    val taxaConvenienciaOnibus: Double? = null,
)
