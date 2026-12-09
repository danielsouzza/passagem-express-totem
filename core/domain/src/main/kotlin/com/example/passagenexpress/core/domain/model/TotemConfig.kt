package com.example.passagenexpress.core.domain.model

data class TotemConfig(
    val subdomain: String,
    val portoId: Long,
    val portoSlug: String,
    val portoNome: String,
    val municipioCodigo: String,
    val municipioNome: String,
    val defaultLanguage: AppLanguage,
    val setupComplete: Boolean,
    /** VID/PID da impressora USB escolhida no setup; null = não configurada. */
    val printerVendorId: Int? = null,
    val printerProductId: Int? = null,
    /** Largura da bobina da impressora (define colunas/dots do bilhete). Default 58mm. */
    val printerPaperWidth: PaperWidth = PaperWidth.MM58,
    /** PIN do operador para acessar as configurações; vazio = não definido (totens antigos). */
    val operatorPin: String = "",
    /** Embarcação onde o totem está a bordo; null = não vinculado (não filtra viagens). */
    val embarcacaoId: Long? = null,
    val embarcacaoNome: String = "",
    /** `is_super` de `api/empresa/tema` — empresa/agência "super" usa meios de pagamento próprios. */
    val isSuper: Boolean = false,
    /**
     * Código do agente que fica com a venda (`agente` no corpo do pedido). Vazio = totem não é
     * tratado como agente e o campo não é enviado. Equivale ao `?agente=` do QR no site.
     */
    val agente: String = "",
    /**
     * Identificador fixo deste totem como origem da venda (`qr` no corpo do pedido), ex.:
     * `TOTEM-PORTO-MANAUS-01`. Vazio = não enviado. Equivale ao `?qr=` do QR no site.
     */
    val origemQr: String = "",
    /** Modalidades vendidas. Default só hidroviário — totens antigos continuam idênticos. */
    val modalidades: Set<Modalidade> = setOf(Modalidade.Hidroviario),
    /** Terminal rodoviário de origem fixo do totem (slug usado em `from` na busca de ônibus). */
    val terminalSlug: String = "",
    val terminalNome: String = "",
    /**
     * Meios de pagamento ligados pelo operador em cada modalidade. Modalidade ausente = padrão
     * (todos os que o fluxo suporta). Leia sempre por [metodosPagamento], que já filtra/normaliza.
     */
    val metodosPagamentoPorModalidade: Map<Modalidade, Set<MetodoPagamento>> = emptyMap(),
) {
    /** Meios oferecidos ao cliente na [modalidade] (nunca vazio; ver [MetodoPagamento.efetivos]). */
    fun metodosPagamento(modalidade: Modalidade): Set<MetodoPagamento> =
        MetodoPagamento.efetivos(modalidade, metodosPagamentoPorModalidade[modalidade])

    val vendeHidroviario: Boolean get() = Modalidade.Hidroviario in modalidades
    val vendeRodoviario: Boolean get() = Modalidade.Rodoviario in modalidades

    /** Hidroviário precisa de porto (totem em terra) ou embarcação (a bordo) pra listar viagens. */
    val hidroviarioConfigurado: Boolean get() = portoSlug.isNotEmpty() || embarcacaoId != null

    /** Rodoviário precisa do terminal de origem. */
    val rodoviarioConfigurado: Boolean get() = terminalSlug.isNotEmpty()

    /**
     * Totem pronto pra vender: setup concluído, ao menos uma modalidade, e cada modalidade ativa
     * com o que ela precisa. Para totens só-hidro equivale à regra antiga (porto ou embarcação).
     */
    val isOperacional: Boolean
        get() = setupComplete && modalidades.isNotEmpty() &&
            (!vendeHidroviario || hidroviarioConfigurado) &&
            (!vendeRodoviario || rodoviarioConfigurado)

    companion object {
        /** Número mínimo de dígitos do PIN de acesso às configurações. */
        const val MinPinLength = 4

        val Empty = TotemConfig(
            subdomain = "",
            portoId = 0L,
            portoSlug = "",
            portoNome = "",
            municipioCodigo = "",
            municipioNome = "",
            defaultLanguage = AppLanguage.PtBr,
            setupComplete = false,
            printerVendorId = null,
            printerProductId = null,
            printerPaperWidth = PaperWidth.MM58,
            operatorPin = "",
            embarcacaoId = null,
            embarcacaoNome = "",
            isSuper = false,
        )
    }
}

enum class AppLanguage(val tag: String) {
    PtBr("pt-BR"),
    EnUs("en-US"),
}

/**
 * Largura da bobina térmica. [columns] = colunas na Fonte A (12 dots/char); [dots] = largura
 * imprimível em pontos a 203dpi. O rendering do bilhete (texto + raster do PDF417/logo) se adapta
 * a partir daqui.
 */
enum class PaperWidth(val columns: Int, val dots: Int) {
    MM58(columns = 32, dots = 384),
    // 42 colunas (não 48): a linha justificada de valores (rótulo + espaços + valor) com 48 estoura
    // a área imprimível do 80mm e o valor quebra pra linha de baixo. 42 é a largura Fonte A segura.
    MM80(columns = 42, dots = 576),
}
