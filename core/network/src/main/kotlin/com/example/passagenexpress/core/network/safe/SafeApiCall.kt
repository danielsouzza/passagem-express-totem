package com.example.passagenexpress.core.network.safe

import com.example.passagenexpress.core.common.result.AppError
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.common.result.UserMessage
import com.example.passagenexpress.core.network.json.NetworkJson
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Executa a chamada de rede convertendo exceções em [AppError]. Mensagens de exceção (timeout, IO,
 * parse) são sempre técnicas: vão só para o log e o [AppError] segue sem `message`, para que a
 * tela use o texto amigável do contexto.
 */
suspend inline fun <T> safeApiCall(crossinline block: suspend () -> T): AppResult<T> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    // Coroutine cancelada (ex.: busca substituída por outra ao digitar): não é erro, propaga o
    // cancelamento em vez de virar Failure — senão a tela mostra "não foi possível buscar".
    throw e
} catch (e: SocketTimeoutException) {
    logErroTecnico("Timeout", e)
    AppResult.Failure(AppError.Timeout(message = null, cause = e))
} catch (e: IOException) {
    logErroTecnico("Rede", e)
    AppResult.Failure(AppError.Network(message = null, cause = e))
} catch (e: HttpException) {
    AppResult.Failure(httpExceptionToAppError(e))
} catch (e: Exception) {
    logErroTecnico("Inesperado", e)
    AppResult.Failure(AppError.Unknown(message = null, cause = e))
}

/** Registra no logcat o erro técnico que não será mostrado ao cliente. */
fun logErroTecnico(tipo: String, e: Throwable?, mensagem: String? = null) {
    android.util.Log.w("SafeApiCall", "Erro técnico ($tipo): ${mensagem ?: e?.message}", e)
}

/**
 * Filtra a mensagem do backend antes de ela chegar à UI (ver [UserMessage]): mensagens de regra
 * de negócio passam; 5xx e mensagens com cara de erro técnico (SQL, exceção, stack trace) viram
 * null e o original vai para o log.
 */
fun mensagemParaCliente(mensagem: String?, httpCode: Int? = null): String? {
    val segura = UserMessage.paraCliente(mensagem, httpCode)
    if (segura == null && !mensagem.isNullOrBlank()) {
        logErroTecnico("Backend${httpCode?.let { " HTTP $it" } ?: ""}", null, mensagem)
    }
    return segura
}

/**
 * Mapeia um [HttpException] para [AppError] **preservando a mensagem do backend**. O backend
 * envolve as respostas (inclusive as de erro 4xx/5xx) em `{ success, message, data }`, então a
 * frase genérica do HTTP ("Bad Request", "Conflict") não diz nada ao usuário. Aqui lemos o corpo
 * do erro e usamos o `message` do envelope, filtrado por [mensagemParaCliente].
 */
fun httpExceptionToAppError(e: HttpException): AppError {
    val code = e.code()
    // Mensagem técnica/5xx não vai para a UI (o backend devolve `$e->getMessage()` cru em alguns
    // 409, inclusive erros de banco) — a tela usa o texto amigável do contexto.
    val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()?.takeIf { it.isNotBlank() }
    // Diagnóstico: código, método e caminho (sem query, headers ou token) e o começo do corpo.
    val req = e.response()?.raw()?.request
    android.util.Log.w(
        "SafeApiCall",
        "HTTP $code em ${req?.method} ${req?.url?.encodedPath}: ${raw?.take(ERROR_BODY_LOG_MAX)?.replace('\n', ' ')}",
        e,
    )
    val msg = mensagemParaCliente(parseBackendMessage(raw), code)
    return when (code) {
        401, 403 -> AppError.Unauthorized(message = msg)
        404 -> AppError.NotFound(message = msg)
        in 400..499 -> AppError.Validation(message = msg)
        else -> AppError.Server(httpCode = code, message = msg, cause = e)
    }
}

private const val ERROR_BODY_LOG_MAX = 500

private fun parseBackendMessage(raw: String?): String? = try {
    raw?.let { NetworkJson.decodeFromString(BackendErrorBody.serializer(), it).message }
        ?.takeIf { it.isNotBlank() }
} catch (_: Exception) {
    null
}

@Serializable
private data class BackendErrorBody(val message: String? = null)