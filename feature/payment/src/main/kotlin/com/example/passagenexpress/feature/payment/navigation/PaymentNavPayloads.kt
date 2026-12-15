package com.example.passagenexpress.feature.payment.navigation

import com.example.passagenexpress.core.domain.model.TipoDocumento
import com.example.passagenexpress.feature.passenger.ContatoForm
import com.example.passagenexpress.feature.passenger.PassageiroForm
import com.example.passagenexpress.feature.passenger.format.BirthdateMask
import com.example.passagenexpress.feature.passenger.format.DocumentoMask
import com.example.passagenexpress.feature.passenger.format.PhoneMask
import com.example.passagenexpress.feature.passenger.format.parseBirthdate
import com.example.passagenexpress.core.domain.model.CobrancaCamarote
import com.example.passagenexpress.core.domain.model.Comodo
import com.example.passagenexpress.feature.passenger.navigation.PrecoOcupantePayload
import com.example.passagenexpress.feature.passenger.navigation.toPayload
import com.example.passagenexpress.core.domain.model.Passageiro
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate

/**
 * Snapshot mínimo do PassageiroForm que sobrevive à serialização — pula `errors`,
 * `comodo` é mantido (precisamos do `id`+`tipoComodidadeId`+`valor` na montagem do pedido).
 */
@Serializable
internal data class PaymentPassageiroPayload(
    val tipoDocumentoId: Int,
    val documentoDisplay: String,
    val nome: String,
    val telefoneDisplay: String,
    val nascimentoDisplay: String,
    val comodo: PaymentComodoPayload,
    /** Passageiro pediu o seguro da perna. */
    val seguro: Boolean = false,
)

@Serializable
internal data class PaymentComodoPayload(
    val id: Long,
    val numeracao: Int? = null,
    val nome: String? = null,
    val nomeComodo: String? = null,
    val tipoComodidadeId: Long,
    val valor: Double? = null,
    val quantidade: Int = 1,
    val cobranca: CobrancaCamarote = CobrancaCamarote.Camarote,
    val capacidade: Int? = null,
    val precosOcupantes: List<PrecoOcupantePayload> = emptyList(),
) {
    fun toDomain() = Comodo(
        id = id,
        numeracao = numeracao,
        nome = nome,
        nomeComodo = nomeComodo,
        linha = null,
        coluna = null,
        isOcupado = false,
        tipoComodidadeId = tipoComodidadeId,
        valor = valor,
        quantidade = quantidade,
        cobranca = cobranca,
        capacidade = capacidade,
        precosOcupantes = precosOcupantes.map { it.toDomain() },
    )
}

/** Hidrata um `Passageiro` de domínio a partir do snapshot do formulário. */
internal fun PaymentPassageiroPayload.toPassageiroDomain(): Passageiro {
    val tipo = TipoDocumento.entries.firstOrNull { it.id == tipoDocumentoId } ?: TipoDocumento.CPF
    return Passageiro(
        nome = nome,
        cpf = DocumentoMask.digitsOnly(documentoDisplay, tipo),
        telefone = PhoneMask.digitsOnly(telefoneDisplay),
        email = null,
        dataNascimento = parseBirthdate(nascimentoDisplay),
        tipoDocumento = tipo,
    )
}

internal fun List<PassageiroForm>.toPaymentSnapshot(): List<PaymentPassageiroPayload> =
    map { form ->
        PaymentPassageiroPayload(
            tipoDocumentoId = form.tipoDocumento.id,
            documentoDisplay = form.documentoDisplay,
            nome = form.nome,
            telefoneDisplay = form.telefoneDisplay,
            nascimentoDisplay = form.nascimentoDisplay,
            comodo = PaymentComodoPayload(
                id = form.comodo.id,
                numeracao = form.comodo.numeracao,
                nome = form.comodo.nome,
                nomeComodo = form.comodo.nomeComodo,
                tipoComodidadeId = form.comodo.tipoComodidadeId,
                valor = form.comodo.valor,
                quantidade = form.comodo.quantidade,
                cobranca = form.comodo.cobranca,
                capacidade = form.comodo.capacidade,
                precosOcupantes = form.comodo.precosOcupantes.map { it.toPayload() },
            ),
            seguro = form.seguro,
        )
    }

/**
 * Wrapper que viaja pelo nav arg `passengersJson`. Contém a lista de passageiros + os dados do
 * bloco "Dados para Contato" (nome/email/telefone) que viram o `contato` do `NovoPedido`.
 */
@Serializable
internal data class PaymentSalePayload(
    val passageiros: List<PaymentPassageiroPayload>,
    val contato: PaymentContatoPayload,
    val pedidoId: Long? = null,
)

@Serializable
internal data class PaymentContatoPayload(
    val nome: String,
    val email: String,
    val telefoneDisplay: String,
)

internal fun ContatoForm.toSnapshot() = PaymentContatoPayload(
    nome = nome,
    email = email,
    telefoneDisplay = telefoneDisplay,
)

internal val PaymentNavJson: Json = Json { ignoreUnknownKeys = true }


internal fun encodeSaleArg(value: PaymentSalePayload): String {
    val json = PaymentNavJson.encodeToString(PaymentSalePayload.serializer(), value)
    return URLEncoder.encode(json, StandardCharsets.UTF_8.name())
}

internal fun decodeSaleArg(raw: String): PaymentSalePayload {
    val json = URLDecoder.decode(raw, StandardCharsets.UTF_8.name())
    return PaymentNavJson.decodeFromString(PaymentSalePayload.serializer(), json)
}

/** Avoid leaking `PassageiroForm`/`ContatoForm` to TotemNavHost. */
fun buildSaleArg(forms: List<PassageiroForm>, contato: ContatoForm, pedidoId: Long? = null): String =
    encodeSaleArg(
        PaymentSalePayload(
            passageiros = forms.toPaymentSnapshot(),
            contato = contato.toSnapshot(),
            pedidoId = pedidoId,
        )
    )

/** Format `dd/MM/yyyy` (a API espera nesse formato em `data_hora`/`nascimento`). */
internal fun LocalDate.toBackendDate(): String = BirthdateMask.format(this)
