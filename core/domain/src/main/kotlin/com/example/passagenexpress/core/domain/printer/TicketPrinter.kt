package com.example.passagenexpress.core.domain.printer

import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.BilheteMapeado
import com.example.passagenexpress.core.domain.model.ComprovantePendencia

/**
 * Abstração da impressora térmica USB. A implementação (`:core:printer`) monta os bytes
 * ESC/POS e fala direto com o `UsbManager` nativo — sem SDK de terceiros. O alvo é uma
 * 58mm genérica (MobilePrinter/GEZHI), ESC/POS padrão.
 */
interface TicketPrinter {
    /** Dispositivos USB conectados (usado no setup pra escolher/configurar a impressora). */
    fun listDevices(): List<UsbPrinterDevice>

    /**
     * Há impressora pronta pra imprimir? A configurada (VID/PID salvos) conectada ou, sem config,
     * algum dispositivo USB com interface de impressora. Só olha o que está plugado — não pede
     * permissão USB (permissão negada aparece como falha na impressão, não como "sem impressora").
     */
    suspend fun isConnected(): Boolean

    /** Monta e imprime um bilhete. Resolve o device pelo VID/PID salvo na config. */
    suspend fun print(bilhete: BilheteMapeado): AppResult<Unit>

    /**
     * Imprime um documento PDF pronto (ex.: boarding pass de ônibus, que o back devolve em PDF):
     * cada página é renderizada, cortada nas margens brancas e rasterizada na largura da bobina.
     */
    suspend fun printPdf(pdf: ByteArray): AppResult<Unit>

    /**
     * Imprime o comprovante de atendimento pendente (maquininha falhou e o pagamento ficou
     * indefinido): código do pedido + orientação de ir à agência ao lado.
     */
    suspend fun printComprovantePendencia(comprovante: ComprovantePendencia): AppResult<Unit>

    /** Imprime um ticket de teste curto (botão "Testar impressão" no setup). */
    suspend fun testPrint(): AppResult<Unit>

    /**
     * Ping de keep-alive: envia uma consulta de status (não move papel) para manter a impressora
     * acordada/conectada quando o totem fica ocioso. Best-effort e silencioso — não retorna erro
     * nem pede permissão; se não houver impressora pronta, simplesmente não faz nada.
     */
    suspend fun keepAlive()
}

data class UsbPrinterDevice(
    val vendorId: Int,
    val productId: Int,
    val name: String,
)
