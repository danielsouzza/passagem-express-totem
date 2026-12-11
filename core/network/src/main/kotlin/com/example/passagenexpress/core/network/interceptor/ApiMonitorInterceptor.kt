package com.example.passagenexpress.core.network.interceptor

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Monitoramento de debug: uma linha por requisição no logcat (tag `ApiMonitor`) com método, host,
 * caminho, status e tempo — sem headers, query nem token. Com isso dá pra ver em qual backend
 * (local ou developer) cada chamada bateu e qual rota falhou, sem ler o corpo inteiro do
 * HttpLoggingInterceptor.
 */
internal class ApiMonitorInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val alvo = "${request.method} ${request.url.host}${request.url.encodedPath}"
        val inicio = System.nanoTime()
        val response = try {
            chain.proceed(request)
        } catch (e: IOException) {
            Log.w(TAG, "$alvo -> FALHOU após ${decorrido(inicio)}ms: ${e.javaClass.simpleName}: ${e.message}")
            throw e
        }
        val tamanho = response.body?.contentLength()?.takeIf { it >= 0 }?.let { " ${it}B" }.orEmpty()
        val linha = "$alvo -> ${response.code} em ${decorrido(inicio)}ms$tamanho"
        if (response.isSuccessful) Log.i(TAG, linha) else Log.w(TAG, linha)
        return response
    }

    private fun decorrido(inicio: Long): Long = (System.nanoTime() - inicio) / 1_000_000

    private companion object {
        const val TAG = "ApiMonitor"
    }
}
