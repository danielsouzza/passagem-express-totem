package com.example.passagenexpress.core.domain.model

/**
 * Meios de pagamento que o totem oferece ao cliente, escolhidos pelo operador em Configurações
 * separadamente para cada [Modalidade]. Pelo menos um fica sempre ligado por modalidade.
 */
enum class MetodoPagamento(val key: String) {
    Pix("pix"),
    Cartao("cartao"),
    ;

    companion object {
        val Todos: Set<MetodoPagamento> = entries.toSet()

        fun fromKey(key: String): MetodoPagamento? = entries.firstOrNull { it.key == key }

        /**
         * O que cada fluxo de venda sabe cobrar hoje: o barco aceita Pix e cartão (maquininha
         * Point Tap); o ônibus só gera Pix.
         */
        fun suportados(modalidade: Modalidade): Set<MetodoPagamento> = when (modalidade) {
            Modalidade.Hidroviario -> Todos
            Modalidade.Rodoviario -> setOf(Pix)
        }

        /**
         * Meios efetivamente oferecidos numa modalidade: o que o operador ligou ∩ o que o fluxo
         * suporta. Sem configuração (totens antigos) ou com interseção vazia, volta ao padrão —
         * todos os suportados —, então a venda nunca fica sem meio de pagamento.
         */
        fun efetivos(modalidade: Modalidade, configurados: Set<MetodoPagamento>?): Set<MetodoPagamento> {
            val suportados = suportados(modalidade)
            return configurados
                ?.filter { it in suportados }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: suportados
        }

        /**
         * Liga/desliga [metodo] em [atuais] para a [modalidade]. Ignora meios que a modalidade não
         * suporta e nunca desliga o último (ao menos um meio por modalidade).
         */
        fun alternar(
            modalidade: Modalidade,
            atuais: Set<MetodoPagamento>,
            metodo: MetodoPagamento,
        ): Set<MetodoPagamento> {
            if (metodo !in suportados(modalidade)) return atuais
            val novo = if (metodo in atuais) atuais - metodo else atuais + metodo
            return novo.ifEmpty { atuais }
        }
    }
}
