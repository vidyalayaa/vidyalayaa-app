package com.vidyalayaa.app

import android.app.Application
import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.vidyalayaa.app.data.auth.AuthRepository
import com.vidyalayaa.app.data.local.AppSettings
import com.vidyalayaa.app.data.local.SecureStore
import com.vidyalayaa.app.data.local.SessionStore
import com.vidyalayaa.app.data.net.ApiClient
import com.vidyalayaa.app.data.repo.SchoolRepository
import com.vidyalayaa.app.files.FileStore
import com.vidyalayaa.app.push.PushRegistrar
import com.vidyalayaa.app.security.AppLockController

class AppContainer(context: Context) {
    val settings = AppSettings(context)
    val secureStore = SecureStore(context)
    val sessionStore = SessionStore(secureStore)
    val auth = AuthRepository(context, secureStore, sessionStore)
    val api = ApiClient(auth, settings, secureStore)
    val repo = SchoolRepository(api)
    val files = FileStore(context)
    val push = PushRegistrar(api, settings)
    val appLock = AppLockController(context, settings)
}

class VidyalayaaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        initFirebaseIfConfigured()
        container = AppContainer(this)
    }

    private fun initFirebaseIfConfigured() {
        if (FirebaseApp.getApps(this).isNotEmpty()) return
        val appId = BuildConfig.FIREBASE_APPLICATION_ID.trim()
        val apiKey = BuildConfig.FIREBASE_API_KEY.trim()
        val projectId = BuildConfig.FIREBASE_PROJECT_ID.trim()
        if (appId.isNotBlank() && apiKey.isNotBlank() && projectId.isNotBlank()) {
            val options = FirebaseOptions.Builder()
                .setApplicationId(appId)
                .setApiKey(apiKey)
                .setProjectId(projectId)
                .apply {
                    val senderId = BuildConfig.FIREBASE_SENDER_ID.trim()
                    if (senderId.isNotBlank()) setGcmSenderId(senderId)
                }
                .build()
            runCatching { FirebaseApp.initializeApp(this, options) }
        }
    }

    companion object {
        lateinit var instance: VidyalayaaApp
            private set
    }
}
