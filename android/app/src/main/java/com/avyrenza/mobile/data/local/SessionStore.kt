package com.avyrenza.mobile.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sessao")

data class Sessao(val servidor: String, val token: String?, val nomeUsuario: String?)

/**
 * Persistência local com DataStore: endereço do servidor, token de acesso e nome do usuário.
 * Assim o usuário continua conectado ao reabrir o app.
 */
class SessionStore(private val context: Context, private val servidorPadrao: String) {

    private object Keys {
        val SERVIDOR = stringPreferencesKey("servidor")
        val TOKEN = stringPreferencesKey("token")
        val NOME = stringPreferencesKey("nome_usuario")
    }

    val sessao: Flow<Sessao> = context.dataStore.data.map { p ->
        Sessao(
            servidor = p[Keys.SERVIDOR] ?: servidorPadrao,
            token = p[Keys.TOKEN],
            nomeUsuario = p[Keys.NOME],
        )
    }

    suspend fun atual(): Sessao = sessao.first()

    suspend fun salvarLogin(servidor: String, token: String, nome: String) {
        context.dataStore.edit {
            it[Keys.SERVIDOR] = servidor
            it[Keys.TOKEN] = token
            it[Keys.NOME] = nome
        }
    }

    suspend fun sair() {
        context.dataStore.edit {
            it.remove(Keys.TOKEN)
            it.remove(Keys.NOME)
        }
    }
}
