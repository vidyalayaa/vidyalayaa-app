package com.vidyalayaa.app

import android.app.Application
import android.content.Context
import com.vidyalayaa.app.data.auth.AuthRepository
import com.vidyalayaa.app.data.local.AppSettings
import com.vidyalayaa.app.data.local.SecureStore
import com.vidyalayaa.app.data.local.SessionStore
import com.vidyalayaa.app.data.net.ApiClient
import com.vidyalayaa.app.data.repo.SchoolRepository
import com.vidyalayaa.app.files.FileStore
import com.vidyalayaa.app.push.PushRegistrar

class AppContainer(context: Context) {
    val settings = AppSettings(context)
    val secureStore = SecureStore(context)
    val sessionStore = SessionStore(secureStore)
    val auth = AuthRepository(context, secureStore, sessionStore)
    val api = ApiClient(auth, settings, secureStore)
    val repo = SchoolRepository(api, settings)
    val files = FileStore(context)
    val push = PushRegistrar(api, settings)
}

class VidyalayaaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        container = AppContainer(this)
    }

    companion object {
        lateinit var instance: VidyalayaaApp
            private set
    }
}
