package com.example.passagenexpress.core.domain.model

/**
 * Espelho do map JSON retornado por `GET passagens/{passageiro_viagem_id}/bilhete-mapeado`.
 * É a mesma estrutura que o sistema web envia pra impressora térmica — o totem monta os
 * bytes ESC/POS a partir daqui. Todos os campos textuais já vêm formatados pelo backend
 * (valores em "121,00", datas em dd/MM/yy etc.), então o app só posiciona/imprime.
 */
data class BilheteMapeado(
    /** URL da logomarca da empresa (`.../storage/logomarcas/...png`); impressa no topo. Pode vir nula. */
    val logo: String?,
    val agencia: BilheteAgencia,
    val empresa: BilheteEmpresa,
    val embarcacao: BilheteEmbarcacao,
    val trecho: BilheteTrecho,
    val viagem: BilheteViagem,
    val embarque: BilheteEmbarque,
    val comodo: String,
    val valores: BilheteValores,
    /** Forma de pagamento -> valor pago (ex.: "Pix" -> "121,00"). */
    val formasPagamento: Map<String, String>,
    val troco: String,
    val passageiros: List<String>,
    val bilhete: String,
    val codigoBarras: String,
    val validacao: String,
    val tributos: String,
    val observacoes: List<String>,
    /** PNG do PDF417 em data URI base64 (`data:image/png;base64,...`); pode vir nulo. */
    val pdf417: String?,
    /** Aviso de emissão em homologação ("EMITIDA EM HOMOLOGAÇÃO - SEM VALIDADE"); vazio em produção. */
    val homologacao: String = "",
    /** Voucher de parceiro que acompanha o bilhete (item `tipo: "voucher"` da resposta); impresso depois. */
    val voucher: BilheteVoucher? = null,
    /** `"onibus"` no bilhete de ônibus (escolhe o layout do DABPE rodoviário); vazio no barco. */
    val tipo: String = "",
    /** "COMPRADOR: DOC ... - NOME" (ônibus). */
    val comprador: String = "",
    /** "TIPO DE DESCONTO: ..." — só quando a viação aplicou desconto (ônibus). */
    val convenio: String = "",
    /** Bloco `retorno` do BP-e: consulta, chave de acesso e avisos fiscais. */
    val retorno: BilheteRetorno = BilheteRetorno(),
    /** Conteúdo do QR do BP-e (consulta SEFAZ); só quando o BP-e foi autorizado. */
    val qrcode: String = "",
    /** Conteúdo do QR de embarque (Monitriip), lido na rodoviária/ônibus. */
    val qrcodeEmbarque: String = "",
    /** Dados brutos do ônibus (prefixo, plataforma, classe...). Null no barco. */
    val onibus: BilheteOnibusInfo? = null,
    /** Rastreio da embarcação (barco). Null quando a embarcação não é rastreável. */
    val rastreio: BilheteRastreio? = null,
) {
    val ehOnibus: Boolean get() = tipo.equals("onibus", ignoreCase = true)
}

/** Rastreio da embarcação: código e URL completa (conteúdo do QR). */
data class BilheteRastreio(
    val codigo: String = "",
    val url: String = "",
    /** "Acompanhe a embarcação em <url de exibição>, código de rastreio: <código>". */
    val texto: String = "",
)

/** Bloco `retorno` do BP-e (barco e ônibus). Campos vazios quando o backend não manda. */
data class BilheteRetorno(
    val consulta: String = "",
    /** Chave de acesso de 44 dígitos. */
    val chaveAcesso: String = "",
    /** Aviso de homologação ("EMITIDO EM AMBIENTE DE HOMOLOGAÇÃO..."). */
    val ambiente: String = "",
    /** Aviso de contingência. */
    val contingencia: String = "",
)

/** Objeto `onibus` do bilhete mapeado de ônibus. */
data class BilheteOnibusInfo(
    val prefixo: String = "",
    val plataforma: String = "",
    val linha: String = "",
    val classe: String = "",
    val tipoServico: String = "",
)

/**
 * Item de `GET api/onibus/pedidos/{id}/bilhete-mapeado`: um por poltrona/trecho. [bilhete] é null
 * enquanto o BP-e do item não saiu na ClickBus ([pronto] = false).
 */
data class BilheteOnibusItem(
    val itemId: Long,
    val pronto: Boolean,
    val bilhete: BilheteMapeado?,
)

/**
 * Voucher de parceiro devolvido junto do bilhete em `bilhete-mapeado` (item com `"tipo": "voucher"`).
 * Opcional; impresso em seguida ao bilhete, num corte próprio.
 */
data class BilheteVoucher(
    /** Nome do parceiro. */
    val parceiro: String,
    val codigo: String,
    /** Nome do passageiro. */
    val passageiro: String,
    val trecho: String,
    val data: String,
    val nbpe: String,
    /** Código de barras: imagem em data URI (`data:image/...`) ou o texto do código. */
    val barcode: String,
    val parceiroEndereco: String = "",
    val parceiroTelefone: String = "",
    val passageiroDoc: String = "",
)

data class BilheteAgencia(
    val cnpj: String,
    val nome: String,
    val endereco: String,
    val endereco1: String,
    val endereco2: String,
)

data class BilheteEmpresa(
    val nome: String,
    val cnpjCpf: String,
    val ie: String,
    val endereco: String,
    val endereco1: String,
    val endereco2: String,
)

data class BilheteEmbarcacao(
    val nome: String,
)

data class BilheteTrecho(
    val portoOrigem: String,
    val municipioOrigem: String,
    val municipioDestino: String,
    /** Terminal de destino (ônibus); vazio no barco. */
    val portoDestino: String = "",
)

data class BilheteViagem(
    val linha: String,
    val tipo: String,
)

data class BilheteEmbarque(
    val data: String,
    val horario: String,
    val observacao: String,
)

/**
 * Valores do bilhete na ordem em que o backend manda (`Impressora::valoresDoBilhete`): as linhas
 * dinâmicas (`tarifa`, `taxaEmbarque`, `taxaAdicional`, `seguro`, `SVI`, `...Adicionais`, ...) e
 * depois os totais. Linhas novas do backend aparecem sem mudar o app.
 */
data class BilheteValores(
    /** Linhas de composição do valor, na ordem recebida (sem os totais). */
    val linhas: List<BilheteLinhaValor>,
    val valorTotal: String,
    val desconto: String,
    val valorAPagar: String,
) {
    /** Valor de uma linha pela chave do backend (ex.: "tarifa", "seguro", "SVI"); vazio se ausente. */
    fun valor(chave: String): String = linhas.firstOrNull { it.chave == chave }?.valor.orEmpty()

    companion object {
        /** Chaves de totais que o backend manda junto das linhas, no mesmo objeto `valores`. */
        val ChavesDeTotal: Set<String> = setOf("valorTotal", "desconto", "valorAPagar")
    }
}

/** Uma linha de valor do bilhete: chave do backend, rótulo impresso e valor já formatado ("121,00"). */
data class BilheteLinhaValor(
    val chave: String,
    val valor: String,
) {
    /** Rótulo impresso. "SVI" (Serviços de Venda Integrada) sai como "Taxa de serviço". */
    val rotulo: String get() = rotuloDaChave(chave)

    /** Valor zerado ("0,00", "0.00", "0")? Usado pra omitir linhas acessórias sem valor. */
    val zerada: Boolean get() = valor.any { it.isDigit() } && valor.filter { it.isDigit() }.all { it == '0' }

    /** Tarifa e taxa de embarque são a base do bilhete: sempre impressas, mesmo zeradas. */
    val obrigatoria: Boolean get() = chave in Obrigatorias

    companion object {
        private val Obrigatorias = setOf("tarifa", "taxaEmbarque")

        private val Conhecidos = mapOf(
            "tarifa" to "Tarifa",
            "taxaEmbarque" to "Taxa de Embarque",
            "taxaAdicional" to "Taxa Adicional",
            "seguro" to "Seguro",
            "SVI" to "Taxa de serviço",
            "taxaEmbarqueAdicionais" to "Taxa de Embarque Adicionais",
            "seguroAdicionais" to "Seguro Adicionais",
            "SVI Adicionais" to "Taxa de serviço Adicionais",
            "pedagio" to "Pedágio",
            "outros" to "Outros",
        )

        /** Rótulo de uma chave; desconhecida vira texto legível ("taxaPortuaria" → "Taxa Portuaria"). */
        fun rotuloDaChave(chave: String): String = Conhecidos[chave]
            ?: chave.replace(Regex("([a-z])([A-Z])"), "$1 $2")
                .replaceFirstChar { it.uppercaseChar() }
    }
}
