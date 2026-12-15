package com.example.passagenexpress.core.data.remote.dto

import com.example.passagenexpress.core.data.remote.parse.parseLocalDateTime
import com.example.passagenexpress.core.data.remote.parse.parseDecimal
import com.example.passagenexpress.core.domain.model.PassagemPedido
import com.example.passagenexpress.core.domain.model.Pedido
import com.example.passagenexpress.core.domain.model.PedidoStatus
import com.example.passagenexpress.core.domain.repository.NovoPedido
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDateTime

@Serializable
data class PedidoDto(
    val id: Long,
    val status: String? = null,
    @SerialName("total_passagens") val totalPassagens: String? = null,
    @SerialName("total_taxas") val totalTaxas: String? = null,
    /** `Pedido::valorCobrado()`: o que o cliente paga, com seguro e taxa de serviço. */
    val total: String? = null,
    @SerialName("valor_seguro") val valorSeguro: String? = null,
    @SerialName("valor_taxa_servico") val valorTaxaServico: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    /** Por perna: `seguro` oferecido e `taxa_servico` cobrada (null = não oferece/não cobra). */
    @SerialName("passagens_agrupadas") val passagensAgrupadas: List<PedidoGrupoDto> = emptyList(),
    /** Aviso do `POST /api/pedidos` quando o servidor ajusta o valor de um ocupante de camarote. */
    val warning: String? = null,
)

@Serializable
data class PedidoGrupoDto(
    val seguro: SeguroOfertaDto? = null,
    @SerialName("taxa_servico") val taxaServico: TaxaServicoDto? = null,
)

// Valores do pedido vêm como número JSON (ex.: 123.45): parseDecimal preserva o ponto decimal.
fun PedidoDto.toDomain(): Pedido = Pedido(
    id = id,
    status = parsePedidoStatus(status),
    totalPassagens = totalPassagens.parseDecimal(),
    totalTaxas = totalTaxas.parseDecimal(),
    total = total.parseDecimal(),
    criadoEm = createdAt.parseLocalDateTime() ?: LocalDateTime.now(),
    valorSeguro = valorSeguro.parseDecimal(),
    valorTaxaServico = valorTaxaServico.parseDecimal(),
    seguroOferta = passagensAgrupadas.firstNotNullOfOrNull { it.seguro }?.toDomain(),
    warning = warning?.trim()?.takeIf { it.isNotEmpty() },
)

/**
 * Resposta de `GET api/pedidos/{id}/status`. Quando `status == "Pago"`, o backend devolve
 * o pedido completo, incluindo `passagens_agrupadas[].passagem_pedidos[]` — de onde sai o
 * `passageiro_viagem_id` de cada passagem (usado na rota `bilhete-mapeado`). Só lemos o que
 * interessa; o resto do pedido é ignorado (ignoreUnknownKeys).
 */
@Serializable
data class StatusResponseDto(
    val status: String? = null,
    @SerialName("passagens_agrupadas") val passagensAgrupadas: List<PassagemAgrupadaDto> = emptyList(),
)

@Serializable
data class PassagemAgrupadaDto(
    @SerialName("passagem_pedidos") val passagemPedidos: List<PassagemPedidoDto> = emptyList(),
)

@Serializable
data class PassagemPedidoDto(
    val id: Long? = null,
    // É este o id da rota `passagens/{id}/bilhete-mapeado` (ex.: 1994111), não o `id` do
    // passagem_pedido (ex.: 128675) — usar o `id` buscaria o bilhete de OUTRA passagem, então
    // não há fallback. 0 = ausente.
    @SerialName("passageiro_viagem_id") val passageiroViagemId: Long? = null,
    val passageiro: PassageiroRefDto? = null,
    /** `titular` | `acompanhante` | `excedente` no camarote; null fora dele. */
    @SerialName("tipo_ocupante") val tipoOcupante: String? = null,
    @SerialName("posicao_no_comodo") val posicaoNoComodo: Int? = null,
)

@Serializable
data class PassageiroRefDto(
    val nome: String? = null,
)

/**
 * Extrai as passagens (com `passageiro_viagem_id`) da resposta de status quando pago. Passagens
 * sem `passageiro_viagem_id` válido (null/0) são ignoradas.
 */
fun StatusResponseDto.toPassagens(): List<PassagemPedido> =
    passagensAgrupadas
        .flatMap { it.passagemPedidos }
        .mapNotNull { pp ->
            // Nunca usar `data.contato.passageiro_viagem_id` (vem "0"); só o da passagem.
            val pvId = pp.passageiroViagemId?.takeIf { it > 0 } ?: return@mapNotNull null
            PassagemPedido(id = pvId, passageiroNome = pp.passageiro?.nome.orEmpty())
        }

fun parsePedidoStatus(raw: String?): PedidoStatus = when (raw?.lowercase()) {
    "pago", "approved", "aprovado" -> PedidoStatus.Pago
    "cancelado", "cancelled" -> PedidoStatus.Cancelado
    "expirado", "expired" -> PedidoStatus.Expirado
    else -> PedidoStatus.Aberto
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class CriarPedidoRequestDto(
    @SerialName("pedido_id") val pedidoId: Long? = null,
    val trecho: Long,
    val viagem: Long,
    @SerialName("data_hora") val dataHora: String,
    @SerialName("total_passagems") val totalPassagens: Double,
    @SerialName("total_taxas") val totalTaxas: Double,
    val total: Double,
    val origem: Int = 3,
    val contato: ContatoRequestDto,
    val dataComodos: List<DataComodoRequestDto>,
    // Origem da venda (Agência Express). Nulos são OMITIDOS do body — igual ao site, onde
    // `undefined` some no JSON.stringify — pra não mandar `"agente": null` a backends que
    // ainda não conhecem o campo.
    @EncodeDefault(EncodeDefault.Mode.NEVER) val agente: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val qr: String? = null,
)

@Serializable
data class ContatoRequestDto(
    val nome: String,
    val email: String? = null,
    val telefone: String,
    val document: String,
    @SerialName("tipo_doc") val tipoDoc: Int,
    val nascimento: String? = null,
    @SerialName("data_nascimento") val dataNascimento: String? = null,
)

@Serializable
data class DataComodoRequestDto(
    val nome: String,
    val document: String,
    val telefone: String,
    @SerialName("tipo_doc") val tipoDoc: Int,
    val nascimento: String? = null,
    @SerialName("data_nascimento") val dataNascimento: String? = null,
    val comodo: Long,
    @SerialName("tipo_comodidade") val tipoComodidade: Long,
    val embarque: Double,
    val valor: Double,
    @SerialName("desconto_id") val descontoId: Long? = null,
    @SerialName("comodo_relacionado") val comodoRelacionado: Long? = null,
    @SerialName("comodos_filhos") val comodosFilhos: Int = 1,
    @SerialName("qtd_comodos_filhos") val qtdComodosFilhos: Int = 1,
    val isContact: Boolean = false,
    /** Contratar o seguro da perna para este passageiro (o valor é calculado pelo backend). */
    val seguro: Boolean = false,
)

fun NovoPedido.toDto(agente: String? = null, qr: String? = null): CriarPedidoRequestDto = CriarPedidoRequestDto(
    agente = agente,
    qr = qr,
    pedidoId = pedidoId,
    trecho = trechoId,
    viagem = viagemId,
    dataHora = dataHora,
    totalPassagens = totalPassagens,
    totalTaxas = totalTaxas,
    total = total,
    origem = origem,
    contato = ContatoRequestDto(
        nome = contato.nome,
        email = contato.email,
        telefone = contato.telefone,
        document = contato.cpf,
        tipoDoc = contato.tipoDocumento.id,
        nascimento = contato.dataNascimento?.toString(),
        dataNascimento = contato.dataNascimento?.toString(),
    ),
    dataComodos = itens.map { item ->
        DataComodoRequestDto(
            nome = item.passageiro.nome,
            document = item.passageiro.cpf,
            telefone = item.passageiro.telefone,
            tipoDoc = item.passageiro.tipoDocumento.id,
            nascimento = item.passageiro.dataNascimento?.toString(),
            dataNascimento = item.passageiro.dataNascimento?.toString(),
            comodo = item.comodoId,
            tipoComodidade = item.tipoComodidadeId,
            embarque = item.taxaEmbarque,
            valor = item.valor,
            descontoId = item.descontoId,
            comodoRelacionado = item.comodoRelacionado,
            comodosFilhos = item.comodosFilhos,
            qtdComodosFilhos = item.qtdComodosFilhos,
            isContact = item.isContact,
            seguro = item.seguro,
        )
    },
)
