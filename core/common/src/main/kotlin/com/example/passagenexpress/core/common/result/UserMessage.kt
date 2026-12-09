package com.example.passagenexpress.core.common.result

/**
 * Decide se uma mensagem de erro pode ir para o cliente do totem. Erros de regra de negócio do
 * backend (4xx: "O seguro não está disponível…", "Pedido já foi pago.") passam; erros técnicos
 * (5xx, SQL, exceções, stack traces, falhas de rede/parse) não — a tela mostra a mensagem
 * amigável do contexto e o original vai para o log.
 */
object UserMessage {

    /** Padrões típicos de erro técnico vazando do backend (Laravel/MySQL) ou do cliente HTTP. */
    private val Tecnico = Regex(
        listOf(
            "SQLSTATE", "\\bSQL\\b", "constraint", "Integrity", "Exception", "stack ?trace",
            "Stacktrace", "Traceback", "\\.php\\b", "#\\d+ /", "\\bat [\\w.$]+\\(", "Undefined (index|variable|array key|property|offset|method)",
            "Call to (a )?(undefined|member function)", "syntax error", "Unexpected JSON", "JsonDecoding",
            "Unable to resolve host", "Failed to connect", "timeout", "ECONN", "Connection (refused|reset)",
            "Duplicate entry", "foreign key", "Deadlock", "Lock wait", "Server Error", "Bad Gateway",
            "Service Unavailable", "Gateway Time-?out", "Internal Server", "null pointer", "NullPointer",
            "Too few arguments", "X-API-KEY", "token (de API|fornecido|inv[aá]lido)", "Unauthenticated", "must be of type", "Class \"", "Attempt to read property", "Illuminate\\\\",
        ).joinToString("|"),
        RegexOption.IGNORE_CASE,
    )

    /** Mensagem parece erro técnico (não deve ser mostrada ao cliente). */
    fun pareceTecnica(mensagem: String?): Boolean {
        if (mensagem.isNullOrBlank()) return false
        // Mensagens muito longas ou com várias linhas costumam ser dumps/stack traces.
        if (mensagem.length > 300 || mensagem.count { it == '\n' } >= 3) return true
        return Tecnico.containsMatchIn(mensagem)
    }

    /**
     * Mensagem que pode ir para o cliente, ou null quando o original não deve aparecer (5xx ou
     * técnica) — aí a tela usa o texto amigável do contexto.
     *
     * @param httpCode status HTTP, quando houver; 5xx nunca é exibido.
     */
    fun paraCliente(mensagem: String?, httpCode: Int? = null): String? {
        if (mensagem.isNullOrBlank()) return null
        if (httpCode != null && httpCode >= 500) return null
        if (pareceTecnica(mensagem)) return null
        return mensagem.trim()
    }

    /** Recusa do banco emissor / gateway (cartão negado, Pix recusado). */
    fun ehRecusaDePagamento(mensagem: String?): Boolean {
        if (mensagem.isNullOrBlank()) return false
        return Regex("recusad|negad|n[aã]o autorizad|denied|rejected|declined|insufficient|saldo insuficiente", RegexOption.IGNORE_CASE)
            .containsMatchIn(mensagem)
    }
}
