package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.common.result.AppError
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.NovaPointTapOrder
import com.example.passagenexpress.core.domain.model.PointTapOrder
import com.example.passagenexpress.core.domain.model.PointTapPaymentResult
import com.example.passagenexpress.core.domain.model.PointTapStatus
import com.example.passagenexpress.core.domain.repository.PointTapRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PointTapPendenciasTest {

    private class FakeRepo(
        var cancel: AppResult<Unit> = AppResult.Success(Unit),
        var status: PointTapStatus = PointTapStatus.Pending,
    ) : PointTapRepository {
        var cancelCalls = 0
        override suspend fun criarOrder(input: NovaPointTapOrder): AppResult<PointTapOrder> =
            AppResult.Success(PointTapOrder("ORD1", PointTapStatus.Pending))
        override suspend fun obterStatus(pedidoId: Long): AppResult<PointTapPaymentResult> =
            AppResult.Success(PointTapPaymentResult(status, null, null, null))
        override suspend fun cancelarOrder(pedidoId: Long): AppResult<Unit> {
            cancelCalls++
            return cancel
        }
        override suspend fun reembolsarOrder(pedidoId: Long): AppResult<Unit> = AppResult.Success(Unit)
    }

    @Test
    fun `cancelamento confirmado libera o terminal`() = runBlocking {
        val pend = PointTapPendencias()
        val ok = CancelarPointTapOrderUseCase(FakeRepo(), pend)(10L)
        assertTrue(ok)
        assertTrue(pend.ativas().isEmpty())
    }

    @Test
    fun `order ja finalizada (409 do backend) conta como livre`() = runBlocking {
        val pend = PointTapPendencias()
        val repo = FakeRepo(cancel = AppResult.Failure(AppError.Validation(message = "Order já está com status CANCELED.")))
        assertTrue(CancelarPointTapOrderUseCase(repo, pend)(10L))
        assertTrue(pend.ativas().isEmpty())
    }

    @Test
    fun `recusa do MP (502) deixa pendente e bloqueia nova cobranca`() = runBlocking {
        val pend = PointTapPendencias()
        val repo = FakeRepo(cancel = AppResult.Failure(AppError.Server(httpCode = 502)))
        assertFalse(CancelarPointTapOrderUseCase(repo, pend)(10L))
        assertEquals(listOf(10L), pend.ativas())
        assertFalse(VerificarTerminalPointLivreUseCase(repo, pend)())
    }

    @Test
    fun `verificacao libera quando o cliente cancelou na maquininha`() = runBlocking {
        val pend = PointTapPendencias()
        val repo = FakeRepo(cancel = AppResult.Failure(AppError.Network()))
        CancelarPointTapOrderUseCase(repo, pend)(10L)
        repo.cancel = AppResult.Failure(AppError.Validation(message = "Order já está com status CANCELED."))
        assertTrue(VerificarTerminalPointLivreUseCase(repo, pend)())
    }

    @Test
    fun `pedido pendente que foi pago nao precisa de cancelamento`() = runBlocking {
        val pend = PointTapPendencias()
        pend.registrar(10L)
        val repo = FakeRepo(cancel = AppResult.Failure(AppError.Network()), status = PointTapStatus.Paid)
        assertTrue(VerificarTerminalPointLivreUseCase(repo, pend)())
        assertEquals(0, repo.cancelCalls)
    }

    @Test
    fun `pendencia velha expira`() {
        val pend = PointTapPendencias()
        pend.registrar(10L, agoraMs = 0L)
        assertTrue(pend.ativas(agoraMs = PointTapPendencias.TTL_MS + 1).isEmpty())
    }
}
