package com.example.passagenexpress.core.domain.validation

/**
 * Validação de CPF compartilhada por barco e ônibus (documento do passageiro e CPF do
 * contato/pagador). Mesma regra do `validarCPF` do site: 11 dígitos, rejeita sequências repetidas
 * (111.111.111-11) e confere os dois dígitos verificadores.
 */
object Cpf {
    const val DIGITOS = 11

    /** Aceita com ou sem máscara ("529.982.247-25" ou "52998224725"). */
    fun valido(cpf: String): Boolean {
        val d = cpf.filter(Char::isDigit)
        // Com máscara, só pontuação é tolerada: qualquer outro caractere invalida.
        if (cpf.any { !it.isDigit() && it != '.' && it != '-' && it != ' ' }) return false
        if (d.length != DIGITOS || d.all { it == d[0] }) return false
        val n = d.map { it - '0' }
        val d1 = (0 until 9).sumOf { n[it] * (10 - it) }.let { (it * 10 % 11) % 10 }
        val d2 = (0 until 10).sumOf { n[it] * (11 - it) }.let { (it * 10 % 11) % 10 }
        return d1 == n[9] && d2 == n[10]
    }
}
