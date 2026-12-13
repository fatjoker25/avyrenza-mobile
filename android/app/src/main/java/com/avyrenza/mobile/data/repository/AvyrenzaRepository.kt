package com.avyrenza.mobile.data.repository

import com.avyrenza.mobile.data.local.SessionStore
import com.avyrenza.mobile.data.remote.ApiClient
import com.avyrenza.mobile.data.remote.AtualizarOrdemRequest
import com.avyrenza.mobile.data.remote.ClienteRequest
import com.avyrenza.mobile.data.remote.ErroApi
import com.avyrenza.mobile.data.remote.FotoRequest
import com.avyrenza.mobile.data.remote.LoginRequest
import com.avyrenza.mobile.data.remote.MudarStatusRequest
import com.avyrenza.mobile.data.remote.NovaOrdemRequest
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import retrofit2.HttpException
import java.io.IOException

/** Erro já traduzido para uma mensagem que pode ser mostrada ao usuário. */
class AppException(message: String, val naoAutorizado: Boolean = false) : Exception(message)

/**
 * Único ponto de acesso a dados do app: chama a API, converte erros HTTP/rede em
 * mensagens claras e mantém a sessão persistida no DataStore.
 */
class AvyrenzaRepository(
    private val client: ApiClient,
    private val sessionStore: SessionStore,
) {
    private val api get() = client.api

    /** Emite quando a API responde 401 (token expirado) para o app voltar ao login. */
    private val _sessaoExpirada = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessaoExpirada: SharedFlow<Unit> = _sessaoExpirada

    val sessao = sessionStore.sessao

    suspend fun restaurarSessao(): Boolean {
        val s = sessionStore.atual()
        client.servidor = s.servidor
        client.token = s.token
        return s.token != null
    }

    suspend fun servidorSalvo(): String = sessionStore.atual().servidor

    suspend fun login(servidor: String, login: String, senha: String) = chamar {
        client.servidor = normalizarServidor(servidor)
        client.token = null
        val r = api.login(LoginRequest(login.trim(), senha))
        client.token = r.token
        sessionStore.salvarLogin(client.servidor, r.token, r.usuario.nome)
        r.usuario
    }

    suspend fun logout() {
        runCatching { api.logout() }
        client.token = null
        sessionStore.sair()
    }

    suspend fun painel() = chamar { api.painel() }

    suspend fun clientes(busca: String?) = chamar { api.clientes(busca?.takeIf { it.isNotBlank() }) }
    suspend fun cliente(id: Long) = chamar { api.cliente(id) }
    suspend fun salvarCliente(id: Long?, req: ClienteRequest) = chamar {
        if (id == null) api.criarCliente(req) else api.atualizarCliente(id, req)
    }
    suspend fun excluirCliente(id: Long) = chamar {
        val r = api.excluirCliente(id)
        if (!r.isSuccessful) throw HttpException(r)
    }

    suspend fun ordens(busca: String?, situacao: String?) =
        chamar { api.ordens(busca?.takeIf { it.isNotBlank() }, situacao) }
    suspend fun ordem(id: Long) = chamar { api.ordem(id) }
    suspend fun criarOrdem(req: NovaOrdemRequest) = chamar { api.criarOrdem(req) }
    suspend fun atualizarOrdem(id: Long, req: AtualizarOrdemRequest) = chamar { api.atualizarOrdem(id, req) }
    suspend fun mudarStatus(id: Long, status: String, observacao: String?) =
        chamar { api.mudarStatus(id, MudarStatusRequest(status, observacao?.takeIf { it.isNotBlank() })) }
    suspend fun enviarFoto(id: Long, base64: String) = chamar { api.enviarFoto(id, FotoRequest(base64, null)) }

    fun urlFoto(caminho: String) = client.urlCompleta(caminho)
    val token: String? get() = client.token

    /** Executa a chamada e devolve Result com mensagem amigável em caso de erro. */
    private suspend fun <T> chamar(bloco: suspend () -> T): Result<T> = try {
        Result.success(bloco())
    } catch (e: HttpException) {
        val msg = mensagemDoServidor(e) ?: "Erro ${e.code()} ao comunicar com o servidor."
        if (e.code() == 401 && client.token != null) {
            client.token = null
            sessionStore.sair()
            _sessaoExpirada.tryEmit(Unit)
        }
        Result.failure(AppException(msg, naoAutorizado = e.code() == 401))
    } catch (e: IOException) {
        Result.failure(AppException("Sem conexão com o servidor. Verifique o endereço da API e a rede."))
    } catch (e: IllegalArgumentException) {
        Result.failure(AppException("Endereço do servidor inválido."))
    } catch (e: Exception) {
        Result.failure(AppException("Erro inesperado: ${e.message ?: e.javaClass.simpleName}"))
    }

    private fun mensagemDoServidor(e: HttpException): String? = try {
        e.response()?.errorBody()?.string()?.let { Gson().fromJson(it, ErroApi::class.java)?.erro }
    } catch (_: Exception) {
        null
    }

    companion object {
        fun normalizarServidor(s: String): String {
            var url = s.trim().trimEnd('/')
            if (!url.startsWith("http://") && !url.startsWith("https://")) url = "http://$url"
            return url
        }
    }
}
