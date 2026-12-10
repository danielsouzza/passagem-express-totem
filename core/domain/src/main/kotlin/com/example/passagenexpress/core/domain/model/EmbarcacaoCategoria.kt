package com.example.passagenexpress.core.domain.model

/**
 * Categoria da embarcação, deduzida do nome/tipo que vem do backend. Fonte única do rótulo exibido
 * nas telas de viagem e de cômodos (antes duplicado em cada tela).
 *
 * [rotulo] é o texto curto em caixa alta mostrado no card ("FERRY BOAT", no singular e separado).
 */
enum class EmbarcacaoCategoria(val rotulo: String) {
    FerryBoat("FERRY BOAT"),
    Lancha("LANCHA"),
    Catamara("CATAMARÃ"),
    Navio("NAVIO"),
    ;

    companion object {
        /** Categoria a partir do nome/tipo da embarcação; sem pista conhecida = ferry boat. */
        fun deNome(embarcacao: String): EmbarcacaoCategoria {
            val lower = embarcacao.lowercase()
            return when {
                "lancha" in lower -> Lancha
                "catamarã" in lower || "catamara" in lower || "catamaran" in lower -> Catamara
                "navio" in lower -> Navio
                else -> FerryBoat
            }
        }
    }
}
