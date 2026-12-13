package com.avyrenza.mobile

import android.app.Application
import com.avyrenza.mobile.data.local.SessionStore
import com.avyrenza.mobile.data.remote.ApiClient
import com.avyrenza.mobile.data.repository.AvyrenzaRepository

/** Injeção de dependências manual: um único repositório compartilhado pelas telas. */
class AvyrenzaApp : Application() {
    lateinit var repository: AvyrenzaRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = AvyrenzaRepository(ApiClient(), SessionStore(this, BuildConfig.API_PADRAO))
    }
}
