package com.example.passagenexpress.feature.passenger

import com.example.passagenexpress.core.domain.validation.TelefoneBr
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.SeguroOferta
import com.example.passagenexpress.core.domain.model.TipoDocumento
import com.example.passagenexpress.core.domain.model.posicoesNoComodo
import com.example.passagenexpress.core.domain.model.precoDoComodo
import com.example.passagenexpress.core.domain.usecase.BuscarPassageiroUseCase
import com.example.passagenexpress.core.domain.validation.DadoMascarado
import com.example.passagenexpress.core.domain.validation.NomePassageiro
import com.example.passagenexpress.feature.passenger.format.DocumentoMask
import com.example.passagenexpress.feature.passenger.format.PhoneMask
import com.example.passagenexpress.feature.passenger.format.BirthdateMask
import com.example.passagenexpress.feature.passenger.format.parseBirthdate
import com.example.passagenexpress.feature.passenger.navigation.decodeInicioVendaArg
import com.example.passagenexpress.feature.passenger.navigation.decodeTrechoDaVenda
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PassengerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val buscarPassageiro: BuscarPassageiroUseCase,
) : ViewModel() {

    private val inicioVenda = decodeInicioVendaArg(
        savedStateHandle.get<String>(ARG_INICIO_VENDA).orEmpty()
    ).toDomain()

    /** Argumento do trecho, repassado à etapa de pagamento. */
    private val rawTrechoArg: String = savedStateHandle.get<String>(ARG_TRECHO).orEmpty()

    private val _uiState = MutableStateFlow(
        run {
            // Lugares de excedente (além da lotação normal) começam removidos: o cliente adiciona
            // se quiser, até a capacidade do camarote no trecho.
            val posicoes = inicioVenda.comodos.posicoesNoComodo()
            val forms = inicioVenda.comodos.mapIndexed { i, comodo ->
                PassageiroForm(comodo = comodo, skipped = posicoes[i] > comodo.quantidade.coerceAtLeast(1))
            }
            PassengerUiState(
                trechoId = inicioVenda.trechoId,
                seguro = inicioVenda.seguro,
                valoresSeguroPorComodo = calcularValoresSeguro(),
                valorTitularPorComodo = calcularValorTitular(),
                forms = forms,
                // Ao entrar, já abre o modal guiado no passo do documento, com o teclado pronto.
                modalStep = if (forms.isEmpty()) null else PassengerModalStep.Documento,
                keypadField = if (forms.isEmpty()) null else KeypadField.Documento(0),
            )
        }
    )
    val uiState: StateFlow<PassengerUiState> = _uiState.asStateFlow()

    private fun calcularValoresSeguro(): Map<Long, Double> {
        val oferta = inicioVenda.seguro ?: return emptyMap()
        val trecho = decodeTrechoDaVenda(rawTrechoArg)
        return inicioVenda.comodos
            .filter { SeguroOferta.itemPodeContratar(it.tipoComodidadeId) }
            .associate { comodo ->
                comodo.id to oferta.valorPara(trecho.precoDoComodo(comodo.valor, comodo.tipoComodidadeId))
            }
            .filterValues { it > 0.0 }
    }

    private fun calcularValorTitular(): Map<Long, Double> {
        val trecho = runCatching { decodeTrechoDaVenda(rawTrechoArg) }.getOrNull() ?: return emptyMap()
        return inicioVenda.comodos.associate { it.id to trecho.precoDoComodo(it.valor, it.tipoComodidadeId) }
    }

    /** Reabre o modal guiado (a partir do documento) do passageiro ativo — ex.: tocar no campo doc. */
    fun onOpenDocModal() = _uiState.update {
        it.copy(modalStep = PassengerModalStep.Documento, keypadField = KeypadField.Documento(it.activeIndex))
    }

    fun onCloseModal() = _uiState.update { it.copy(modalStep = null, keypadField = null, lookupConfirm = null) }

    /**
     * "Próximo/Concluir" do modal. Valida o campo do passo atual; se ok avança:
     * Documento → dispara a busca no backend (o resultado decide: achou = fecha e preenche o form;
     * não achou = segue para Nome); Nome → Telefone → Nascimento → fecha o modal.
     */
    fun onModalNext() {
        val state = _uiState.value
        val step = state.modalStep ?: return
        val idx = state.activeIndex
        val form = state.forms.getOrNull(idx) ?: return
        when (step) {
            PassengerModalStep.Documento -> {
                // Toque duplo em "Próximo" com a busca em voo dispararia duas buscas/dois "É você?".
                if (state.cpfLookupInFlight) return
                val rawDoc = DocumentoMask.digitsOnly(form.documentoDisplay, form.tipoDocumento)
                if (!DocumentoMask.isValid(rawDoc, form.tipoDocumento)) {
                    setActiveError { it.copy(documento = if (rawDoc.isEmpty()) ERROR_DOC_REQUIRED else ERROR_DOC_INVALID) }
                    return
                }
                lookupPassageiro(idx, form.tipoDocumento, rawDoc, fromModal = true)
            }
            PassengerModalStep.Nome -> {
                val nomeErro = nomeError(form.nome)
                if (nomeErro != null) {
                    setActiveError { it.copy(nome = nomeErro) }
                    return
                }
                goToStep(PassengerModalStep.Telefone, idx)
            }
            PassengerModalStep.Telefone -> {
                val phone = PhoneMask.digitsOnly(form.telefoneDisplay)
                if (!TelefoneBr.valido(phone)) {
                    setActiveError { it.copy(telefone = if (phone.isEmpty()) ERROR_PHONE_REQUIRED else ERROR_PHONE_INVALID) }
                    return
                }
                goToStep(PassengerModalStep.Nascimento, idx)
            }
            PassengerModalStep.Nascimento -> {
                val dateDigits = BirthdateMask.digitsOnly(form.nascimentoDisplay)
                if (dateDigits.isEmpty() || parseBirthdate(form.nascimentoDisplay) == null) {
                    setActiveError { it.copy(nascimento = if (dateDigits.isEmpty()) ERROR_BIRTH_REQUIRED else ERROR_BIRTH_INVALID) }
                    return
                }
                // Fecha o modal e mantém o passageiro ativo com o formulário inline preenchido,
                // pra revisão/edição. O avanço pro próximo é explícito (botão "Próximo passageiro").
                _uiState.update { it.copy(modalStep = null, keypadField = null) }
            }
        }
    }

    private fun goToStep(step: PassengerModalStep, idx: Int) = _uiState.update {
        it.copy(modalStep = step, keypadField = keypadFieldFor(step, idx))
    }

    private fun keypadFieldFor(step: PassengerModalStep, idx: Int): KeypadField = when (step) {
        PassengerModalStep.Documento -> KeypadField.Documento(idx)
        PassengerModalStep.Nome -> KeypadField.Nome(idx)
        PassengerModalStep.Telefone -> KeypadField.Telefone(idx)
        PassengerModalStep.Nascimento -> KeypadField.Nascimento(idx)
    }

    private fun setActiveError(transform: (PassageiroFormErrors) -> PassageiroFormErrors) =
        updateActiveForm { it.copy(errors = transform(it.errors)) }

    fun onChangeTipoDocumento(tipo: TipoDocumento) = updateActiveForm {
        it.copy(tipoDocumento = tipo, documentoDisplay = "", errors = it.errors.copy(documento = null))
    }

    fun onSelecionarSeguro(selecionado: Boolean) = _uiState.update {
        it.copy(seguroSelecionado = selecionado, seguroRespondido = true)
    }

    fun onResponderSeguro(incluir: Boolean) {
        if (_uiState.value.seguroModalVisivel) onSubmit(respostaSeguro = incluir)
    }

    fun onFecharSeguro() = _uiState.update { it.copy(seguroModalVisivel = false) }

    fun onChangeNome(value: String) = updateActiveForm {
        it.copy(nome = value, errors = it.errors.copy(nome = null))
    }

    /**
     * Ativa/expande o assento [index]. Se o documento está vazio, abre o modal guiado; se já tem
     * dados, mostra o formulário inline preenchido (para edição campo a campo).
     */
    fun onEditPassenger(index: Int) {
        if (index !in _uiState.value.forms.indices) return
        _uiState.update { it.activateAt(index) }
    }

    private fun PassengerUiState.activateAt(index: Int): PassengerUiState {
        val docEmpty = forms.getOrNull(index)?.documentoDisplay.isNullOrEmpty()
        return copy(
            activeIndex = index,
            modalStep = if (docEmpty) PassengerModalStep.Documento else null,
            keypadField = if (docEmpty) KeypadField.Documento(index) else null,
        )
    }

    /**
     * "Próximo passageiro" / "Avançar" (rodapé). Valida o assento ativo e ativa o próximo assento
     * não removido; se for o último, envia. Ocupante extra vazio é marcado "vou sozinho" e o fluxo
     * segue. Coexiste com os botões "Preencher dados" dos cards.
     */
    fun onAdvance() {
        val state = _uiState.value
        if (state.submitting || state.seguroModalVisivel) return
        val idx = state.activeIndex
        val form = state.forms.getOrNull(idx) ?: return onSubmit()
        // Extra deixado em branco: marca como "vou sozinho" e segue.
        if (state.isExtraOccupant(idx) && form.documentoDisplay.isBlank()) {
            setSkipped(idx, true)
            advanceFrom(idx)
            return
        }
        val validated = validate(form)
        if (!validated.errors.isEmpty()) {
            updateActiveForm { validated }
            return
        }
        _uiState.update { it.copy(forms = it.forms.setAt(idx, validated)) }
        advanceFrom(idx)
    }

    /** Ativa o próximo assento não removido após [idx]; se não houver, envia. */
    private fun advanceFrom(idx: Int) {
        val next = _uiState.value.forms.indices.firstOrNull { it > idx && !_uiState.value.forms[it].skipped }
        if (next != null) {
            _uiState.update { it.activateAt(next) }
        } else {
            onSubmit()
        }
    }

    private fun <T> List<T>.setAt(index: Int, value: T): List<T> =
        mapIndexed { i, item -> if (i == index) value else item }

    /**
     * Marca um ocupante extra como "vou sozinho" — NÃO deleta o assento; vira um placeholder
     * "removido" com opção de readicionar. Só extras podem ser removidos.
     */
    fun onRemovePassenger(index: Int) = setSkipped(index, true)

    /** Remove o ocupante extra aberto no modal (botão "Vou sozinho" dentro do modal) e fecha. */
    fun onRemoveActiveOccupant() {
        val idx = _uiState.value.activeIndex
        if (!_uiState.value.isExtraOccupant(idx)) return
        setSkipped(idx, true)
        _uiState.update { it.copy(modalStep = null, keypadField = null) }
    }

    /** Readiciona um ocupante extra antes removido (botão "Adicionar"). */
    fun onRestoreOccupant(index: Int) = setSkipped(index, false)

    private fun setSkipped(index: Int, skipped: Boolean) {
        if (!_uiState.value.isExtraOccupant(index)) return
        _uiState.update { state ->
            state.copy(forms = state.forms.mapIndexed { i, f -> if (i == index) f.copy(skipped = skipped) else f })
        }
    }

    fun onOpenKeypad(field: KeypadField) {
        _uiState.update { it.copy(keypadField = field) }
    }

    fun onCloseKeypad() {
        _uiState.update { it.copy(keypadField = null) }
    }

    fun onKeypadDigit(digit: Char) {
        val field = _uiState.value.keypadField ?: return
        if (field is KeypadField.Nome) return // teclado numérico não escreve em Nome
        // RG aceita 'X' (tecla extra do teclado numérico); demais campos só dígitos.
        val okDoc = field is KeypadField.Documento &&
            _uiState.value.forms.getOrNull(field.formIndex)?.let { DocumentoMask.aceita(digit, it.tipoDocumento) } == true
        if (!digit.isDigit() && !okDoc) return
        applyKeypadEdit(field) { current -> current + digit }
    }

    /** Single-char input vindo do teclado alfanumérico (Nome). */
    fun onKeypadChar(char: Char) {
        val field = _uiState.value.keypadField ?: return
        if (field is KeypadField.Documento) {
            // Passaporte usa o teclado alfanumérico: letras/números, normalizados no mask.
            val tipo = _uiState.value.forms.getOrNull(field.formIndex)?.tipoDocumento ?: return
            if (!DocumentoMask.aceita(char, tipo)) return
            applyKeypadEdit(field) { current -> current + char }
            return
        }
        if (field !is KeypadField.Nome) return
        // Bloqueia acima do máximo (NomePassageiro.MAX_CARACTERES) e caracteres que não entram em nome.
        applyKeypadEdit(field) { current -> if (NomePassageiro.podeDigitar(current, char)) current + char else current }
    }

    fun onKeypadBackspace() {
        val field = _uiState.value.keypadField ?: return
        applyKeypadEdit(field) { current -> current.dropLast(1) }
    }

    /**
     * On keypad close for a Documento field, dispara o lookup `/api/filtros/get-passageiro?tipo&doc`.
     * O backend espera o documento sem máscara (dígitos puros) e o id do tipo (`TipoDocumento.id`).
     * Só dispara quando o documento estiver com tamanho válido para o tipo escolhido — evita ruído
     * de chamadas pra strings incompletas.
     */
    fun onKeypadDone() {
        val field = _uiState.value.keypadField
        _uiState.update { it.copy(keypadField = null) }
        if (field is KeypadField.Documento) {
            val form = _uiState.value.forms.getOrNull(field.formIndex) ?: return
            val rawDoc = DocumentoMask.digitsOnly(form.documentoDisplay, form.tipoDocumento)
            if (DocumentoMask.isValid(rawDoc, form.tipoDocumento)) {
                lookupPassageiro(field.formIndex, form.tipoDocumento, rawDoc)
            }
        }
    }

    private fun onSubmit(respostaSeguro: Boolean? = null) {
        val current = _uiState.value
        if (current.submitting) return
        val validatedForms = current.passageirosDaCompra.map(::validate)
        val hasFormErrors = validatedForms.any { !it.errors.isEmpty() }
        if (hasFormErrors) {
            val firstBadIdx = validatedForms.indexOfFirst { !it.errors.isEmpty() }.coerceAtLeast(0)
            _uiState.update {
                it.copy(
                    forms = validatedForms,
                    activeIndex = firstBadIdx,
                    // Editor é o modal: reabre no passageiro com erro pra correção.
                    modalStep = PassengerModalStep.Documento,
                    keypadField = KeypadField.Documento(firstBadIdx),
                    erroGeral = null,
                    seguroModalVisivel = false,
                )
            }
            return
        }
        // P5: o diálogo só aparece como rede de segurança se o cliente não respondeu no card.
        if (current.valorSeguro > 0.0 && !current.seguroSelecionado && !current.seguroRespondido && respostaSeguro == null) {
            _uiState.update { it.copy(seguroModalVisivel = true, modalStep = null, keypadField = null) }
            return
        }
        val incluirSeguro = current.valorSeguro > 0.0 && (respostaSeguro ?: current.seguroSelecionado)
        val passageiros = validatedForms.map { form ->
            form.copy(seguro = incluirSeguro && form.comodo.id in current.valoresSeguroPorComodo)
        }
        val derivedContato = deriveContato(passageiros.firstOrNull())
        _uiState.update {
            it.copy(
                seguroSelecionado = incluirSeguro,
                seguroModalVisivel = false,
                erroGeral = null,
                submitting = true,
                completed = PassengerCompleted(
                    trechoId = inicioVenda.trechoId,
                    passageiros = passageiros,
                    contato = derivedContato,
                    rawTrechoArg = rawTrechoArg,
                ),
            )
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(erroGeral = null) }
    }

    /**
     * Consome o evento one-shot de "passageiros concluídos" depois que a tela já navegou pra
     * Payment. Sem isso, o StateFlow re-emite `completed` quando o usuário volta pra cá e o
     * LaunchedEffect re-dispara a navegação, re-avançando sozinho. `submitting` volta a false
     * pra que o botão "Avançar" continue funcional ao voltar.
     */
    fun onCompletedHandled() = _uiState.update { it.copy(completed = null, submitting = false) }

    /**
     * Contato do pedido é derivado do passageiro #1 (paridade simplificada com `home.vue` —
     * web tem um bloco "Dados para Contato" dedicado, mas o totem coleta menos campos).
     * Email vai vazio; `PaymentViewModel.buildNovoPedido` já mapeia blank → null.
     */
    private fun deriveContato(first: PassageiroForm?): ContatoForm {
        if (first == null) return ContatoForm()
        return ContatoForm(
            nome = first.nome,
            email = "",
            telefoneDisplay = first.telefoneDisplay,
        )
    }

    private fun lookupPassageiro(
        formIndex: Int,
        tipo: TipoDocumento,
        rawDoc: String,
        fromModal: Boolean = false,
    ) {
        _uiState.update { it.copy(cpfLookupInFlight = true) }
        viewModelScope.launch {
            val result = buscarPassageiro(tipo, rawDoc)
            _uiState.update { state ->
                val passageiro = (result as? AppResult.Success)?.value?.takeIf { it.nome.isNotBlank() }
                if (passageiro == null) {
                    // Não achou: no modal, segue guiando campo a campo (próximo = Nome).
                    if (fromModal && state.modalStep == PassengerModalStep.Documento) {
                        state.copy(
                            cpfLookupInFlight = false,
                            modalStep = PassengerModalStep.Nome,
                            keypadField = KeypadField.Nome(formIndex),
                        )
                    } else {
                        state.copy(cpfLookupInFlight = false)
                    }
                } else {
                    // Achou: não preenche nada ainda (LGPD). Mostra "É você?" com o nome e com
                    // documento/telefone mascarados; só preenche se o cliente confirmar.
                    state.copy(
                        cpfLookupInFlight = false,
                        lookupConfirm = LookupConfirm(
                            formIndex = formIndex,
                            nome = NomePassageiro.normalizar(passageiro.nome),
                            documentoMascarado = DadoMascarado.documento(rawDoc),
                            telefoneMascarado = DadoMascarado.telefone(passageiro.telefone),
                            telefoneDisplay = passageiro.telefone
                                .takeIf { PhoneMask.digitsOnly(it).length in 10..11 }
                                ?.let { PhoneMask.applyMask(it) },
                            nascimentoDisplay = passageiro.dataNascimento?.let { BirthdateMask.format(it) },
                            fromModal = fromModal,
                        ),
                    )
                }
            }
        }
    }

    /** Resposta do "É você?". Sim: preenche nome, telefone e nascimento do cadastro. Não: segue guiando pelo nome. */
    fun onConfirmarLookup(confirmado: Boolean) {
        _uiState.update { state ->
            val confirm = state.lookupConfirm ?: return@update state
            val formIndex = confirm.formIndex
            val semConfirm = state.copy(lookupConfirm = null)
            if (formIndex !in state.forms.indices) return@update semConfirm
            if (!confirmado) {
                return@update if (confirm.fromModal && state.modalStep == PassengerModalStep.Documento) {
                    semConfirm.copy(
                        modalStep = PassengerModalStep.Nome,
                        keypadField = KeypadField.Nome(formIndex),
                    )
                } else {
                    semConfirm
                }
            }
            val forms = state.forms.mapIndexed { i, f ->
                if (i != formIndex) f else f.copy(
                    nome = confirm.nome,
                    telefoneDisplay = confirm.telefoneDisplay ?: f.telefoneDisplay,
                    nascimentoDisplay = confirm.nascimentoDisplay ?: f.nascimentoDisplay,
                    errors = f.errors.copy(
                        nome = null,
                        telefone = if (confirm.telefoneDisplay != null) null else f.errors.telefone,
                        nascimento = if (confirm.nascimentoDisplay != null) null else f.errors.nascimento,
                    ),
                )
            }
            val filled = semConfirm.copy(forms = forms)
            if (!confirm.fromModal) return@update filled
            // Segue o modal a partir do primeiro campo que falta. Se o nome do cadastro for
            // inválido (ex.: sem sobrenome — o backend recusa), volta pro passo do nome com o erro.
            val f = forms[formIndex]
            val nomeErro = nomeError(f.nome)
            val phone = PhoneMask.digitsOnly(f.telefoneDisplay)
            val falta = when {
                nomeErro != null -> PassengerModalStep.Nome
                phone.length !in 10..11 -> PassengerModalStep.Telefone
                parseBirthdate(f.nascimentoDisplay) == null -> PassengerModalStep.Nascimento
                else -> null
            }
            when {
                falta == null -> filled.copy(modalStep = null, keypadField = null)
                falta == PassengerModalStep.Nome -> filled.copy(
                    forms = forms.mapIndexed { i, ff ->
                        if (i == formIndex) ff.copy(errors = ff.errors.copy(nome = nomeErro)) else ff
                    },
                    modalStep = falta,
                    keypadField = keypadFieldFor(falta, formIndex),
                )
                else -> filled.copy(modalStep = falta, keypadField = keypadFieldFor(falta, formIndex))
            }
        }
    }

    private fun applyKeypadEdit(field: KeypadField, transform: (String) -> String) {
        _uiState.update { state ->
            val formIndex = passageiroFieldIndex(field)
            val forms = state.forms.toMutableList()
            val form = forms.getOrNull(formIndex) ?: return@update state
            val updated = when (field) {
                is KeypadField.Documento -> {
                    val digits = transform(DocumentoMask.digitsOnly(form.documentoDisplay, form.tipoDocumento))
                    form.copy(
                        documentoDisplay = DocumentoMask.applyMask(digits, form.tipoDocumento),
                        errors = form.errors.copy(documento = null),
                    )
                }
                is KeypadField.Telefone -> {
                    val digits = transform(PhoneMask.digitsOnly(form.telefoneDisplay))
                    form.copy(
                        telefoneDisplay = PhoneMask.applyMask(digits),
                        errors = form.errors.copy(telefone = null),
                    )
                }
                is KeypadField.Nascimento -> {
                    val digits = transform(BirthdateMask.digitsOnly(form.nascimentoDisplay))
                    form.copy(
                        nascimentoDisplay = BirthdateMask.applyMask(digits),
                        errors = form.errors.copy(nascimento = null),
                    )
                }
                is KeypadField.Nome -> {
                    form.copy(
                        nome = transform(form.nome),
                        errors = form.errors.copy(nome = null),
                    )
                }
            }
            forms[formIndex] = updated
            state.copy(forms = forms)
        }
    }

    private fun passageiroFieldIndex(field: KeypadField): Int = when (field) {
        is KeypadField.Documento -> field.formIndex
        is KeypadField.Telefone -> field.formIndex
        is KeypadField.Nascimento -> field.formIndex
        is KeypadField.Nome -> field.formIndex
    }

    private fun updateActiveForm(transform: (PassageiroForm) -> PassageiroForm) {
        val idx = _uiState.value.activeIndex
        _uiState.update { state ->
            state.copy(
                forms = state.forms.mapIndexed { i, f -> if (i == idx) transform(f) else f },
            )
        }
    }

    private fun validate(form: PassageiroForm): PassageiroForm {
        val docDigits = DocumentoMask.digitsOnly(form.documentoDisplay, form.tipoDocumento)
        val phoneDigits = PhoneMask.digitsOnly(form.telefoneDisplay)
        val dateDigits = BirthdateMask.digitsOnly(form.nascimentoDisplay)
        val parsedDate = parseBirthdate(form.nascimentoDisplay)

        val docError = when {
            docDigits.isEmpty() -> ERROR_DOC_REQUIRED
            !DocumentoMask.isValid(docDigits, form.tipoDocumento) -> ERROR_DOC_INVALID
            else -> null
        }
        val nomeError = nomeError(form.nome)
        val phoneError = when {
            phoneDigits.isEmpty() -> ERROR_PHONE_REQUIRED
            !TelefoneBr.valido(phoneDigits) -> ERROR_PHONE_INVALID
            else -> null
        }
        val dateError = when {
            dateDigits.isEmpty() -> ERROR_BIRTH_REQUIRED
            parsedDate == null -> ERROR_BIRTH_INVALID
            else -> null
        }
        return form.copy(
            errors = PassageiroFormErrors(
                documento = docError,
                nome = nomeError,
                telefone = phoneError,
                nascimento = dateError,
            ),
        )
    }

    /** Regra única de nome (core/domain) mapeada para os códigos de erro da tela. */
    private fun nomeError(nome: String): String? = when (NomePassageiro.validar(nome)) {
        null -> null
        NomePassageiro.Erro.Obrigatorio -> ERROR_NAME_REQUIRED
        NomePassageiro.Erro.Invalido -> ERROR_NAME_INVALID
        NomePassageiro.Erro.Longo -> ERROR_NAME_TOO_LONG
    }

    companion object {
        const val ARG_TRECHO = "trechoJson"
        const val ARG_INICIO_VENDA = "inicioVendaJson"

        const val ERROR_DOC_REQUIRED = "doc_required"
        const val ERROR_DOC_INVALID = "doc_invalid"
        const val ERROR_NAME_REQUIRED = "name_required"
        const val ERROR_NAME_INVALID = "name_invalid"
        const val ERROR_NAME_TOO_LONG = "name_too_long"
        const val ERROR_PHONE_REQUIRED = "phone_required"
        const val ERROR_PHONE_INVALID = "phone_invalid"
        const val ERROR_BIRTH_REQUIRED = "birth_required"
        const val ERROR_BIRTH_INVALID = "birth_invalid"
    }
}
