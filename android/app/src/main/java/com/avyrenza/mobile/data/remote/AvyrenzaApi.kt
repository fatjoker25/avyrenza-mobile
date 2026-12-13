package com.avyrenza.mobile.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoints REST da Avyrenza API consumidos pelo aplicativo. */
interface AvyrenzaApi {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("api/auth/logout")
    suspend fun logout(): retrofit2.Response<Unit>

    @GET("api/painel")
    suspend fun painel(): Painel

    // Clientes
    @GET("api/clientes")
    suspend fun clientes(@Query("busca") busca: String?): List<Cliente>

    @GET("api/clientes/{id}")
    suspend fun cliente(@Path("id") id: Long): ClienteDetalhe

    @POST("api/clientes")
    suspend fun criarCliente(@Body body: ClienteRequest): Cliente

    @PUT("api/clientes/{id}")
    suspend fun atualizarCliente(@Path("id") id: Long, @Body body: ClienteRequest): Cliente

    @DELETE("api/clientes/{id}")
    suspend fun excluirCliente(@Path("id") id: Long): retrofit2.Response<Unit>

    // Ordens de serviço
    @GET("api/ordens")
    suspend fun ordens(
        @Query("busca") busca: String?,
        @Query("situacao") situacao: String?,
    ): List<OrdemResumo>

    @GET("api/ordens/{id}")
    suspend fun ordem(@Path("id") id: Long): OrdemDetalhe

    @POST("api/ordens")
    suspend fun criarOrdem(@Body body: NovaOrdemRequest): OrdemDetalhe

    @PUT("api/ordens/{id}")
    suspend fun atualizarOrdem(@Path("id") id: Long, @Body body: AtualizarOrdemRequest): OrdemDetalhe

    @POST("api/ordens/{id}/status")
    suspend fun mudarStatus(@Path("id") id: Long, @Body body: MudarStatusRequest): OrdemDetalhe

    @POST("api/ordens/{id}/fotos")
    suspend fun enviarFoto(@Path("id") id: Long, @Body body: FotoRequest): OrdemDetalhe
}
