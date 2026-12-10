package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.common.result.AppError
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.ComprovantePendencia
import com.example.passagenexpress.core.domain.model.BilheteMapeado
import com.example.passagenexpress.core.domain.model.PointTapPaymentResult
import com.example.passagenexpress.core.domain.model.PointTapStatus
import com.example.passagenexpress.core.domain.printer.TicketPrinter
import com.example.passagenexpress.core.domain.printer.UsbPrinterDevice
import com.example.passagenexpress.core.domain.usecase.FalhaMaquininha.DesfechoCancelamento
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class FalhaMaquininhaTest {

    private fun status(s: PointTapStatus): AppResult<PointTapPaymentResult> =
        AppResult.Success(PointTapPaymentResult(s, null, null, null))

    private val semStatus: AppResult<PointTapPaymentResult> = AppResult.Failure(AppError.Network())

    @Test
    fun `falha de comunicacao ao criar a cobranca leva ao atendimento pendente`() {
        assertTrue(FalhaMaquininha.ehFalhaDeComunicacao(AppError.Network()))
        assertTrue(FalhaMaquininha.ehFalhaDeComunicacao(AppError.Timeout()))
        assertTrue(FalhaMaquininha.ehFalhaDeComunicacao(AppError.Server(502)))
        assertTrue(FalhaMaquininha.ehFalhaDeComunicacao(AppError.Unknown()))
    }

    @Test
    fun `recusa e regra de negocio nao sao falha da maquininha`() {
        assertFalse(FalhaMaquininha.ehFalhaDeComunicacao(AppError.Validation(message = "Pagamento recusado")))
        assertFalse(FalhaMaquininha.ehFalhaDeComunicacao(AppError.NotFound()))
        assertFalse(FalhaMaquininha.ehFalhaDeComunicacao(AppError.Unauthorized()))
    }

    @Test
    fun `pago no ultimo instante vence qualquer outro desfecho`() {
        assertEquals(DesfechoCancelamento.Pago, FalhaMaquininha.desfechoCancelamento(false, status(PointTapStatus.Paid)))
        assertEquals(DesfechoCancelamento.Pago, FalhaMaquininha.desfechoCancelamento(true, status(PointTapStatus.Paid)))
    }

    @Test
    fun `cancelamento confirmado libera mesmo sem conseguir ler o status`() {
        assertEquals(DesfechoCancelamento.Liberado, FalhaMaquininha.desfechoCancelamento(true, status(PointTapStatus.Pending)))
        assertEquals(DesfechoCancelamento.Liberado, FalhaMaquininha.desfechoCancelamento(true, semStatus))
    }

    @Test
    fun `sem cancelamento e com status conhecido pede para cancelar na maquininha`() {
        assertEquals(
            DesfechoCancelamento.CancelarNaMaquininha,
            FalhaMaquininha.desfechoCancelamento(false, status(PointTapStatus.Pending)),
        )
    }

    @Test
    fun `sem cancelamento e sem status e indefinido`() {
        assertEquals(DesfechoCancelamento.Indefinido, FalhaMaquininha.desfechoCancelamento(false, semStatus))
    }

    private class FakePrinter(val resultado: () -> AppResult<Unit>) : TicketPrinter {
        var recebido: ComprovantePendencia? = null
        override fun listDevices(): List<UsbPrinterDevice> = emptyList()
        override suspend fun isConnected(): Boolean = true
        override suspend fun print(bilhete: BilheteMapeado): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun printPdf(pdf: ByteArray): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun printComprovantePendencia(comprovante: ComprovantePendencia): AppResult<Unit> {
            recebido = comprovante
            return resultado()
        }
        override suspend fun testPrint(): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun keepAlive() = Unit
    }

    @Test
    fun `comprovante leva o codigo do pedido e a hora`() = runBlocking {
        val printer = FakePrinter { AppResult.Success(Unit) }
        val agora = LocalDateTime.of(2026, 12, 10, 14, 32)
        val r = ImprimirComprovantePendenciaUseCase(printer)(pedidoId = 814073, agora = agora)

        assertTrue(r is AppResult.Success)
        assertEquals(ComprovantePendencia("814073", agora), printer.recebido)
    }

    @Test
    fun `erro inesperado da impressora vira falha, nunca excecao`() = runBlocking {
        val printer = FakePrinter { throw IllegalStateException("usb") }
        val r = ImprimirComprovantePendenciaUseCase(printer)(pedidoId = 1)

        assertTrue(r is AppResult.Failure)
    }
}
