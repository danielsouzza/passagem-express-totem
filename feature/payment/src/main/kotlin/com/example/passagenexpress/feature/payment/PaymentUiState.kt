package com.example.passagenexpress.feature.payment

import com.example.passagenexpress.core.domain.model.Pagamento
import com.example.passagenexpress.core.domain.model.Pedido
import com.example.passagenexpress.core.domain.model.Trecho

data class PaymentUiState(
    val trecho: Trecho? = null,
    val totalPassageiros: Int = 0,
    val totalPassagens: Double = 0.0,
    val totalTaxas: Double = 0.0,
    /** Seguro contratado (do pedido criado no backend). */
    val valorSeguro: Double = 0.0,
    /** Taxa de serviço (do pedido criado no backend). */
    val valorTaxaServico: Double = 0.0,
    /** Total a pagar: `total` do pedido no backend (com seguro + taxa de serviço) assim que criado. */
    val total: Double = 0.0,
    val orderStage: OrderStage = OrderStage.Creating,
    val pedido: Pedido? = null,
    val selectedMethod: PaymentMethod = PaymentMethod.Pix,
    /** Métodos liberados pelo operador (Configurações). Com um só, o seletor some. */
    val metodosDisponiveis: List<PaymentMethod> = PaymentMethod.entries,
    val contactForm: ContactForm = ContactForm(),
    val pix: Pagamento.Pix? = null,
    val pixStage: PixStage = PixStage.Idle,
    val secondsRemaining: Int = 0,
    val paymentStatus: PaymentStatus = PaymentStatus.Pending,
    val paymentApproved: PaymentApproved? = null,
    val card: CardState = CardState(),
)


/**
 * Formulário do contato exibido no card de PIX — pré-preenchido com o passageiro #1
 * (que vira o contato por convenção no totem) mas editável.
 */
data class ContactForm(
    val nome: String = "",
    val cpfDisplay: String = "",
    val nomeError: String? = null,
    val cpfError: String? = null,
    /** Teclado numérico do CPF aberto. */
    val keypadOpen: Boolean = false,
    /** Teclado alfabético do nome aberto (G1: sem teclado nativo do Android). */
    val nameKeypadOpen: Boolean = false,
)

/** Estado inicial: criando o pedido após chegar na tela. */
sealed interface OrderStage {
    data object Creating : OrderStage
    data class Failed(val message: String) : OrderStage
    data object Ready : OrderStage
}

/** Estado do PIX em si (botão "Gerar" vira QR + polling). */
sealed interface PixStage {
    data object Idle : PixStage
    data object Generating : PixStage
    data object Active : PixStage
    data class Failed(val message: String) : PixStage
    data object Expired : PixStage
}

enum class PaymentStatus { Pending, Approved }

enum class PaymentMethod { Pix, Card }

enum class CardType { Credit, Debit }

/**
 * Opções escolhidas no seletor de cartão antes de disparar o intent no Point Tap.
 * `installments` só é usado quando `type == Credit` (débito é sempre 1x).
 */
data class CardOptions(
    val type: CardType = CardType.Credit,
    val installments: Int = 1,
)

/** Estado do fluxo de cartão via Mercado Pago Point Tap. */
data class CardState(
    val options: CardOptions = CardOptions(),
    val stage: CardStage = CardStage.Idle,
    val orderId: String? = null,
    val paymentMethod: String? = null,
    val installments: Int? = null,
    val amountCents: Long? = null,
    val secondsRemaining: Int = 0,
    /**
     * Modal "a cobrança vai aparecer na maquininha; confira o valor" aberto. A cobrança só é
     * enviada depois que o cliente confirma nele.
     */
    val confirmOpen: Boolean = false,
)

sealed interface CardStage {
    /** Botão "Pagar com cartão" disponível. */
    data object Idle : CardStage

    /**
     * Antes de enviar: conferindo se sobrou cobrança anterior aberta na maquininha (cancelamento
     * não confirmado). Ver `VerificarTerminalPointLivreUseCase`.
     */
    data object Checking : CardStage

    /** Chamando `POST /api/payments`. */
    data object Creating : CardStage

    /** Intent OPEN — totem mostra animação NFC, aguarda aproximação do cartão. */
    data object Waiting : CardStage

    /** Status PROCESSING — cartão foi lido, gateway processando. */
    data object Processing : CardStage

    /** Status FINISHED — pagamento aprovado. */
    data object Success : CardStage

    /** Status CANCELED — vindo do gateway/maquininha. */
    data object Canceled : CardStage

    /** Status ERROR ou falha persistente de rede. */
    data class Failed(val message: String) : CardStage

    /** Tempo esgotado e cobrança cancelada na maquininha (sem status terminal a tempo). */
    data object Timeout : CardStage

    /** Pedindo ao backend para cancelar a cobrança na maquininha (cliente cancelou ou tempo esgotou). */
    data object Canceling : CardStage

    /**
     * A maquininha ainda tem uma cobrança anterior aberta (cancelamento não confirmado). Nada foi
     * enviado: o cliente não deve pagar o que estiver na tela do terminal.
     */
    data object TerminalBusy : CardStage

    /**
     * O backend não conseguiu cancelar (order já na tela da maquininha, rede): o cliente precisa
     * cancelar na própria maquininha. Segue consultando o status — se for pago, vira [Success].
     */
    data object CancelUnconfirmed : CardStage

    /**
     * A maquininha falhou (sem comunicação, sem resposta a tempo, status indefinido ou presa em
     * outra cobrança): o totem não sabe se o pagamento passou. Imprime o comprovante com o código
     * do pedido e orienta o cliente a ir à agência ao lado. O pedido **não** é cancelado ao voltar
     * ao início (ver `PedidosEmAberto.reterParaAtendimento`). Segue observando o status: se for
     * pago, vira [Success] e o bilhete sai normalmente.
     */
    data class AtendimentoPendente(val comprovante: ComprovanteStatus = ComprovanteStatus.Imprimindo) : CardStage
}

/** Impressão do comprovante de atendimento pendente. */
enum class ComprovanteStatus { Imprimindo, Impresso, NaoImpresso }

data class PaymentApproved(val pedidoId: Long)
