package com.example.passagenexpress.feature.room

/** Veículo (tipo 6) não aparece como cômodo selecionável na grade de tipos. */
internal const val TIPO_ID_VEICULO = 6L

/** Camarote (tipo 4) é sempre individual e reservado no backend — nunca entra na auto-seleção. */
private const val TIPO_ID_CAMAROTE = 4L

/** Ordem de exibição dos cômodos: menor = primeiro. "Rede" sempre vem antes. */
internal fun sortKeyFor(name: String): Int = when {
    "rede" in name.lowercase() -> 0
    else -> 1
}

/**
 * Pré-seleção ao abrir a tela de cômodos no modo de tipos livres (sem mapa de assentos nem
 * camarote): já entra com 1 unidade do primeiro tipo disponível, na mesma ordem da grade
 * ([sortKeyFor]). Com um tipo só (ex.: só "Poltrona livre" ou só "Rede") é ele; com vários, o
 * primeiro da ordem — o cliente ajusta no stepper.
 *
 * Só vale para tipos livres, que não criam reserva no backend: poltrona marcada e camarote ficam
 * de fora (camarote é filtrado aqui; assento marcado nunca chega como bucket).
 *
 * @return mapa `tipoId → 1`, ou vazio se não houver tipo com vaga.
 */
internal fun autoSelecaoTiposLivres(tipos: List<TipoComodoBucket>): Map<Long, Int> {
    val primeiro = tipos
        .filter { it.tipo.id != TIPO_ID_VEICULO && it.tipo.id != TIPO_ID_CAMAROTE && it.livre.quantidade > 0 }
        .sortedBy { sortKeyFor(it.tipo.nome) }
        .firstOrNull()
        ?: return emptyMap()
    return mapOf(primeiro.tipo.id to 1)
}
