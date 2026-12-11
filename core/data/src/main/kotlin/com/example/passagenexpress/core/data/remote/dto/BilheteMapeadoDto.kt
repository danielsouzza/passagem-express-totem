package com.example.passagenexpress.core.data.remote.dto

import com.example.passagenexpress.core.domain.model.BilheteAgencia
import com.example.passagenexpress.core.domain.model.BilheteEmbarcacao
import com.example.passagenexpress.core.domain.model.BilheteEmbarque
import com.example.passagenexpress.core.domain.model.BilheteEmpresa
import com.example.passagenexpress.core.domain.model.BilheteMapeado
import com.example.passagenexpress.core.domain.model.BilheteOnibusInfo
import com.example.passagenexpress.core.domain.model.BilheteOnibusItem
import com.example.passagenexpress.core.domain.model.BilheteRastreio
import com.example.passagenexpress.core.domain.model.BilheteRetorno
import com.example.passagenexpress.core.domain.model.BilheteTrecho
import com.example.passagenexpress.core.domain.model.BilheteLinhaValor
import com.example.passagenexpress.core.domain.model.BilheteValores
import com.example.passagenexpress.core.domain.model.BilheteViagem
import com.example.passagenexpress.core.domain.model.BilheteVoucher
import com.example.passagenexpress.core.network.json.NetworkJson
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Item "bilhete" da resposta de `GET passagens/{id}/bilhete-mapeado` (ver [parseBilheteMapeado]). Os textos já vêm formatados pelo
 * backend. `formasPagamento` é um map `{ "Pix": 121 }` — mas, pelo quirk do backend
 * (map vazio vira `[]`), é tipado como [JsonElement] e normalizado em [toDomain].
 */
@Serializable
data class BilheteMapeadoDto(
    val logo: String? = null,
    val agencia: BilheteAgenciaDto? = null,
    val empresa: BilheteEmpresaDto? = null,
    val embarcacao: BilheteEmbarcacaoDto? = null,
    val trecho: BilheteTrechoDto? = null,
    val viagem: BilheteViagemDto? = null,
    val embarque: BilheteEmbarqueDto? = null,
    val comodo: String? = null,
    /** Objeto ordenado `chave → valor formatado` (linhas dinâmicas + totais); ver [toBilheteValores]. */
    val valores: JsonElement? = null,
    val formasPagamento: JsonElement? = null,
    val troco: String? = null,
    val passageiros: List<String> = emptyList(),
    val bilhete: String? = null,
    val codigoBarras: String? = null,
    val validacao: String? = null,
    val tributos: String? = null,
    val observacoes: List<String> = emptyList(),
    val pdf417: String? = null,
    val homologacao: String? = null,
    /**
     * Barco: presente só nos itens que não são o bilhete (ex.: `"voucher"`); o bilhete não tem `tipo`.
     * Ônibus: sempre `"onibus"`.
     */
    val tipo: String? = null,
    // --- Barco e ônibus ---
    val retorno: BilheteRetornoDto? = null,
    val qrcode: String? = null,
    // --- Só no barco: presente quando a embarcação é rastreável ---
    val rastreio: BilheteRastreioDto? = null,
    // --- Só no bilhete de ônibus (`api/onibus/pedidos/{id}/bilhete-mapeado`) ---
    val comprador: String? = null,
    val convenio: String? = null,
    val qrcodeEmbarque: String? = null,
    val onibus: BilheteOnibusInfoDto? = null,
)

@Serializable
data class BilheteRastreioDto(
    val codigo: String? = null,
    val url: String? = null,
    val texto: String? = null,
)

@Serializable
data class BilheteRetornoDto(
    val consulta: String? = null,
    @SerialName("chave_acesso") val chaveAcesso: String? = null,
    val ambiente: String? = null,
    val contingencia: String? = null,
)

@Serializable
data class BilheteOnibusInfoDto(
    val prefixo: String? = null,
    val plataforma: String? = null,
    val linha: String? = null,
    val classe: String? = null,
    val tipoServico: String? = null,
)

/** Item de `GET api/onibus/pedidos/{id}/bilhete-mapeado` (um por poltrona/trecho). */
@Serializable
data class BilheteOnibusItemDto(
    @SerialName("item_id") val itemId: Long,
    val pronto: Boolean = false,
    val mapa: BilheteMapeadoDto? = null,
)

fun BilheteOnibusItemDto.toDomain(): BilheteOnibusItem = BilheteOnibusItem(
    itemId = itemId,
    pronto = pronto && mapa != null,
    bilhete = mapa?.toDomain(),
)

/**
 * Item `{"tipo": "voucher", ...}` da resposta de `bilhete-mapeado` (voucher de parceiro).
 * O backend (`Impressora::mapearVoucherBPe`) manda `parceiro` como objeto
 * `{nome, endereco, telefone, site}` e `passageiro` como `{nome, doc}`; versões antigas mandavam
 * texto. Por isso esses campos são lidos como [JsonElement] e aceitam os dois formatos.
 */
@Serializable
data class BilheteVoucherDto(
    val tipo: String? = null,
    val parceiro: JsonElement? = null,
    val codigo: String? = null,
    val passageiro: JsonElement? = null,
    val trecho: String? = null,
    val data: String? = null,
    val nbpe: JsonElement? = null,
    val barcode: String? = null,
)

@Serializable
data class BilheteAgenciaDto(
    val cnpj: String? = null,
    val nome: String? = null,
    val endereco: String? = null,
    @SerialName("endereco_1") val endereco1: String? = null,
    @SerialName("endereco_2") val endereco2: String? = null,
)

@Serializable
data class BilheteEmpresaDto(
    val nome: String? = null,
    @SerialName("cnpj_cpf") val cnpjCpf: String? = null,
    val ie: String? = null,
    val endereco: String? = null,
    @SerialName("endereco_1") val endereco1: String? = null,
    @SerialName("endereco_2") val endereco2: String? = null,
)

@Serializable
data class BilheteEmbarcacaoDto(val nome: String? = null)

@Serializable
data class BilheteTrechoDto(
    val portoOrigem: String? = null,
    val portoDestino: String? = null,
    val municipioOrigem: String? = null,
    val municipioDestino: String? = null,
)

@Serializable
data class BilheteViagemDto(
    val linha: String? = null,
    val tipo: String? = null,
)

@Serializable
data class BilheteEmbarqueDto(
    val data: String? = null,
    val horario: String? = null,
    val observacao: String? = null,
)

fun BilheteMapeadoDto.toDomain(): BilheteMapeado = BilheteMapeado(
    logo = logo?.takeIf { it.isNotBlank() },
    agencia = BilheteAgencia(
        cnpj = agencia?.cnpj.orEmpty(),
        nome = agencia?.nome.orEmpty(),
        endereco = agencia?.endereco.orEmpty(),
        endereco1 = agencia?.endereco1.orEmpty(),
        endereco2 = agencia?.endereco2.orEmpty(),
    ),
    empresa = BilheteEmpresa(
        nome = empresa?.nome.orEmpty(),
        cnpjCpf = empresa?.cnpjCpf.orEmpty(),
        ie = empresa?.ie.orEmpty(),
        endereco = empresa?.endereco.orEmpty(),
        endereco1 = empresa?.endereco1.orEmpty(),
        endereco2 = empresa?.endereco2.orEmpty(),
    ),
    embarcacao = BilheteEmbarcacao(nome = embarcacao?.nome.orEmpty()),
    trecho = BilheteTrecho(
        portoOrigem = trecho?.portoOrigem.orEmpty(),
        municipioOrigem = trecho?.municipioOrigem.orEmpty(),
        municipioDestino = trecho?.municipioDestino.orEmpty(),
        portoDestino = trecho?.portoDestino.orEmpty(),
    ),
    viagem = BilheteViagem(
        linha = viagem?.linha.orEmpty(),
        tipo = viagem?.tipo.orEmpty(),
    ),
    embarque = BilheteEmbarque(
        data = embarque?.data.orEmpty(),
        horario = embarque?.horario.orEmpty(),
        observacao = embarque?.observacao.orEmpty(),
    ),
    comodo = comodo.orEmpty(),
    valores = valores.toBilheteValores(),
    formasPagamento = formasPagamento.toStringMap(),
    troco = troco.orEmpty(),
    passageiros = passageiros,
    bilhete = bilhete.orEmpty(),
    codigoBarras = codigoBarras.orEmpty(),
    validacao = validacao.orEmpty(),
    tributos = tributos.orEmpty(),
    observacoes = observacoes,
    pdf417 = pdf417?.takeIf { it.isNotBlank() },
    homologacao = homologacao.orEmpty(),
    tipo = tipo.orEmpty(),
    comprador = comprador.orEmpty(),
    convenio = convenio.orEmpty(),
    retorno = BilheteRetorno(
        consulta = retorno?.consulta.orEmpty(),
        chaveAcesso = retorno?.chaveAcesso.orEmpty(),
        ambiente = retorno?.ambiente.orEmpty(),
        contingencia = retorno?.contingencia.orEmpty(),
    ),
    qrcode = qrcode.orEmpty(),
    qrcodeEmbarque = qrcodeEmbarque.orEmpty(),
    rastreio = rastreio?.takeUnless { it.url.isNullOrBlank() }?.let {
        BilheteRastreio(codigo = it.codigo.orEmpty(), url = it.url.orEmpty(), texto = it.texto.orEmpty())
    },
    onibus = onibus?.let {
        BilheteOnibusInfo(
            prefixo = it.prefixo.orEmpty(),
            plataforma = it.plataforma.orEmpty(),
            linha = it.linha.orEmpty(),
            classe = it.classe.orEmpty(),
            tipoServico = it.tipoServico.orEmpty(),
        )
    },
)

fun BilheteVoucherDto.toDomain(): BilheteVoucher = BilheteVoucher(
    parceiro = parceiro.campo("nome"),
    parceiroEndereco = parceiro.campo("endereco", soObjeto = true),
    parceiroTelefone = parceiro.campo("telefone", soObjeto = true),
    codigo = codigo.orEmpty(),
    passageiro = passageiro.campo("nome"),
    passageiroDoc = passageiro.campo("doc", soObjeto = true),
    trecho = trecho.orEmpty(),
    data = data.orEmpty(),
    nbpe = nbpe.texto(),
    barcode = barcode.orEmpty(),
)

/** Texto de um primitivo JSON (string ou número); objeto, array e null viram "". */
private fun JsonElement?.texto(): String =
    (this as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content.orEmpty()

/**
 * Campo [chave] quando o elemento é objeto. Se for texto puro (formato antigo), devolve o próprio
 * texto, a menos que [soObjeto] (campos que só existem no formato novo).
 */
private fun JsonElement?.campo(chave: String, soObjeto: Boolean = false): String = when (this) {
    is JsonObject -> this[chave].texto()
    else -> if (soObjeto) "" else texto()
}

/**
 * Corpo de `GET passagens/{id}/bilhete-mapeado` (sem envelope). O backend atual devolve um ARRAY
 * `[bilhete, voucher?]`: o bilhete é o item SEM `tipo`; o voucher (opcional) tem `"tipo": "voucher"`
 * e vai anexado ao bilhete pra ser impresso depois dele. Backend antigo devolvia o bilhete como
 * objeto puro — também aceito.
 */
fun parseBilheteMapeado(body: JsonElement, json: Json = NetworkJson): BilheteMapeado {
    val itens: List<JsonObject> = when (body) {
        is JsonArray -> body.filterIsInstance<JsonObject>()
        is JsonObject -> listOf(body)
        else -> emptyList()
    }
    val bilheteObj = itens.firstOrNull { it.tipo() == null }
        ?: throw IllegalArgumentException("bilhete-mapeado sem item de bilhete (itens=${itens.size})")
    // Voucher é acessório: formato inesperado não pode impedir a impressão do bilhete.
    val voucher = itens.firstOrNull { it.tipo().equals("voucher", ignoreCase = true) }
        ?.let { item ->
            runCatching { json.decodeFromJsonElement(BilheteVoucherDto.serializer(), item).toDomain() }
                .onFailure { e -> runCatching { android.util.Log.w("BilheteMapeado", "Voucher ignorado: formato inesperado", e) } }
                .getOrNull()
        }
    return json.decodeFromJsonElement(BilheteMapeadoDto.serializer(), bilheteObj)
        .toDomain()
        .copy(voucher = voucher)
}

/** `tipo` do item; ausente, null ou vazio = é o bilhete. */
private fun JsonObject.tipo(): String? =
    (this["tipo"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content?.takeIf { it.isNotBlank() }

/**
 * `valores` do bilhete-mapeado: as chaves de linha (tarifa, taxaEmbarque, taxaAdicional, seguro,
 * SVI, ...Adicionais) na ordem recebida, e os totais (valorTotal, desconto, valorAPagar) à parte.
 * Linhas com valor vazio são descartadas.
 */
internal fun JsonElement?.toBilheteValores(): BilheteValores {
    val mapa = toStringMap()
    return BilheteValores(
        linhas = mapa
            .filterKeys { it !in BilheteValores.ChavesDeTotal }
            .filterValues { it.isNotBlank() }
            .map { (chave, valor) -> BilheteLinhaValor(chave, valor) },
        valorTotal = mapa["valorTotal"].orEmpty(),
        desconto = mapa["desconto"].orEmpty(),
        valorAPagar = mapa["valorAPagar"].orEmpty(),
    )
}

/**
 * Aceita JsonObject (`{"Pix": 121}`) e ignora `[]`/null (map vazio do backend). Valores numéricos
 * (ex.: `100` ou `100.5`) são formatados como moeda pt-BR ("100,00" / "1.234,50") pra alinhar com
 * os demais valores do bilhete; valores que já vêm como string são mantidos como estão.
 */
private fun JsonElement?.toStringMap(): Map<String, String> {
    val obj = this as? JsonObject ?: return emptyMap()
    return obj.mapValues { (_, value) ->
        val prim = value as? JsonPrimitive ?: return@mapValues value.toString()
        when {
            prim.isString -> prim.content
            else -> prim.content.toDoubleOrNull()?.let { formatBrMoney(it) } ?: prim.content
        }
    }
}

private val brMoneyFormat: DecimalFormat =
    DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.forLanguageTag("pt-BR")))

private fun formatBrMoney(value: Double): String = brMoneyFormat.format(value)
