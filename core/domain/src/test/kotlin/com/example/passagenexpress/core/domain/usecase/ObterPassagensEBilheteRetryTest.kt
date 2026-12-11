package com.example.passagenexpress.core.domain.usecase

import com.example.passagenexpress.core.common.result.AppError
import com.example.passagenexpress.core.common.result.AppResult
import com.example.passagenexpress.core.domain.model.BilheteMapeado
import com.example.passagenexpress.core.domain.model.PassagemPedido
import com.example.passagenexpress.core.domain.model.Pedido
import com.example.passagenexpress.core.domain.model.PedidoStatus
import com.example.passagenexpress.core.domain.repository.NovoPedido
import com.example.passagenexpress.core.domain.repository.PedidoRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pagamento real (Pix/cartão): a própria consulta de status do totem dispara a emissão no
 * backend (BP-e, Porto Fácil, notificações), então a primeira leitura pode vir vazia ou
 * estourar o tempo. Os casos de uso tentam de novo antes de desistir da impressão.
 */
class ObterPassagensEBilheteRetryTest {

    /** Repositório que devolve as respostas na ordem; repete a última quando acabam. */
    private class RepoFake(
        private val passagens: List<AppResult<List<PassagemPedido>>> = emptyList(),
        private val bilhetes: List<AppResult<BilheteMapeado>> = emptyList(),
    ) : PedidoRepository {
        var chamadasPassagens = 0
        var chamadasBilhete = 0

        override suspend fun obterPassagens(pedidoId: Long): AppResult<List<PassagemPedido>> =
            passagens[minOf(chamadasPassagens++, passagens.lastIndex)]

        override suspend fun obterBilheteMapeado(passageiroViagemId: Long): AppResult<BilheteMapeado> =
            bilhetes[minOf(chamadasBilhete++, bilhetes.lastIndex)]

        override suspend fun criarPedido(input: NovoPedido): AppResult<Pedido> = error("não usado")
        override suspend fun obterUltimoPedidoAberto(): AppResult<Pedido?> = error("não usado")
        override suspend fun obterStatus(pedidoId: Long): AppResult<PedidoStatus> = error("não usado")
        override suspend fun cancelarPedido(pedidoId: Long): AppResult<Unit> = error("não usado")
    }

    /** Relógio falso: cada pausa avança o tempo, sem esperar de verdade. */
    private class Relogio {
        var agora = 0L
        var pausas = 0
        val pausa: suspend (Long) -> Unit = { agora += it; pausas++ }
    }

    private val passagem = listOf(PassagemPedido(id = 42, passageiroNome = "FULANO"))

    private fun passagensUseCase(repo: RepoFake, relogio: Relogio) =
        ObterPassagensDoPedidoUseCase(repo, relogio.pausa) { relogio.agora }

    @Test
    fun `lista vazia enquanto o backend emite tenta de novo ate vir a passagem`() = runBlocking {
        val repo = RepoFake(
            passagens = listOf(AppResult.Success(emptyList()), AppResult.Success(emptyList()), AppResult.Success(passagem)),
        )
        val relogio = Relogio()

        val r = passagensUseCase(repo, relogio)(1L)

        assertEquals(AppResult.Success(passagem), r)
        assertEquals(3, repo.chamadasPassagens)
        assertEquals(2, relogio.pausas)
    }

    @Test
    fun `timeout e erro de servidor na consulta de status tentam de novo`() = runBlocking {
        val repo = RepoFake(
            passagens = listOf(
                AppResult.Failure(AppError.Timeout()),
                AppResult.Failure(AppError.Server(502)),
                AppResult.Failure(AppError.Network()),
                AppResult.Success(passagem),
            ),
        )

        val r = passagensUseCase(repo, Relogio())(1L)

        assertEquals(AppResult.Success(passagem), r)
        assertEquals(4, repo.chamadasPassagens)
    }

    @Test
    fun `erro de validacao ou autorizacao nao insiste`() = runBlocking {
        val validacao = RepoFake(passagens = listOf(AppResult.Failure(AppError.Validation(message = "x"))))
        val r1 = passagensUseCase(validacao, Relogio())(1L)
        assertTrue(r1 is AppResult.Failure)
        assertEquals(1, validacao.chamadasPassagens)

        val semAcesso = RepoFake(passagens = listOf(AppResult.Failure(AppError.Unauthorized())))
        passagensUseCase(semAcesso, Relogio())(1L)
        assertEquals(1, semAcesso.chamadasPassagens)
    }

    @Test
    fun `desiste quando passa do limite de tempo e devolve o ultimo resultado`() = runBlocking {
        val repo = RepoFake(passagens = listOf(AppResult.Success(emptyList())))
        val relogio = Relogio()

        val r = passagensUseCase(repo, relogio)(1L)

        assertEquals(AppResult.Success(emptyList<PassagemPedido>()), r)
        assertTrue(relogio.agora >= ObterPassagensDoPedidoUseCase.LIMITE_MS)
        assertEquals(
            (ObterPassagensDoPedidoUseCase.LIMITE_MS / ObterPassagensDoPedidoUseCase.INTERVALO_MS).toInt() + 1,
            repo.chamadasPassagens,
        )
    }

    @Test
    fun `bilhete mapeado tenta de novo em falha transitoria ate o maximo`() = runBlocking {
        val repo = RepoFake(bilhetes = listOf(AppResult.Failure(AppError.Timeout())))
        val relogio = Relogio()

        val r = ObterBilheteMapeadoUseCase(repo, relogio.pausa)(7L)

        assertTrue(r is AppResult.Failure)
        assertEquals(ObterBilheteMapeadoUseCase.MAX_TENTATIVAS, repo.chamadasBilhete)
        assertEquals(ObterBilheteMapeadoUseCase.MAX_TENTATIVAS - 1, relogio.pausas)
    }

    @Test
    fun `bilhete mapeado nao insiste em erro de validacao`() = runBlocking {
        val repo = RepoFake(bilhetes = listOf(AppResult.Failure(AppError.Validation(message = "x"))))

        ObterBilheteMapeadoUseCase(repo, Relogio().pausa)(7L)

        assertEquals(1, repo.chamadasBilhete)
    }

    @Test
    fun `classificacao de falha transitoria`() {
        assertTrue(ehFalhaTransitoria(AppError.Network()))
        assertTrue(ehFalhaTransitoria(AppError.Timeout()))
        assertTrue(ehFalhaTransitoria(AppError.Server(500)))
        assertTrue(ehFalhaTransitoria(AppError.Unknown()))
        assertTrue(ehFalhaTransitoria(AppError.NotFound()))
        assertTrue(!ehFalhaTransitoria(AppError.Validation(message = "x")))
        assertTrue(!ehFalhaTransitoria(AppError.Unauthorized()))
    }
}
