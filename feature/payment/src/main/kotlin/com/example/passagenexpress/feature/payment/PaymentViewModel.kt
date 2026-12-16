package com.example.passagenexpress.feature.payment

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.passagenexpress.core.common.coroutine.AppScope
import com.example.passagenexpress.core.common.result.AppError
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.common.result.UserMessage
import com.example.passagenexpress.core.domain.model.ItemPedido
import com.example.passagenexpress.core.domain.model.NovaPointTapOrder
import com.example.passagenexpress.core.domain.model.Pedido
import com.example.passagenexpress.core.domain.model.PedidoStatus
import com.example.passagenexpress.core.domain.model.PointTapPaymentType
import com.example.passagenexpress.core.domain.model.PointTapStatus
import com.example.passagenexpress.core.domain.repository.NovoPedido
import com.example.passagenexpress.core.domain.usecase.CancelarPointTapOrderUseCase
import com.example.passagenexpress.core.domain.usecase.CriarPedidoUseCase
import com.example.passagenexpress.core.domain.usecase.PedidosEmAberto
import com.example.passagenexpress.core.domain.usecase.CriarPointTapOrderUseCase
import com.example.passagenexpress.core.domain.usecase.FalhaMaquininha
import com.example.passagenexpress.core.domain.usecase.ImprimirComprovantePendenciaUseCase
import com.example.passagenexpress.core.domain.usecase.GerarPagamentoPixUseCase
import com.example.passagenexpress.core.domain.usecase.ObterPointTapStatusUseCase
import com.example.passagenexpress.core.domain.usecase.ObterStatusPedidoUseCase
import com.example.passagenexpress.core.domain.usecase.ObservarTotemConfigUseCase
import com.example.passagenexpress.core.domain.usecase.VerificarTerminalPointLivreUseCase
import com.example.passagenexpress.core.domain.model.MetodoPagamento
import com.example.passagenexpress.core.domain.model.Modalidade
import com.example.passagenexpress.core.domain.model.TipoDocumento
import com.example.passagenexpress.core.domain.model.descontoCobreTipo
import com.example.passagenexpress.core.domain.validation.Cpf
import com.example.passagenexpress.core.domain.validation.NomePassageiro
import com.example.passagenexpress.core.domain.model.valoresOcupantes
import com.example.passagenexpress.feature.passenger.format.DocumentoMask
import com.example.passagenexpress.feature.passenger.format.PhoneMask
import com.example.passagenexpress.feature.passenger.navigation.decodeTrechoDaVenda
import com.example.passagenexpress.feature.payment.navigation.decodeSaleArg
import com.example.passagenexpress.feature.payment.navigation.toPassageiroDomain
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import com.example.passagenexpress.core.domain.model.SeguroOferta
import kotlin.math.roundToLong

@HiltViewModel
class PaymentViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val criarPedido: CriarPedidoUseCase,
    private val gerarPagamentoPix: GerarPagamentoPixUseCase,
    private val obterStatusPedido: ObterStatusPedidoUseCase,
    private val criarPointTapOrder: CriarPointTapOrderUseCase,
    private val obterPointTapStatus: ObterPointTapStatusUseCase,
    private val cancelarPointTapOrder: CancelarPointTapOrderUseCase,
    private val observarTotemConfig: ObservarTotemConfigUseCase,
    private val verificarTerminalPointLivre: VerificarTerminalPointLivreUseCase,
    private val pedidosEmAberto: PedidosEmAberto,
    private val imprimirComprovantePendencia: ImprimirComprovantePendenciaUseCase,
) : ViewModel() {

    private val trecho = decodeTrechoDaVenda(
        savedStateHandle.get<String>(ARG_TRECHO).orEmpty()
    )

    private val sale = decodeSaleArg(
        savedStateHandle.get<String>(ARG_SALE).orEmpty()
    )
    private val passageiros = sale.passageiros
    private val contatoSnapshot = sale.contato

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<PaymentUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var pollingJob: Job? = null
    private var cardPollingJob: Job? = null
    private var cardTimerJob: Job? = null
    /** Envio/cancelamento da cobrança na maquininha em andamento (evita disparo duplo). */
    private var cardEnvioJob: Job? = null
    /**
     * Vezes seguidas em que a maquininha seguiu presa (ocupada com outra cobrança / "Já cancelei"
     * sem confirmar). Em [FalhaMaquininha.MAX_TENTATIVAS_MAQUININHA_PRESA] vira atendimento pendente.
     */
    private var tentativasMaquininhaPresa = 0

    init {
        carregarMetodosPagamento()
        startCriarPedido()
        acompanharPedidoEmAberto()
    }

    /**
     * Pedido criado e não pago fica registrado para ser cancelado no backend se o totem voltar ao
     * início (Cancelar, inatividade, Pix expirado). Pagou → sai do registro.
     */
    private fun acompanharPedidoEmAberto() {
        viewModelScope.launch {
            uiState.mapNotNull { it.pedido?.id }.distinctUntilChanged().collect { id ->
                if (_uiState.value.paymentApproved == null) {
                    pedidosEmAberto.registrar(id, PedidosEmAberto.Modal.Barco)
                }
            }
        }
        viewModelScope.launch {
            uiState.mapNotNull { it.paymentApproved }.first()
            pedidosEmAberto.marcarPago()
        }
    }

    /**
     * Métodos liberados em Configurações para o barco. Com um só, já entra nele (o seletor some
     * na tela). Falha ao ler a config não trava a venda: mantém o padrão (Pix + cartão).
     */
    private fun carregarMetodosPagamento() {
        viewModelScope.launch {
            val metodos = runCatching { observarTotemConfig().first().metodosPagamento(Modalidade.Hidroviario) }
                .getOrDefault(MetodoPagamento.suportados(Modalidade.Hidroviario))
            val disponiveis = PaymentMethod.entries.filter { it.toMetodo() in metodos }
                .ifEmpty { PaymentMethod.entries }
            _uiState.update {
                it.copy(
                    metodosDisponiveis = disponiveis,
                    selectedMethod = if (it.selectedMethod in disponiveis) it.selectedMethod else disponiveis.first(),
                )
            }
        }
    }

    private fun PaymentMethod.toMetodo(): MetodoPagamento = when (this) {
        PaymentMethod.Pix -> MetodoPagamento.Pix
        PaymentMethod.Card -> MetodoPagamento.Cartao
    }

    /** "Pagar agora" do rodapé: dispara o método escolhido. */
    fun onPagarAgora() {
        when (_uiState.value.selectedMethod) {
            PaymentMethod.Pix -> onGerarPix()
            PaymentMethod.Card -> onPagarComCartao()
        }
    }

    fun onRetryCreateOrder() {
        if (_uiState.value.orderStage !is OrderStage.Failed) return
        _uiState.update { it.copy(orderStage = OrderStage.Creating) }
        startCriarPedido()
    }

    fun onSelectMethod(method: PaymentMethod) {
        if (_uiState.value.selectedMethod == method) return
        if (method !in _uiState.value.metodosDisponiveis) return
        _uiState.update { it.copy(selectedMethod = method) }
    }

    fun onChangeContactNome(value: String) {
        _uiState.update {
            it.copy(contactForm = it.contactForm.copy(nome = value, nomeError = null))
        }
    }

    fun onOpenContactKeypad() {
        _uiState.update { it.copy(contactForm = it.contactForm.copy(keypadOpen = true, nameKeypadOpen = false)) }
    }

    fun onCloseContactKeypad() {
        _uiState.update { it.copy(contactForm = it.contactForm.copy(keypadOpen = false)) }
    }

    fun onOpenContactNameKeypad() {
        _uiState.update { it.copy(contactForm = it.contactForm.copy(nameKeypadOpen = true, keypadOpen = false)) }
    }

    fun onCloseContactNameKeypad() {
        _uiState.update { it.copy(contactForm = it.contactForm.copy(nameKeypadOpen = false)) }
    }

    /** Teclado do totem: bloqueia acima do máximo e caracteres que não entram em nome. */
    fun onContactNameChar(char: Char) {
        _uiState.update {
            val atual = it.contactForm.nome
            if (!NomePassageiro.podeDigitar(atual, char)) return@update it
            it.copy(contactForm = it.contactForm.copy(nome = atual + char, nomeError = null))
        }
    }

    fun onContactNameBackspace() {
        _uiState.update {
            it.copy(contactForm = it.contactForm.copy(nome = it.contactForm.nome.dropLast(1), nomeError = null))
        }
    }

    fun onContactKeypadDigit(digit: Char) {
        if (!digit.isDigit()) return
        applyCpfEdit { current -> current + digit }
    }

    fun onContactKeypadBackspace() = applyCpfEdit { current -> current.dropLast(1) }

    fun onGerarPix() {
        val state = _uiState.value
        val pedidoId = state.pedido?.id ?: return
        val current = state.pixStage
        if (current is PixStage.Generating || current is PixStage.Active) return
        val form = state.contactForm
        val nomeTrim = form.nome.trim()
        val cpfDigits = DocumentoMask.digitsOnly(form.cpfDisplay, TipoDocumento.CPF)
        // Regras únicas do core/domain: nome e sobrenome (só letras, até 60) e CPF com dígitos verificadores.
        val nomeError = if (!NomePassageiro.valido(nomeTrim)) ERROR_NAME_REQUIRED else null
        val cpfError = if (!Cpf.valido(cpfDigits)) ERROR_CPF_INVALID else null
        if (nomeError != null || cpfError != null) {
            _uiState.update {
                it.copy(
                    contactForm = it.contactForm.copy(nomeError = nomeError, cpfError = cpfError),
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                pixStage = PixStage.Generating,
                contactForm = it.contactForm.copy(keypadOpen = false),
            )
        }
        viewModelScope.launch {
            when (val r = gerarPagamentoPix(
                pedidoId = pedidoId,
                cpf = cpfDigits,
                nome = nomeTrim,
            )) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            pix = r.value,
                            pixStage = PixStage.Active,
                            secondsRemaining = PIX_TIMEOUT_SECONDS,
                            paymentStatus = PaymentStatus.Pending,
                        )
                    }
                    startTimer()
                    startStatusPolling(pedidoId)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(pixStage = PixStage.Failed(mensagemFalhaPix(r.error.message)))
                }
            }
        }
    }

    /**
     * "Pagar agora" no cartão (ou "Tentar novamente" depois de falha/tempo esgotado): abre o modal
     * de confirmação com o valor. Nada vai para a maquininha antes do cliente confirmar
     * ([onConfirmarCartao]) — evita cobrança por toque acidental e faz o cliente conferir o valor.
     */
    fun onPagarComCartao() {
        val state = _uiState.value
        if (state.pedido == null) return
        when (state.card.stage) {
            CardStage.Idle, CardStage.Timeout, CardStage.Canceled, is CardStage.Failed -> Unit
            else -> return
        }
        cardTimerJob?.cancel()
        _uiState.update {
            it.copy(card = it.card.copy(stage = CardStage.Idle, orderId = null, confirmOpen = true))
        }
    }

    fun onFecharConfirmacaoCartao() {
        _uiState.update { it.copy(card = it.card.copy(confirmOpen = false)) }
    }

    /** Cliente confirmou no modal: confere a maquininha e envia a cobrança. */
    fun onConfirmarCartao() {
        val card = _uiState.value.card
        if (!card.confirmOpen || card.stage !is CardStage.Idle) return
        enviarParaMaquininha()
    }

    /**
     * Botão principal das telas de espera do cartão que não são "nova tentativa" comum:
     * - [CardStage.TerminalBusy]: confere de novo e, livre, já envia (o valor já foi confirmado).
     * - [CardStage.CancelUnconfirmed]: "Já cancelei na maquininha" — confere; livre, volta ao seletor.
     * - demais terminais: volta ao modal de confirmação ([onPagarComCartao]).
     */
    fun onRetryCard() {
        when (_uiState.value.card.stage) {
            CardStage.TerminalBusy -> enviarParaMaquininha()
            CardStage.CancelUnconfirmed -> conferirCancelamentoNaMaquininha()
            else -> onPagarComCartao()
        }
    }

    private fun enviarParaMaquininha() {
        val state = _uiState.value
        val pedido = state.pedido ?: return
        if (cardEnvioJob?.isActive == true) return
        val options = state.card.options
        _uiState.update {
            it.copy(
                card = it.card.copy(
                    stage = CardStage.Checking,
                    confirmOpen = false,
                    orderId = null,
                    secondsRemaining = CARD_TIMEOUT_SECONDS,
                ),
            )
        }
        cardEnvioJob = viewModelScope.launch {
            // Cobrança anterior sem cancelamento confirmado ainda na maquininha: não envia outra
            // (ficaria em fila atrás dela e o cliente poderia pagar a cobrança de outra pessoa).
            if (!verificarTerminalLivre()) {
                maquininhaOcupada(pedido.id, "terminal com cobrança anterior não liberada")
                return@launch
            }
            _uiState.update { it.copy(card = it.card.copy(stage = CardStage.Creating)) }
            val input = NovaPointTapOrder(
                pedidoId = pedido.id,
                amountCents = (_uiState.value.total * 100).roundToLong(),
                description = "Pedido #${pedido.id}",
                // Débito é sempre 1x; crédito usa o que o usuário escolheu.
                installments = if (options.type == CardType.Credit) options.installments else 1,
                paymentType = when (options.type) {
                    CardType.Credit -> PointTapPaymentType.CreditCard
                    CardType.Debit -> PointTapPaymentType.DebitCard
                },
                externalReference = pedido.id.toString(),
            )
            when (val r = criarPointTapOrder(input)) {
                is AppResult.Success -> {
                    tentativasMaquininhaPresa = 0
                    _uiState.update {
                        it.copy(
                            card = it.card.copy(
                                stage = mapCardStage(r.value.status),
                                orderId = r.value.id,
                            ),
                        )
                    }
                    startCardTimer()
                    // Polling/cancel são chaveados pelo id do pedido (não pelo order_id).
                    startCardPolling(pedido.id)
                }
                is AppResult.Failure -> {
                    val erro = r.error
                    if (erro is AppError.Validation && erro.message?.contains(ORDER_JA_ABERTA, ignoreCase = true) == true) {
                        // 409 do backend: este pedido já tem order aberta na maquininha (cancelamento
                        // anterior não confirmado). Registra a pendência e orienta cancelar no terminal.
                        cancelarPointTapOrder(pedido.id)
                        maquininhaOcupada(pedido.id, "409 order já aberta: ${erro.message}")
                    } else if (FalhaMaquininha.ehFalhaDeComunicacao(erro)) {
                        // Sem comunicação com a maquininha (rede/timeout/5xx): a order pode ter sido
                        // criada sem a resposta chegar — o totem não sabe se vai haver cobrança.
                        entrarEmAtendimentoPendente(pedido.id, "falha ao criar a cobrança: $erro")
                    } else {
                        _uiState.update {
                            it.copy(card = it.card.copy(stage = CardStage.Failed(mensagemFalhaCriacaoCartao(erro))))
                        }
                    }
                }
            }
        }
    }

    /** Verificação do terminal tolerante a erro inesperado: na dúvida, trata como ocupado. */
    private suspend fun verificarTerminalLivre(): Boolean =
        runCatching { verificarTerminalPointLivre() }
            .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            .getOrDefault(false)

    private fun conferirCancelamentoNaMaquininha() {
        if (cardEnvioJob?.isActive == true) return
        cardEnvioJob = viewModelScope.launch {
            _uiState.update { it.copy(card = it.card.copy(stage = CardStage.Canceling)) }
            val livre = verificarTerminalLivre()
            if (_uiState.value.paymentApproved != null) return@launch
            if (livre) {
                cardPollingJob?.cancel()
                tentativasMaquininhaPresa = 0
            } else if (++tentativasMaquininhaPresa >= FalhaMaquininha.MAX_TENTATIVAS_MAQUININHA_PRESA) {
                // O cliente diz que cancelou, mas a maquininha segue com a cobrança aberta.
                _uiState.value.pedido?.id?.let {
                    entrarEmAtendimentoPendente(it, "cancelamento na maquininha não confirmado após $tentativasMaquininhaPresa tentativas")
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    card = if (livre) {
                        CardState(options = it.card.options)
                    } else {
                        it.card.copy(stage = CardStage.CancelUnconfirmed)
                    },
                )
            }
        }
    }

    fun onSelectCardType(type: CardType) {
        _uiState.update {
            // Voltar pra débito reseta o parcelamento (débito não parcela).
            val newInstallments = if (type == CardType.Debit) 1 else it.card.options.installments
            it.copy(
                card = it.card.copy(
                    options = it.card.options.copy(type = type, installments = newInstallments),
                ),
            )
        }
    }

    fun onSelectInstallments(installments: Int) {
        if (installments < 1 || installments > MAX_INSTALLMENTS) return
        _uiState.update {
            it.copy(card = it.card.copy(options = it.card.options.copy(installments = installments)))
        }
    }

    /**
     * Cancela o fluxo (Pix ou cartão) e volta para o seletor.
     *
     * Pix: a cobrança continua pagável no banco até expirar, então faz uma última consulta — se o
     * cliente pagou antes de cancelar, segue para a impressão em vez de perder o bilhete.
     *
     * Cartão com order aberta: cancela no backend **esperando o resultado** e consulta o status no
     * fim (o cliente pode ter pago na maquininha enquanto cancelava). Sem confirmação do
     * cancelamento, mostra a instrução para cancelar na própria maquininha.
     */
    fun onCancelarPagamento() {
        if (_uiState.value.paymentApproved != null) return
        // Atendimento pendente: não volta ao seletor (o cliente não deve pagar de novo); a tela só
        // sai para o início.
        if (_uiState.value.card.stage is CardStage.AtendimentoPendente) return
        when (_uiState.value.selectedMethod) {
            PaymentMethod.Pix -> {
                val pixAtivo = _uiState.value.pixStage is PixStage.Active
                timerJob?.cancel()
                pollingJob?.cancel()
                _uiState.update {
                    it.copy(
                        pixStage = PixStage.Idle,
                        pix = null,
                        secondsRemaining = 0,
                    )
                }
                val pedidoId = _uiState.value.pedido?.id
                if (pixAtivo && pedidoId != null) conferirPixAposCancelar(pedidoId)
            }
            PaymentMethod.Card -> {
                val card = _uiState.value.card
                val pedidoId = _uiState.value.pedido?.id
                val orderAberta = card.orderId != null &&
                    (card.stage is CardStage.Waiting || card.stage is CardStage.Processing)
                if (orderAberta && pedidoId != null) {
                    cancelarCobrancaCartao(pedidoId, motivoTimeout = false)
                } else if (card.stage !is CardStage.Canceling && card.stage !is CardStage.Checking &&
                    card.stage !is CardStage.Creating
                ) {
                    // Cancelamento não confirmado: segue observando o status mesmo voltando ao
                    // seletor — se o cliente pagar na maquininha, ainda sai o bilhete.
                    if (card.stage !is CardStage.CancelUnconfirmed) cardPollingJob?.cancel()
                    cardTimerJob?.cancel()
                    _uiState.update { it.copy(card = CardState(options = it.card.options)) }
                }
            }
        }
    }

    private fun conferirPixAposCancelar(pedidoId: Long) {
        viewModelScope.launch {
            val r = obterStatusPedido(pedidoId)
            if (r is AppResult.Success && r.value == PedidoStatus.Pago) {
                _uiState.update {
                    it.copy(
                        selectedMethod = PaymentMethod.Pix,
                        pixStage = PixStage.Active,
                        paymentStatus = PaymentStatus.Approved,
                        paymentApproved = PaymentApproved(pedidoId),
                    )
                }
            }
        }
    }

    /**
     * Cancela a cobrança do cartão (cliente cancelou ou tempo esgotou). Para o polling e o timer,
     * espera o backend e faz uma última consulta de status:
     * - pago → aprovado (o cliente pagou no último instante; não pode ficar sem bilhete);
     * - cancelamento confirmado → seletor (cancelou) ou tela de tempo esgotado;
     * - não confirmado → [CardStage.CancelUnconfirmed] (cancelar na maquininha) e segue
     *   consultando o status até ser pago ou o cliente confirmar que cancelou.
     */
    private fun cancelarCobrancaCartao(pedidoId: Long, motivoTimeout: Boolean) {
        cardPollingJob?.cancel()
        cardTimerJob?.cancel()
        cardEnvioJob?.cancel()
        _uiState.update { it.copy(card = it.card.copy(stage = CardStage.Canceling)) }
        cardEnvioJob = viewModelScope.launch {
            val liberou = cancelarPointTapOrder(pedidoId)
            val status = obterPointTapStatus(pedidoId)
            when (FalhaMaquininha.desfechoCancelamento(liberou, status)) {
                FalhaMaquininha.DesfechoCancelamento.Pago -> marcarCartaoPago(pedidoId)
                FalhaMaquininha.DesfechoCancelamento.Indefinido ->
                    entrarEmAtendimentoPendente(pedidoId, "cancelamento não confirmado e status ilegível: $status")
                FalhaMaquininha.DesfechoCancelamento.CancelarNaMaquininha -> {
                    _uiState.update { it.copy(card = it.card.copy(stage = CardStage.CancelUnconfirmed)) }
                    startCardPolling(pedidoId, observandoCancelamento = true)
                }
                FalhaMaquininha.DesfechoCancelamento.Liberado -> if (motivoTimeout) {
                    _uiState.update { it.copy(card = it.card.copy(stage = CardStage.Timeout)) }
                } else {
                    _uiState.update { it.copy(card = CardState(options = it.card.options)) }
                }
            }
        }
    }

    /**
     * A maquininha ainda tem outra cobrança aberta. Nas primeiras vezes o cliente pode cancelar
     * nela e tentar de novo ([CardStage.TerminalBusy]); se continuar presa, desiste e manda à
     * agência ([entrarEmAtendimentoPendente]).
     */
    private fun maquininhaOcupada(pedidoId: Long, motivo: String) {
        tentativasMaquininhaPresa += 1
        if (tentativasMaquininhaPresa >= FalhaMaquininha.MAX_TENTATIVAS_MAQUININHA_PRESA) {
            entrarEmAtendimentoPendente(pedidoId, "maquininha presa após $tentativasMaquininhaPresa tentativas ($motivo)")
        } else {
            Log.w(TAG, "Maquininha ocupada (pedido=$pedidoId, tentativa $tentativasMaquininhaPresa): $motivo")
            _uiState.update { it.copy(card = it.card.copy(stage = CardStage.TerminalBusy)) }
        }
    }

    /**
     * Falha da maquininha com pagamento indefinido (sem comunicação, sem resposta a tempo, status
     * ilegível, maquininha presa): o totem não sabe se o cliente foi cobrado.
     *
     * - O pedido sai do registro de pedidos em aberto ([PedidosEmAberto.reterParaAtendimento]):
     *   voltar ao início **não** o cancela — o pagamento pode ter passado e a agência conclui.
     * - Imprime o comprovante com o código do pedido (best-effort; sem impressora, só a tela).
     * - Tenta liberar a maquininha (sem confirmação, a pendência fica em `PointTapPendencias` e a
     *   próxima venda confere antes de cobrar) e segue observando o status: se aparecer pago, o
     *   bilhete sai normalmente.
     *
     * O motivo técnico vai só para o logcat; a tela mostra uma orientação simples.
     */
    private fun entrarEmAtendimentoPendente(pedidoId: Long, motivo: String) {
        if (_uiState.value.paymentApproved != null) return
        if (_uiState.value.card.stage is CardStage.AtendimentoPendente) return
        Log.w(TAG, "Maquininha falhou, atendimento pendente (pedido=$pedidoId): $motivo")
        cardTimerJob?.cancel()
        pedidosEmAberto.reterParaAtendimento()
        _uiState.update {
            it.copy(
                selectedMethod = PaymentMethod.Card,
                card = it.card.copy(stage = CardStage.AtendimentoPendente(), confirmOpen = false),
            )
        }
        // Escopo do processo: o comprovante sai mesmo que a tela seja fechada no meio.
        AppScope.launch {
            val r = imprimirComprovantePendencia(pedidoId)
            if (r is AppResult.Failure) {
                Log.w(TAG, "Comprovante de atendimento pendente não impresso (pedido=$pedidoId): ${r.error}")
            }
            val impresso = if (r is AppResult.Success) ComprovanteStatus.Impresso else ComprovanteStatus.NaoImpresso
            _uiState.update { s ->
                val stage = s.card.stage
                if (stage is CardStage.AtendimentoPendente) {
                    s.copy(card = s.card.copy(stage = stage.copy(comprovante = impresso)))
                } else {
                    s
                }
            }
        }
        AppScope.launch { runCatching { cancelarPointTapOrder(pedidoId) } }
        startCardPolling(pedidoId, observandoCancelamento = true)
    }

    private fun marcarCartaoPago(pedidoId: Long) {
        cardTimerJob?.cancel()
        _uiState.update {
            it.copy(
                selectedMethod = PaymentMethod.Card,
                card = it.card.copy(stage = CardStage.Success, confirmOpen = false),
                paymentStatus = PaymentStatus.Approved,
                paymentApproved = PaymentApproved(pedidoId),
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        pollingJob?.cancel()
        cardPollingJob?.cancel()
        cardTimerJob?.cancel()
        // Saiu da tela com cobrança aberta na maquininha (ex.: navegação): cancela no backend.
        // `viewModelScope` já está cancelado aqui — um launch nele nem começaria —, então usa o
        // escopo do processo. Sem confirmação, o pedido fica em `PointTapPendencias` e a próxima
        // cobrança só sai depois de liberar.
        val card = _uiState.value.card
        val stillOpen = card.stage is CardStage.Waiting ||
            card.stage is CardStage.Processing ||
            card.stage is CardStage.Creating ||
            card.stage is CardStage.Canceling ||
            card.stage is CardStage.CancelUnconfirmed
        val pedidoId = _uiState.value.pedido?.id
        if (stillOpen && pedidoId != null && _uiState.value.paymentApproved == null) {
            AppScope.launch { cancelarPointTapOrder(pedidoId) }
        }
    }

    private fun startCriarPedido() {
        viewModelScope.launch {
            val novo = buildNovoPedido()
            when (val r = criarPedido(novo)) {
                is AppResult.Success -> _uiState.update { it.comPedido(r.value) }
                is AppResult.Failure -> _uiState.update {
                    it.copy(orderStage = OrderStage.Failed(r.error.message ?: "Não foi possível criar o pedido. Tente novamente."))
                }
            }
        }
    }

    /**
     * Pedido criado: o total exibido e cobrado (Pix e cartão) passa a ser o `total` do backend,
     * que já inclui seguro e taxa de serviço — não a soma local. Total zerado/ausente (backend
     * antigo) mantém a soma local como fallback.
     */
    private fun PaymentUiState.comPedido(pedido: Pedido): PaymentUiState =
        copy(
            pedido = pedido,
            orderStage = OrderStage.Ready,
            valorSeguro = pedido.valorSeguro,
            valorTaxaServico = pedido.valorTaxaServico,
            total = pedido.total.takeIf { it > 0.0 }
                ?: (totalPassagens + totalTaxas + pedido.valorSeguro + pedido.valorTaxaServico),
        )

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.secondsRemaining > 0 &&
                _uiState.value.pixStage is PixStage.Active &&
                _uiState.value.paymentStatus == PaymentStatus.Pending
            ) {
                delay(1_000)
                _uiState.update { it.copy(secondsRemaining = it.secondsRemaining - 1) }
            }
            if (_uiState.value.secondsRemaining == 0 &&
                _uiState.value.paymentStatus == PaymentStatus.Pending
            ) {
                pollingJob?.cancel()
                _uiState.update { it.copy(pixStage = PixStage.Expired, pix = null) }
                // Última consulta: pagamento feito nos segundos finais não pode ficar sem bilhete.
                _uiState.value.pedido?.id?.let(::conferirPixAposCancelar)
            }
        }
    }

    private fun startStatusPolling(pedidoId: Long) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (_uiState.value.pixStage is PixStage.Active &&
                _uiState.value.paymentStatus == PaymentStatus.Pending
            ) {
                delay(POLLING_INTERVAL_MS)
                when (val r = obterStatusPedido(pedidoId)) {
                    is AppResult.Success -> if (r.value == PedidoStatus.Pago) {
                        timerJob?.cancel()
                        _uiState.update {
                            it.copy(
                                paymentStatus = PaymentStatus.Approved,
                                paymentApproved = PaymentApproved(pedidoId),
                            )
                        }
                        return@launch
                    }
                    is AppResult.Failure -> Unit
                }
            }
        }
    }

    /**
     * Polling do status Point Tap: a cada 3s; tolera até 3 falhas de rede consecutivas
     * antes de desistir; encerra ao atingir um status terminal ou ao ser cancelado pelo
     * timeout job.
     *
     * [observandoCancelamento]: depois de um cancelamento não confirmado, só acompanha se a
     * cobrança foi paga (não troca o estágio da tela nem desiste por falha de rede).
     */
    private fun startCardPolling(pedidoId: Long, observandoCancelamento: Boolean = false) {
        cardPollingJob?.cancel()
        cardPollingJob = viewModelScope.launch {
            var consecutiveFailures = 0
            while (true) {
                delay(CARD_POLLING_INTERVAL_MS)
                when (val r = obterPointTapStatus(pedidoId)) {
                    is AppResult.Success -> {
                        consecutiveFailures = 0
                        val result = r.value
                        if (observandoCancelamento) {
                            when (result.status) {
                                PointTapStatus.Paid -> {
                                    marcarCartaoPago(pedidoId)
                                    return@launch
                                }
                                PointTapStatus.Denied -> {
                                    // Recusado no terminal = a cobrança saiu da maquininha.
                                    if (_uiState.value.card.stage is CardStage.CancelUnconfirmed) {
                                        conferirCancelamentoNaMaquininha()
                                    }
                                    return@launch
                                }
                                PointTapStatus.Pending -> Unit
                            }
                            continue
                        }
                        val stage = mapCardStage(result.status)
                        _uiState.update {
                            it.copy(
                                card = it.card.copy(
                                    stage = stage,
                                    paymentMethod = result.paymentMethod ?: it.card.paymentMethod,
                                    installments = result.installments ?: it.card.installments,
                                    amountCents = result.amountCents ?: it.card.amountCents,
                                ),
                            )
                        }
                        if (result.status.isTerminal) {
                            cardTimerJob?.cancel()
                            if (result.status == PointTapStatus.Paid) marcarCartaoPago(pedidoId)
                            return@launch
                        }
                    }
                    is AppResult.Failure -> {
                        if (observandoCancelamento) continue
                        consecutiveFailures += 1
                        if (consecutiveFailures >= CARD_POLLING_MAX_FAILURES) {
                            // Sem saber o status, trata como abandono: cancela e mostra a
                            // instrução da maquininha se não confirmar (nunca "falhou" seco
                            // com a cobrança possivelmente aberta no terminal).
                            cancelarCobrancaCartao(pedidoId, motivoTimeout = true)
                            return@launch
                        }
                    }
                }
            }
        }
    }

    /**
     * Tick por segundo no countdown do cartão; ao chegar a zero, cancela a cobrança na maquininha
     * (esperando a resposta) — ver [cancelarCobrancaCartao].
     */
    private fun startCardTimer() {
        cardTimerJob?.cancel()
        cardTimerJob = viewModelScope.launch {
            while (_uiState.value.card.secondsRemaining > 0 &&
                _uiState.value.card.stage.let { it is CardStage.Waiting || it is CardStage.Processing }
            ) {
                delay(1_000)
                _uiState.update {
                    it.copy(card = it.card.copy(secondsRemaining = it.card.secondsRemaining - 1))
                }
            }
            val stage = _uiState.value.card.stage
            if (_uiState.value.card.secondsRemaining <= 0 &&
                (stage is CardStage.Waiting || stage is CardStage.Processing)
            ) {
                val pedidoId = _uiState.value.pedido?.id ?: return@launch
                cancelarCobrancaCartao(pedidoId, motivoTimeout = true)
            }
        }
    }

    private fun initialState(): PaymentUiState {
        val taxa = trecho.taxaDeEmbarque
        // Passagem = soma da tarifa de cada ocupante pela posição no cômodo (`precos_ocupantes`):
        // titular paga o camarote; acompanhante 0 (Por Camarote) ou tarifa própria (Por
        // Passageiro); excedente, `valor_excedente`. A taxa de embarque é por ocupante.
        val totalPassagens = valoresPorPassageiro().sum()
        val totalTaxas = passageiros.size * taxa
        // Totem coleta menos campos que a web: não há mais o bloco "Dados para Contato" nem o
        // checkbox `isContact` — o passageiro #1 vira o contato por convenção.
        val contatoPassageiro = passageiros.firstOrNull()
        val cpfDigits = contatoPassageiro?.toPassageiroDomain()
            ?.takeIf { it.tipoDocumento == TipoDocumento.CPF }
            ?.cpf
            .orEmpty()
        return PaymentUiState(
            trecho = trecho,
            totalPassageiros = passageiros.size,
            totalPassagens = totalPassagens,
            totalTaxas = totalTaxas,
            total = totalPassagens + totalTaxas,
            contactForm = ContactForm(
                nome = contatoSnapshot.nome,
                cpfDisplay = DocumentoMask.applyMask(cpfDigits, TipoDocumento.CPF),
            ),
        )
    }

    private fun applyCpfEdit(transform: (String) -> String) {
        _uiState.update { state ->
            val current = DocumentoMask.digitsOnly(state.contactForm.cpfDisplay, TipoDocumento.CPF)
            val updated = transform(current)
            state.copy(
                contactForm = state.contactForm.copy(
                    cpfDisplay = DocumentoMask.applyMask(updated, TipoDocumento.CPF),
                    cpfError = null,
                ),
            )
        }
    }

    /**
     * Tarifa de cada passageiro (sem taxa), na ordem de [passageiros]: a posição é a ordem dos
     * itens com o mesmo cômodo — a mesma que o `POST /api/pedidos` usa (titular primeiro).
     */
    private fun valoresPorPassageiro(): List<Double> =
        valoresOcupantes(trecho, passageiros.map { it.comodo.toDomain() })

    /**
     * Monta o `NovoPedido` no shape esperado pelo backend (1 ItemPedido por passageiro/cômodo).
     * `data_hora` = data do embarque no formato `dd/MM/yyyy` (web envia `formatDate(formSale.contato.nascimento)`
     * mas para `data_hora` o backend aceita a data simples).
     */
    private fun buildNovoPedido(): NovoPedido {
        // Totem: contato é derivado do passageiro #1 (ver `PassengerViewModel.deriveContato`).
        // `contatoSnapshot` é o snapshot desse #1 — usamos pra sobrepor nome/telefone/email
        // caso o usuário tenha editado no card de PIX. Document/tipo/nascimento vêm do passageiro
        // #1 direto.
        val base = passageiros.first().toPassageiroDomain()
        val contato = base.copy(
            nome = contatoSnapshot.nome.ifBlank { base.nome },
            email = contatoSnapshot.email.takeIf { it.isNotBlank() },
            telefone = PhoneMask.digitsOnly(contatoSnapshot.telefoneDisplay)
                .ifBlank { base.telefone },
        )
        // Ocupantes efetivos por camarote = nº de passageiros que compartilham o mesmo `comodo.id`.
        val ocupantesPorComodo = passageiros.groupingBy { it.comodo.id }.eachCount()
        val comodosVistos = mutableSetOf<Long>()
        val valores = valoresPorPassageiro()
        val itens = passageiros.mapIndexed { index, p ->
            val domain = p.toPassageiroDomain()
            // Primeiro passageiro de cada camarote = pivô; os demais são filhos ligados a ele.
            val isPivo = comodosVistos.add(p.comodo.id)
            // `desconto_id` só quando o desconto do trecho cobre o tipo deste cômodo — senão o
            // backend aplicaria o desconto onde não deve (guia valor-por-tipo do site, seç. 4.4).
            val descontoId = if (trecho.descontoCobreTipo(p.comodo.tipoComodidadeId)) trecho.desconto?.id else null
            ItemPedido(
                comodoId = p.comodo.id,
                tipoComodidadeId = p.comodo.tipoComodidadeId,
                passageiro = domain,
                // Tarifa da posição: o backend recalcula os ocupantes 2+ e avisa (`warning`) se
                // o valor enviado de um pagante não bater.
                valor = valores[index],
                taxaEmbarque = trecho.taxaDeEmbarque,
                descontoId = descontoId,
                isContact = index == 0,
                comodoRelacionado = if (isPivo) null else p.comodo.id,
                comodosFilhos = if (isPivo) p.comodo.quantidade.coerceAtLeast(1) else 1,
                qtdComodosFilhos = if (isPivo) (ocupantesPorComodo[p.comodo.id] ?: 1) else 1,
                seguro = p.seguro && SeguroOferta.itemPodeContratar(p.comodo.tipoComodidadeId),
            )
        }
        return NovoPedido(
            pedidoId = sale.pedidoId,
            trechoId = trecho.id,
            viagemId = trecho.idViagem,
            dataHora = trecho.dataEmbarque.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
            // Cada item já leva a tarifa da sua posição no cômodo; taxa por ocupante.
            totalPassagens = itens.sumOf { it.valor },
            totalTaxas = itens.sumOf { it.taxaEmbarque },
            total = itens.sumOf { it.valor } + itens.sumOf { it.taxaEmbarque },
            contato = contato,
            itens = itens,
        )
    }

    private fun mapCardStage(status: PointTapStatus): CardStage = when (status) {
        // Pending = order OPEN / pedido Solicitado/Em venda — aguardando o cartão na maquininha.
        PointTapStatus.Pending -> CardStage.Waiting
        PointTapStatus.Paid -> CardStage.Success
        // Negado pelo gateway. Stage.Failed carrega um marker que a tela troca por uma copy
        // amigável ("Pagamento recusado…").
        PointTapStatus.Denied -> CardStage.Failed(CARD_PAYMENT_DENIED)
    }

    /**
     * Mensagem de falha do cartão para a UI (FEAT 04): recusa → texto de "pagamento recusado";
     * sem mensagem (técnica/rede, já filtrada no safeApiCall) → genérica; regra de negócio do
     * backend (ex.: "Pedido já foi pago.") passa como veio.
     */
    private fun mensagemFalhaCartao(mensagem: String?): String = when {
        mensagem.isNullOrBlank() -> CARD_ERROR_GENERIC
        UserMessage.ehRecusaDePagamento(mensagem) -> CARD_PAYMENT_DENIED
        else -> mensagem
    }

    /**
     * Falha ao criar a cobrança: 5xx/rede (o backend devolve 502 quando o MP recusa, por exemplo
     * `already_queued_order_for_terminal` — outra cobrança na fila da maquininha) vira a orientação
     * de conferir a maquininha; regra de negócio (4xx) segue [mensagemFalhaCartao].
     */
    private fun mensagemFalhaCriacaoCartao(erro: AppError): String = when (erro) {
        is AppError.Server, is AppError.Network, is AppError.Timeout, is AppError.Unknown -> CARD_TERMINAL_UNAVAILABLE
        else -> mensagemFalhaCartao(erro.message)
    }

    /** Idem [mensagemFalhaCartao] para o Pix. */
    private fun mensagemFalhaPix(mensagem: String?): String = when {
        mensagem.isNullOrBlank() -> "Não foi possível gerar o PIX. Tente novamente."
        UserMessage.ehRecusaDePagamento(mensagem) -> "Pagamento recusado. Tente novamente ou use outra forma de pagamento."
        else -> mensagem
    }

    companion object {
        private const val TAG = "Payment"

        const val ARG_TRECHO = "trechoJson"
        const val ARG_SALE = "saleJson"

        const val ERROR_NAME_REQUIRED = "name_required"
        const val ERROR_CPF_INVALID = "cpf_invalid"

        /** Marker para a tela trocar pela string `payment_card_failed`. */
        const val CARD_ERROR_GENERIC = "card_error_generic"

        /** Marker para a tela trocar pela string `payment_card_denied` (pagamento recusado). */
        const val CARD_PAYMENT_DENIED = "card_payment_denied"

        /** Marker para a tela trocar pela string `payment_card_terminal_unavailable`. */
        const val CARD_TERMINAL_UNAVAILABLE = "card_terminal_unavailable"

        /** Trecho da mensagem do 409 do backend quando o pedido já tem order aberta na maquininha. */
        private const val ORDER_JA_ABERTA = "já aberta"

        // G2: 10 min de QR (era 30). Cliente que desiste não prende o totem.
        private const val PIX_TIMEOUT_SECONDS = 10 * 60
        private const val POLLING_INTERVAL_MS = 10_000L

        private const val CARD_POLLING_INTERVAL_MS = 3_000L
        /**
         * O backend cria a order Point com `expiration_time = PT60S`: depois disso o MP expira a
         * cobrança e ela some da maquininha. Esperar 120 s deixava o cliente olhando "aguardando"
         * para uma cobrança que já não existia. 75 s = expiração + margem de criação/polling.
         * Se o backend mudar a expiração, ajustar aqui.
         */
        const val CARD_TIMEOUT_SECONDS = 75
        private const val CARD_POLLING_MAX_FAILURES = 3
        const val MAX_INSTALLMENTS = 12
    }
}
