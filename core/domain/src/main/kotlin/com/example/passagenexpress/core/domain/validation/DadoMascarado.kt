package com.example.passagenexpress.core.domain.validation

/**
 * Máscaras para o "É você?" na tela pública do totem (LGPD): o nome aparece inteiro, mas
 * documento e telefone do cadastro só aparecem parcialmente.
 */
object DadoMascarado {
    /**
     * CPF (11 dígitos) → `***.456.789-**`. Outros documentos: só os 3 últimos caracteres ficam
     * visíveis (`*****123`).
     */
    fun documento(doc: String): String {
        val limpo = doc.filter { it.isLetterOrDigit() }
        if (limpo.isEmpty()) return ""
        if (limpo.length == 11 && limpo.all(Char::isDigit)) {
            return "***.${limpo.substring(3, 6)}.${limpo.substring(6, 9)}-**"
        }
        val visiveis = minOf(3, limpo.length / 2)
        return "*".repeat(limpo.length - visiveis) + limpo.takeLast(visiveis)
    }

    /** Telefone → `(**) *****-4321` (só os 4 últimos dígitos). Vazio se não houver telefone. */
    fun telefone(telefone: String): String {
        val digitos = telefone.filter(Char::isDigit)
        if (digitos.length < 8) return ""
        val meio = if (digitos.length >= 11) "*****" else "****"
        return "(**) $meio-${digitos.takeLast(4)}"
    }
}
