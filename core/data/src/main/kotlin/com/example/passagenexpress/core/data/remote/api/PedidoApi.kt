package com.example.passagenexpress.core.data.remote.api

import com.example.passagenexpress.core.data.remote.dto.CriarPedidoRequestDto
import com.example.passagenexpress.core.data.remote.dto.PedidoDto
import com.example.passagenexpress.core.data.remote.dto.StatusResponseDto
import com.example.passagenexpress.core.network.envelope.ApiEnvelope
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface PedidoApi {
    @POST("api/pedidos")
    suspend fun criarPedido(@Body body: CriarPedidoRequestDto): ApiEnvelope<PedidoDto>

    @GET("api/pedidos/ultimo-aberto/dados")
    suspend fun obterUltimoAberto(): ApiEnvelope<PedidoDto?>

    // Quando status == Pago, a resposta já traz `passagens_agrupadas` com os passageiro_viagem_id.
    @GET("api/pedidos/{id}/status")
    suspend fun obterStatus(@Path("id") pedidoId: Long): ApiEnvelope<StatusResponseDto>

    // Cancela pedido não pago: o backend libera reservas/assentos e a order do Mercado Pago.
    // Payload ignorado (JsonElement aceita qualquer formato).
    @POST("api/pedidos/{id}/cancelar")
    suspend fun cancelarPedido(@Path("id") pedidoId: Long): ApiEnvelope<JsonElement?>

    // Sem envelope {success,data,message}: array `[bilhete, voucher?]` (backend atual) ou o objeto
    // do bilhete (backend antigo). Lido como JsonElement e normalizado em `parseBilheteMapeado`.
    @GET("api/passagens/{id}/bilhete-mapeado")
    suspend fun obterBilheteMapeado(
        @Path("id") passageiroViagemId: Long,
    ): JsonElement
}
