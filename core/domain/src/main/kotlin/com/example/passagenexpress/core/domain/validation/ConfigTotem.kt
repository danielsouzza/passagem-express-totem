package com.example.passagenexpress.core.domain.validation

/**
 * Subdomínio da empresa (multi-tenant) — vai como `?subdomain=` em toda requisição. Regra de
 * rótulo DNS: minúsculas, dígitos e hífen, sem hífen nas pontas. Vazio = totem padrão (válido).
 */
object Subdominio {
    private const val MaxLength = 63
    private val Regex = Regex("^[a-z0-9]([a-z0-9-]*[a-z0-9])?$")

    /** Caractere que pode entrar no campo (já minúsculo). Acento, `ç`, espaço e símbolos ficam de fora. */
    fun aceita(c: Char): Boolean = c in 'a'..'z' || c in '0'..'9' || c == '-'

    fun valido(valor: String): Boolean {
        val v = valor.trim()
        return v.isEmpty() || (v.length <= MaxLength && Regex.matches(v))
    }
}

/**
 * Códigos da origem da venda (`agente` e `qr` do pedido, ex.: `TOTEM-PORTO-MANAUS-01`): maiúsculas
 * sem acento, dígitos, hífen, sublinhado e ponto. Sem espaço.
 */
object CodigoOrigem {
    const val MaxLength = 64

    /** Caractere aceito (já em maiúscula). */
    fun aceita(c: Char): Boolean = c in 'A'..'Z' || c in '0'..'9' || c == '-' || c == '_' || c == '.'
}
