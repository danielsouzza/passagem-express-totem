package com.example.passagenexpress.core.domain.validation

/**
 * Validação de telefone brasileiro (passageiro do barco e do ônibus), só dígitos com DDD:
 *  - DDD precisa existir no plano de numeração da Anatel;
 *  - 11 dígitos = celular, o número começa com 9;
 *  - 10 dígitos = fixo, o número começa com 2 a 5;
 *  - rejeita sequências repetidas (11 99999-9999 passa; 9999999999 não).
 */
object TelefoneBr {

    private val DDDS: Set<Int> = setOf(
        11, 12, 13, 14, 15, 16, 17, 18, 19,
        21, 22, 24, 27, 28,
        31, 32, 33, 34, 35, 37, 38,
        41, 42, 43, 44, 45, 46, 47, 48, 49,
        51, 53, 54, 55,
        61, 62, 63, 64, 65, 66, 67, 68, 69,
        71, 73, 74, 75, 77, 79,
        81, 82, 83, 84, 85, 86, 87, 88, 89,
        91, 92, 93, 94, 95, 96, 97, 98, 99,
    )

    /** Aceita com ou sem máscara ("(92) 99123-4567" ou "92991234567"). */
    fun valido(telefone: String): Boolean {
        val d = telefone.filter(Char::isDigit)
        if (d.length !in 10..11) return false
        if (d.all { it == d[0] }) return false
        val ddd = d.substring(0, 2).toInt()
        if (ddd !in DDDS) return false
        val numero = d.substring(2)
        if (numero.all { it == numero[0] }) return false
        return when (d.length) {
            11 -> numero[0] == '9'
            else -> numero[0] in '2'..'5'
        }
    }
}
