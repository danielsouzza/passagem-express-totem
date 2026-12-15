package com.example.passagenexpress.core.domain.model

/** Cômodo individual (poltrona ou camarote numerado) — modo assigned-seat. */
data class Comodo(
    val id: Long,
    val numeracao: Int?,
    val nome: String?,
    /** Nome de exibição do cômodo (ex.: "P 1", "BANCO") — preferir sobre `nome`/`numeracao`. */
    val nomeComodo: String? = null,
    val linha: Int?,
    val coluna: Int?,
    val isOcupado: Boolean,
    val tipoComodidadeId: Long,
    val valor: Double?,
    /** Lotação normal (titular + acompanhantes). */
    val quantidade: Int = 1,
    /** Modalidade de cobrança do camarote. Backend antigo não manda: vale [CobrancaCamarote.Camarote]. */
    val cobranca: CobrancaCamarote = CobrancaCamarote.Camarote,
    /**
     * Máximo de ocupantes vendáveis no trecho (`quantidade` + excedentes ofertados). null = sem
     * limite informado (cômodo `sem_limite` ou backend antigo) — aí o totem vende até [quantidade].
     */
    val capacidade: Int? = null,
    /** Oferta de excedente no trecho; null quando o backend não manda. */
    val excedente: ExcedenteCamarote? = null,
    /** Tarifa por posição (`precos_ocupantes`); vazia no backend antigo (titular paga, resto 0). */
    val precosOcupantes: List<PrecoOcupante> = emptyList(),
) {
    /** Ocupantes que o totem oferece neste cômodo: até a capacidade, nunca menos que a lotação. */
    val ocupantesVendaveis: Int
        get() = maxOf(quantidade.coerceAtLeast(1), capacidade ?: 0)

    /**
     * Tarifa do ocupante na [posicao] (1 = titular). Usa `precos_ocupantes` quando o backend manda;
     * além da tabela (cômodo sem limite) vale 0 em Por Camarote e o valor do titular em Por
     * Passageiro. Sem tabela (backend antigo) o titular paga [valorTitular] e os demais 0.
     */
    fun precoOcupante(posicao: Int, valorTitular: Double): Double {
        if (posicao <= 1) {
            return precosOcupantes.firstOrNull { it.ocupante == 1 }?.valor ?: valorTitular
        }
        precosOcupantes.firstOrNull { it.ocupante == posicao }?.let { return it.valor }
        if (precosOcupantes.isEmpty()) return 0.0
        return when (cobranca) {
            CobrancaCamarote.Passageiro -> precosOcupantes.firstOrNull { it.ocupante == 1 }?.valor ?: valorTitular
            CobrancaCamarote.Camarote -> 0.0
        }
    }

    /** Tipo do ocupante na [posicao] (1 = titular): da tabela, ou derivado da [quantidade]. */
    fun tipoOcupante(posicao: Int): TipoOcupante =
        precosOcupantes.firstOrNull { it.ocupante == posicao }?.tipo
            ?: when {
                posicao <= 1 -> TipoOcupante.Titular
                posicao <= quantidade -> TipoOcupante.Acompanhante
                else -> TipoOcupante.Excedente
            }
}

enum class CobrancaCamarote {
    /** Titular paga o camarote; acompanhantes não pagam (padrão/legado). */
    Camarote,

    /** Cada posição tem tarifa própria. */
    Passageiro;

    companion object {
        fun from(raw: String?): CobrancaCamarote =
            if (raw.equals("passageiro", ignoreCase = true)) Passageiro else Camarote
    }
}

enum class TipoOcupante {
    Titular, Acompanhante, Excedente;

    companion object {
        fun from(raw: String?): TipoOcupante? = when (raw?.lowercase()) {
            "titular" -> Titular
            "acompanhante" -> Acompanhante
            "excedente" -> Excedente
            else -> null
        }
    }
}

/** Linha de `precos_ocupantes`: [ocupante] é 1-based (1 = titular). */
data class PrecoOcupante(
    val ocupante: Int,
    val tipo: TipoOcupante,
    val valor: Double,
)

/** Excedente ofertado no trecho: só vale com [aceita] e [valor] != null. */
data class ExcedenteCamarote(
    val aceita: Boolean,
    val max: Int,
    val valor: Double?,
) {
    val ofertado: Boolean get() = aceita && valor != null && max > 0
}

/**
 * Posição (1-based) de cada entrada dentro do próprio cômodo, na ordem da lista — a mesma regra do
 * `POST /api/pedidos`: itens repetidos com o mesmo `comodo`, o 1º é o titular.
 */
fun List<Comodo>.posicoesNoComodo(): List<Int> {
    val contagem = mutableMapOf<Long, Int>()
    return map { c ->
        val pos = (contagem[c.id] ?: 0) + 1
        contagem[c.id] = pos
        pos
    }
}

/** Bucket de cômodos livres por tipo — modo free-seating. */
data class ComodoLivre(
    val tipoComodidadeId: Long,
    val quantidade: Int,
)
