package com.example.passagenexpress.feature.passenger.format

import com.example.passagenexpress.core.domain.model.TipoDocumento
import com.example.passagenexpress.core.domain.validation.Cpf
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Visible mask helpers for the custom numeric keypad. Each helper exposes:
 *  - digitsOnly(display)  → strips formatting back to raw digits (for backend payloads)
 *  - applyMask(digits)    → projects raw digits into the display format the user sees
 *
 * Keeping these as pure top-level objects so the ViewModel can call them without owning
 * any Android dependencies.
 */
object DocumentoMask {
    // Máx. de dígitos por tipo (paridade com tiposDoc do app web).
    private const val CPF_DIGITS = 11
    private const val RG_DIGITS = 15
    private const val TITULO_DIGITS = 12
    private const val PASSAPORTE_DIGITS = 20
    private const val CNH_DIGITS = 11

    private fun maxDigits(tipo: TipoDocumento): Int = when (tipo) {
        TipoDocumento.CPF -> CPF_DIGITS
        TipoDocumento.RG -> RG_DIGITS
        TipoDocumento.TituloEleitor -> TITULO_DIGITS
        TipoDocumento.Passaporte -> PASSAPORTE_DIGITS
        TipoDocumento.CNH -> CNH_DIGITS
    }

    /**
     * Normaliza para o valor "cru" enviado ao backend. Apesar do nome (mantido por compat),
     * Passaporte aceita letras e números (maiúsculos) e RG aceita um 'X' final (dígito
     * verificador de alguns estados). Demais tipos: só dígitos.
     */
    fun digitsOnly(display: String, tipo: TipoDocumento): String = normalize(display, tipo)

    /** O teclado pode inserir [c] no documento do [tipo]? (validação por caractere). */
    fun aceita(c: Char, tipo: TipoDocumento): Boolean = when (tipo) {
        TipoDocumento.Passaporte -> c.isAsciiLetterOrDigit()
        TipoDocumento.RG -> c.isDigit() || c == 'X' || c == 'x'
        else -> c.isDigit()
    }

    private fun Char.isAsciiLetterOrDigit(): Boolean = this in '0'..'9' || this in 'A'..'Z' || this in 'a'..'z'

    private fun normalize(raw: String, tipo: TipoDocumento): String {
        val max = maxDigits(tipo)
        return when (tipo) {
            TipoDocumento.Passaporte -> raw.uppercase().filter { it.isAsciiLetterOrDigit() }.take(max)
            TipoDocumento.RG -> {
                val up = raw.uppercase().filter { it.isDigit() || it == 'X' }
                // 'X' só vale como último caractere: descarta X intermediários.
                val digits = up.filter(Char::isDigit)
                val result = if (up.endsWith('X') && digits.isNotEmpty()) digits.take(max - 1) + 'X' else digits.take(max)
                result
            }
            else -> raw.filter(Char::isDigit).take(max)
        }
    }

    fun applyMask(digits: String, tipo: TipoDocumento): String {
        // Capa aqui também: o keypad anexa o dígito antes de recapar, então sem isto o CPF
        // (e afins) aceitaria um dígito a mais do que o permitido.
        val capped = normalize(digits, tipo)
        return when (tipo) {
            TipoDocumento.CPF -> maskCpf(capped)
            // Título de Eleitor exibido em grupos de 4: "#### #### ####".
            TipoDocumento.TituloEleitor -> groupEvery(capped, 4, ' ')
            else -> capped
        }
    }

    fun isValid(digits: String, tipo: TipoDocumento): Boolean = when (tipo) {
        // CPF: dígitos verificadores + rejeita sequências repetidas (regra única do core/domain).
        TipoDocumento.CPF -> Cpf.valido(digits)
        TipoDocumento.RG -> digits.length in 5..RG_DIGITS
        TipoDocumento.TituloEleitor -> digits.length == TITULO_DIGITS
        TipoDocumento.CNH -> digits.length == CNH_DIGITS
        TipoDocumento.Passaporte -> digits.length in 6..PASSAPORTE_DIGITS
    }

    private fun maskCpf(digits: String): String {
        if (digits.isEmpty()) return ""
        val sb = StringBuilder()
        digits.forEachIndexed { i, c ->
            when (i) {
                3, 6 -> sb.append('.')
                9 -> sb.append('-')
            }
            sb.append(c)
        }
        return sb.toString()
    }

    private fun groupEvery(digits: String, size: Int, sep: Char): String {
        if (digits.isEmpty()) return ""
        val sb = StringBuilder()
        digits.forEachIndexed { i, c ->
            if (i != 0 && i % size == 0) sb.append(sep)
            sb.append(c)
        }
        return sb.toString()
    }
}

object PhoneMask {
    private const val MAX = 11

    fun digitsOnly(display: String): String = display.filter(Char::isDigit).take(MAX)

    /** Aplica máscara `(##) ####-####` ou `(##) #####-####` conforme a quantidade. */
    fun applyMask(input: String): String {
        val digits = input.filter(Char::isDigit).take(MAX)
        if (digits.isEmpty()) return ""
        val sb = StringBuilder()
        digits.forEachIndexed { i, c ->
            when (i) {
                0 -> sb.append('(')
                2 -> sb.append(") ")
                7 -> if (digits.length == 11) sb.append('-')
                6 -> if (digits.length <= 10) sb.append('-')
            }
            sb.append(c)
        }
        return sb.toString()
    }
}

object BirthdateMask {
    private const val MAX = 8

    fun digitsOnly(display: String): String = display.filter(Char::isDigit).take(MAX)

    fun applyMask(input: String): String {
        val digits = input.filter(Char::isDigit).take(MAX)
        if (digits.isEmpty()) return ""
        val sb = StringBuilder()
        digits.forEachIndexed { i, c ->
            if (i == 2 || i == 4) sb.append('/')
            sb.append(c)
        }
        return sb.toString()
    }

    fun format(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
}

/**
 * Parses a display value like "12/03/1990" into a LocalDate. Returns null when invalid
 * (incomplete digits, impossible day/month, future date or more than 120 years ago).
 */
fun parseBirthdate(display: String): LocalDate? {
    val digits = display.filter(Char::isDigit)
    if (digits.length != 8) return null
    val day = digits.substring(0, 2).toIntOrNull() ?: return null
    val month = digits.substring(2, 4).toIntOrNull() ?: return null
    val year = digits.substring(4, 8).toIntOrNull() ?: return null
    return runCatching { LocalDate.of(year, month, day) }
        .getOrNull()
        ?.takeIf { !it.isAfter(LocalDate.now()) && !it.isBefore(LocalDate.now().minusYears(MAX_IDADE_ANOS)) }
}

/** Idade máxima aceita: barra ano digitado errado (ex.: 01/01/1025) sem recusar idosos reais. */
private const val MAX_IDADE_ANOS = 120L
