package com.avyrenza.mobile.data.remote

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Cria o cliente HTTP. O endereço do servidor é configurável na tela de login, então
 * o Retrofit usa uma URL base provisória e um interceptor troca esquema/host/porta
 * pelo servidor atual e acrescenta o cabeçalho Authorization: Bearer <token>.
 */
class ApiClient {

    @Volatile var servidor: String = ""
    @Volatile var token: String? = null

    private val enderecoEAutenticacao = Interceptor { chain ->
        var req = chain.request()
        val base = servidor.toHttpUrlOrNull()
        if (base != null) {
            val url = req.url.newBuilder()
                .scheme(base.scheme)
                .host(base.host)
                .port(base.port)
                .build()
            req = req.newBuilder().url(url).build()
        }
        token?.let { req = req.newBuilder().header("Authorization", "Bearer $it").build() }
        chain.proceed(req)
    }

    val okHttp: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(enderecoEAutenticacao)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val api: AvyrenzaApi = Retrofit.Builder()
        .baseUrl("http://localhost/")
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AvyrenzaApi::class.java)

    /** URL absoluta de um recurso devolvido pela API (ex.: /api/fotos/3). */
    fun urlCompleta(caminho: String): String = servidor.trimEnd('/') + caminho
}
