package com.example.passagenexpress.core.domain.validation

/**
 * Regra única do nome de passageiro/contato (barco e ônibus):
 * - obrigatório;
 * - só letras (acentuadas inclusive), com espaço, apóstrofo e hífen entre partes ("D'Ávila", "Ana-Maria");
 * - ao menos nome e sobrenome (2 palavras), cada um com 2+ letras;
 * - no máximo [MAX_CARACTERES] caracteres (o teclado bloqueia a digitação acima disso).
 *
 * PENDENTE: confirmar o máximo com o backend/BP-e (proposto 60; o ônibus cortava em 80).
 */
object NomePassageiro {
    const val MAX_CARACTERES = 60

    enum class Erro { Obrigatorio, Invalido, Longo }

    /** Tira espaços das pontas e colapsa espaços repetidos. */
    fun normalizar(nome: String): String = nome.trim().replace(Regex("\\s+"), " ")

    fun validar(nome: String): Erro? {
        val limpo = normalizar(nome)
        if (limpo.isEmpty()) return Erro.Obrigatorio
        if (limpo.length > MAX_CARACTERES) return Erro.Longo
        if (!limpo.all { it.isLetter() || it == ' ' || it == '\'' || it == '-' }) return Erro.Invalido
        val partes = limpo.split(' ').filter { it.isNotBlank() }
        if (partes.size < 2) return Erro.Invalido
        val letras = { p: String -> p.count(Char::isLetter) }
        if (letras(partes.first()) < 2 || letras(partes.last()) < 2) return Erro.Invalido
        return null
    }

    fun valido(nome: String): Boolean = validar(nome) == null

    /**
     * O teclado pode acrescentar [c] a [atual]? Bloqueia acima do máximo e caracteres que não
     * entram num nome (dígitos, símbolos). Espaço duplo/no início também é ignorado.
     */
    fun podeDigitar(atual: String, c: Char): Boolean {
        if (atual.length >= MAX_CARACTERES) return false
        return when {
            c.isLetter() -> true
            c == ' ' -> atual.isNotEmpty() && !atual.endsWith(' ')
            c == '\'' || c == '-' -> atual.isNotEmpty() && atual.last().isLetter()
            else -> false
        }
    }
}
