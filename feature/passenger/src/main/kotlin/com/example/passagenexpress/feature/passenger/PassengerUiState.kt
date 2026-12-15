package com.example.passagenexpress.feature.passenger

import com.example.passagenexpress.core.domain.model.Comodo
import com.example.passagenexpress.core.domain.model.SeguroOferta
import com.example.passagenexpress.core.domain.model.TipoDocumento
import com.example.passagenexpress.core.domain.model.TipoOcupante

data class PassengerUiState(
    val trechoId: Long = 0,
    /** Seguro oferecido na perna; null = sem a opção "Incluir seguro". */
    val seguro: SeguroOferta? = null,
    val valoresSeguroPorComodo: Map<Long, Double> = emptyMap(),
    /** Valor do titular de cada cômodo no trecho (base da tarifa por posição do camarote). */
    val valorTitularPorComodo: Map<Long, Double> = emptyMap(),
    val seguroSelecionado: Boolean = false,
    /** P5: o cliente já tocou em "Sim, incluir" ou "Não, obrigado" no card (dispensa o diálogo). */
    val seguroRespondido: Boolean = false,
    val seguroModalVisivel: Boolean = false,
    val forms: List<PassageiroForm> = emptyList(),
    val activeIndex: Int = 0,
    val keypadField: KeypadField? = null,
    /**
     * Passo atual do modal guiado do passageiro ativo (null = modal fechado, form inline visível).
     * Abre na entrada em [PassengerModalStep.Documento]; se o backend não achar o passageiro, avança
     * campo a campo (Nome → Telefone → Nascimento); se achar, fecha e mostra o form preenchido.
     */
    val modalStep: PassengerModalStep? = null,
    val cpfLookupInFlight: Boolean = false,
    /** Cadastro achado pelo documento, aguardando "É você?" (P1). */
    val lookupConfirm: LookupConfirm? = null,
    val submitting: Boolean = false,
    val erroGeral: String? = null,
    val completed: PassengerCompleted? = null,
) {
    val form: PassageiroForm? get() = forms.getOrNull(activeIndex)

    internal val passageirosDaCompra: List<PassageiroForm>
        get() = forms.filterIndexed { i, form ->
            !isExtraOccupant(i) || (!form.skipped && form.documentoDisplay.isNotBlank())
        }

    /**
     * Estimativa do seguro da compra, por ocupante (mesma base do backend): quem paga tarifa usa a
     * própria tarifa da posição; acompanhante gratuito usa o valor cheio do camarote.
     */
    internal val valorSeguro: Double
        get() = forms.indices.sumOf { i ->
            val f = forms[i]
            val naCompra = !isExtraOccupant(i) || (!f.skipped && f.documentoDisplay.isNotBlank())
            val valorCheio = valoresSeguroPorComodo[f.comodo.id]
            when {
                !naCompra || valorCheio == null -> 0.0
                seguro == null || posicaoNoComodo(i) == 1 -> valorCheio
                else -> precoOcupante(i).takeIf { it > 0.0 }?.let { seguro.valorPara(it) } ?: valorCheio
            }
        }

    /**
     * Ocupante "extra" (removível): é o 2º+ passageiro de um mesmo cômodo — só acontece em
     * camarote de capacidade > 1. Detectado por índice: existe um form anterior com o mesmo
     * `comodo.id`. Pivô e lugares avulsos (poltrona) nunca são extras.
     */
    fun isExtraOccupant(index: Int): Boolean {
        val f = forms.getOrNull(index) ?: return false
        return forms.take(index).any { it.comodo.id == f.comodo.id }
    }

    /**
     * Posição (1-based) do ocupante [index] no cômodo. Assentos ativos contam só os ativos antes
     * dele — é a posição que o `POST /api/pedidos` vai dar (itens do mesmo `comodo` na ordem);
     * assento removido mostra a posição que teria se fosse readicionado agora.
     */
    fun posicaoNoComodo(index: Int): Int {
        val f = forms.getOrNull(index) ?: return 1
        val anteriores = forms.take(index).count { it.comodo.id == f.comodo.id && !it.skipped }
        return anteriores + 1
    }

    fun tipoOcupante(index: Int): TipoOcupante {
        val f = forms.getOrNull(index) ?: return TipoOcupante.Titular
        return f.comodo.tipoOcupante(posicaoNoComodo(index))
    }

    /** Tarifa do ocupante [index] (sem taxa de embarque), pela posição no cômodo. */
    fun precoOcupante(index: Int): Double {
        val f = forms.getOrNull(index) ?: return 0.0
        return f.comodo.precoOcupante(posicaoNoComodo(index), valorTitularPorComodo[f.comodo.id] ?: 0.0)
    }

    /** Preenchido = tem os 4 campos (validação completa fica pro submit). */
    fun isFilled(form: PassageiroForm): Boolean =
        form.documentoDisplay.isNotBlank() && form.nome.isNotBlank() &&
            form.telefoneDisplay.isNotBlank() && form.nascimentoDisplay.isNotBlank()

    /**
     * Avança quando todo assento ATIVO (não removido) está preenchido. Assentos extras marcados
     * como "vou sozinho" (skipped) não contam.
     */
    val canFinish: Boolean
        get() = forms.none { !it.skipped && !isFilled(it) }
}

/**
 * Contato do pedido (nome/email/telefone) que vai pro body do `criarPedido`. Mantido como tipo
 * de saída pra Payment ler sem mudanças — agora derivado automaticamente do passageiro #1 no
 * submit (sem UI dedicada).
 */
data class ContatoForm(
    val nome: String = "",
    val email: String = "",
    val telefoneDisplay: String = "",
    val errors: ContatoFormErrors = ContatoFormErrors(),
) {
    fun isEmpty(): Boolean = nome.isBlank() && email.isBlank() && telefoneDisplay.isBlank()
}

data class ContatoFormErrors(
    val nome: String? = null,
    val email: String? = null,
    val telefone: String? = null,
) {
    fun isEmpty(): Boolean = nome == null && email == null && telefone == null
}

/**
 * Single passenger form. Strings carry the *display* (masked) value while the user types;
 * digit-only values are extracted at submit time. Errors map to field name → message.
 */
data class PassageiroForm(
    val comodo: Comodo,
    val tipoDocumento: TipoDocumento = TipoDocumento.CPF,
    val documentoDisplay: String = "",
    val nome: String = "",
    val telefoneDisplay: String = "",
    val nascimentoDisplay: String = "",
    val errors: PassageiroFormErrors = PassageiroFormErrors(),
    /** Ocupante extra marcado como "vou sozinho": mantido como placeholder, descartado no envio. */
    val skipped: Boolean = false,
    /** Passageiro quer o seguro da perna (`dataComodos[].seguro`). Só vale com [PassengerUiState.seguro]. */
    val seguro: Boolean = false,
)

data class PassageiroFormErrors(
    val documento: String? = null,
    val nome: String? = null,
    val telefone: String? = null,
    val nascimento: String? = null,
) {
    fun isEmpty(): Boolean =
        documento == null && nome == null && telefone == null && nascimento == null
}

/** Passos do modal guiado de captura do passageiro. */
enum class PassengerModalStep { Documento, Nome, Telefone, Nascimento }

/** Which field is bound to the keypad overlay. Nome usa o keypad alfanumérico; o resto, numérico. */
sealed interface KeypadField {
    data class Documento(val formIndex: Int) : KeypadField
    data class Telefone(val formIndex: Int) : KeypadField
    data class Nascimento(val formIndex: Int) : KeypadField
    data class Nome(val formIndex: Int) : KeypadField
}

/** Sale fully captured — payload handed to the next step (payment). */
data class PassengerCompleted(
    val trechoId: Long,
    val passageiros: List<PassageiroForm>,
    val contato: ContatoForm,
    /** Trecho JSON opaco (`TrechoNavPayload` serializado), pra ser repassado em Payment sem re-encodar. */
    val rawTrechoArg: String,
)

/**
 * Confirmação do cadastro achado pelo documento (LGPD): a tela mostra o [nome] e só
 * [documentoMascarado]/[telefoneMascarado]. Nome, telefone e nascimento só entram no formulário
 * se o cliente confirmar.
 */
data class LookupConfirm(
    val formIndex: Int,
    val nome: String,
    val documentoMascarado: String,
    val telefoneMascarado: String,
    val telefoneDisplay: String?,
    val nascimentoDisplay: String?,
    val fromModal: Boolean,
)
