package com.vidyalayaa.app.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.vidyalayaa.app.MainActivity
import com.vidyalayaa.app.R
import com.vidyalayaa.app.VidyalayaaApp
import com.vidyalayaa.app.data.local.AppSettings
import com.vidyalayaa.app.data.net.ApiClient
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.security.MessageDigest
import kotlin.coroutines.resume

class PushRegistrar(
    private val api: ApiClient,
    private val settings: AppSettings,
) {
    val available: Boolean
        get() = FirebaseApp.getApps(VidyalayaaApp.instance).isNotEmpty()

    suspend fun registerIfPossible(): Boolean {
        if (!available) return false
        val token = withTimeoutOrNull(15_000) { currentToken() } ?: return false
        if (token.isBlank()) return false
        val saved = settings.pushTokenHash
        if (saved == hash(token)) return true
        return runCatching {
            val response = api.post(
                "/push-tokens",
                buildJsonObject {
                    put("token", token)
                    put("platform", "ANDROID")
                },
            )
            val hashValue = (response as? kotlinx.serialization.json.JsonObject)
                ?.let { (it["token_hash"] ?: (it["data"] as? kotlinx.serialization.json.JsonObject)?.get("token_hash")) }
                ?.toString()?.trim('"')
            settings.pushTokenHash = hashValue?.takeIf { it.isNotBlank() } ?: hash(token)
            true
        }.getOrDefault(false)
    }

    suspend fun unregister(): Boolean {
        val hashValue = settings.pushTokenHash ?: return false
        return runCatching {
            api.delete(
                "/push-tokens",
                buildJsonObject { put("token_hash", hashValue) },
            )
            settings.pushTokenHash = null
            true
        }.getOrDefault(false)
    }

    private suspend fun currentToken(): String? = suspendCancellableCoroutine { cont ->
        runCatching {
            FirebaseMessaging.getInstance().token
                .addOnCompleteListener { task ->
                    if (cont.isActive) cont.resume(task.takeIf { it.isSuccessful }?.result)
                }
        }.getOrElse {
            if (cont.isActive) cont.resume(null)
        }
    }

    companion object {
        fun hash(token: String): String =
            MessageDigest.getInstance("SHA-256").digest(token.toByteArray())
                .joinToString("") { "%02x".format(it) }

        const val CHANNEL = "vidyalayaa_updates"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }
}

class VidyalayaaMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val container = (application as? VidyalayaaApp)?.container ?: return
        // The next authenticated screen load registers the new token. Keep the
        // pending token so a signed-out device does not leak a registration.
        container.settings.pushTokenHash = null
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val container = (application as? VidyalayaaApp)?.container ?: return
        val data = message.data
        val title = message.notification?.title ?: data["title"] ?: "Vidyalayaa"
        val body = message.notification?.body ?: data["body"] ?: data["message"] ?: ""
        val link = data["link"] ?: data["url"] ?: data["deep_link"] ?: data["route"]
        showNotification(title, body, link, container.settings)
    }

    private fun showNotification(title: String, body: String, link: String?, settings: AppSettings) {
        PushRegistrar.ensureChannel(this)
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!link.isNullOrBlank()) {
                val webOrigin = com.vidyalayaa.app.BuildConfig.WEB_URL.trimEnd('/')
                val resolved = when {
                    link.startsWith("vidyalayaa://") -> link
                    link.startsWith("/") -> "vidyalayaa://open$link"
                    link.startsWith(webOrigin) -> link.replace(webOrigin, "vidyalayaa://open")
                    else -> link.replace("https://app.vidyalayaa.com", "vidyalayaa://open")
                }
                data = android.net.Uri.parse(resolved)
            }
        }
        val pending = PendingIntent.getActivity(
            this,
            (link ?: title).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, PushRegistrar.CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(android.graphics.Color.parseColor("#14201A"))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (canPost && NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            runCatching {
                NotificationManagerCompat.from(this).notify(System.currentTimeMillis().toInt(), notification)
            }
        }
    }
}
