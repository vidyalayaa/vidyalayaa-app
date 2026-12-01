package com.vidyalayaa.app.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.BuildConfig
import com.vidyalayaa.app.MainActivity
import com.vidyalayaa.app.R
import com.vidyalayaa.app.VidyalayaaApp
import com.vidyalayaa.app.data.local.AppSettings
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.double
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.data.net.ApiClient
import com.vidyalayaa.app.util.formatDateTime
import com.vidyalayaa.app.util.formatMoney
import com.vidyalayaa.app.util.pretty
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

/** Emits monotonic signals whenever notification inbox/unread state or incoming alerts change. */
object NotificationBus {
    private val counter = AtomicLong(0L)
    private val _updates = MutableStateFlow(0L)
    val updates: StateFlow<Long> = _updates.asStateFlow()

    fun emitUpdated() {
        _updates.value = counter.incrementAndGet()
    }
}

data class FormattedNotification(
    val id: String,
    val title: String,
    val body: String,
    val kind: String,
    val createdAt: String?,
    val link: String?,
)

/** Formats both inbox `/notifications` items and parent workspace `/children/:id/notifications` rows cleanly. */
fun formatNotificationContent(item: JsonObject): FormattedNotification {
    val payload = item.obj("payload")
    val kind = item.nonBlank("kind") ?: item.nonBlank("type") ?: "ALERT"
    val rawTitle = item.nonBlank("title") ?: payload?.nonBlank("title")
    val rawBody = item.nonBlank("message")
        ?: item.nonBlank("body")
        ?: payload?.nonBlank("body")
        ?: payload?.nonBlank("message")

    val statusVal = item.nonBlank("attendance_status") ?: payload?.nonBlank("attendance_status")
    val eventTime = item.nonBlank("event_time") ?: payload?.nonBlank("event_time")
    val dueOn = item.nonBlank("due_on") ?: payload?.nonBlank("due_on")
    val feeType = item.nonBlank("fee_type") ?: payload?.nonBlank("fee_type")
    val amountDue = item.double("amount_due") ?: payload?.double("amount_due")
    val amountPaid = item.double("amount_paid") ?: payload?.double("amount_paid") ?: 0.0
    val paidAmount = item.double("amount") ?: payload?.double("amount") ?: 0.0
    val receiptNo = item.nonBlank("receipt_no") ?: payload?.nonBlank("receipt_no")
    val currency = item.nonBlank("currency") ?: payload?.nonBlank("currency") ?: "INR"

    val title = rawTitle ?: when (kind) {
        "STUDENT_ARRIVED" -> "Student arrival"
        "STUDENT_DEPARTED" -> "Student departure"
        "STUDENT_ABSENT" -> "Attendance notice"
        "ATTENDANCE_CORRECTED" -> "Attendance updated"
        "FEE_REMINDER" -> feeType?.let { "$it fee reminder" } ?: "School fee reminder"
        "FEE_PAYMENT_RECEIVED" -> receiptNo?.let { "Payment receipt $it" } ?: "Fee payment received"
        "HOMEWORK" -> "Homework updated"
        "ANNOUNCEMENT" -> "School announcement"
        "DEVICE_ALERT" -> "Reader attention needed"
        "SUBSCRIPTION_UPDATE" -> "Subscription update"
        else -> kind.pretty().ifBlank { "School notification" }
    }

    val body = rawBody ?: when (kind) {
        "STUDENT_ARRIVED" -> {
            val whenText = eventTime?.let { " at ${formatDateTime(it)}" }.orEmpty()
            val lateSuffix = if (statusVal == "LATE") " (late)" else ""
            "Checked in at school$whenText$lateSuffix."
        }
        "STUDENT_DEPARTED" -> {
            val whenText = eventTime?.let { " at ${formatDateTime(it)}" }.orEmpty()
            "Checked out from school$whenText."
        }
        "STUDENT_ABSENT" -> "Marked absent for today's attendance."
        "ATTENDANCE_CORRECTED" -> "Attendance status updated to ${(statusVal ?: "updated").pretty().lowercase()}."
        "FEE_REMINDER" -> {
            val balance = amountDue?.let { (it - amountPaid).coerceAtLeast(0.0) }
            val amtText = balance?.let { " of ${formatMoney(it, currency)}" }.orEmpty()
            val dueText = dueOn?.take(10)?.let { " due on $it" }.orEmpty()
            "A school fee balance$amtText is$dueText.".replace("is.", "is due.")
        }
        "FEE_PAYMENT_RECEIVED" -> {
            val rcpt = receiptNo?.let { " (Receipt $it)" }.orEmpty()
            "Fee payment of ${formatMoney(paidAmount, currency)} received$rcpt. Open Vidyalayaa to download your official receipt."
        }
        "HOMEWORK" -> rawTitle ?: "Open Vidyalayaa to view the latest homework diary update."
        "ANNOUNCEMENT" -> rawTitle ?: "A new school announcement has been published."
        "DEVICE_ALERT" -> "A school attendance reader needs attention."
        "SUBSCRIPTION_UPDATE" -> "School workspace subscription status changed."
        else -> "Open Vidyalayaa to review this update."
    }

    val link = payload?.nonBlank("link")
        ?: payload?.nonBlank("url")
        ?: payload?.nonBlank("route")
        ?: item.nonBlank("link")

    return FormattedNotification(
        id = item.string("id").orEmpty(),
        title = title,
        body = body,
        kind = kind,
        createdAt = item.nonBlank("created_at"),
        link = link,
    )
}

internal fun buildNotificationOpenUri(rawLink: String?, schoolId: String?): Uri {
    val webOrigin = BuildConfig.WEB_URL.trimEnd('/')
    val base = when {
        rawLink.isNullOrBlank() -> "vidyalayaa://open/notifications"
        rawLink.startsWith("vidyalayaa://") -> rawLink
        rawLink.startsWith("/") -> "vidyalayaa://open$rawLink"
        webOrigin.isNotBlank() && rawLink.startsWith(webOrigin) -> rawLink.replace(webOrigin, "vidyalayaa://open")
        else -> "vidyalayaa://open/${rawLink.removePrefix("https://app.vidyalayaa.com").trimStart('/')}"
    }
    val parsed = Uri.parse(base)
    if (schoolId.isNullOrBlank() || !parsed.getQueryParameter("school_id").isNullOrBlank()) {
        return parsed
    }
    return parsed.buildUpon().appendQueryParameter("school_id", schoolId).build()
}

internal data class NotificationSyncResult(
    val unreadCount: Int,
    val newAlerts: List<FormattedNotification>,
    val totalFetchedIds: List<String>,
)

internal fun evaluateNotificationDelta(
    items: List<JsonObject>,
    isRead: (JsonObject) -> Boolean,
    alreadySeeded: Boolean,
    seenIds: Set<String>,
): NotificationSyncResult {
    var unread = 0
    val newAlerts = mutableListOf<FormattedNotification>()
    val allIds = mutableListOf<String>()

    items.forEach { item ->
        val id = item.string("id").orEmpty()
        if (id.isNotBlank()) allIds += id
        val read = isRead(item)
        if (!read) unread += 1
        if (alreadySeeded && id.isNotBlank() && id !in seenIds && !read) {
            newAlerts += formatNotificationContent(item)
        }
    }
    return NotificationSyncResult(unread, newAlerts, allIds)
}

/** Synchronizes notification inbox, updates persistent alert tracking, and optionally raises system tray alerts. */
internal suspend fun syncNotifications(
    container: AppContainer,
    me: Me,
    allowSystemBanner: Boolean,
): Int {
    val schoolId = me.school?.schoolId?.takeIf { it.isNotBlank() } ?: return 0
    if (!me.can("notifications.read")) return 0

    val res = container.repo.notifications(mapOf("page" to "1", "page_size" to "30"))
    val items = res.objects("data").ifEmpty { res.objects("notifications") }
    val settings = container.settings
    val alreadySeeded = settings.notificationsSeeded(me.id, schoolId)
    val seenIds = settings.notifiedIds(me.id, schoolId)

    val delta = evaluateNotificationDelta(
        items = items,
        isRead = { item ->
            val id = item.string("id").orEmpty()
            val apiRead = item.bool("read") == true ||
                item.bool("is_read") == true ||
                !item.nonBlank("read_at").isNullOrBlank()
            apiRead || settings.isNotificationRead(me.id, schoolId, id, item.nonBlank("created_at"))
        },
        alreadySeeded = alreadySeeded,
        seenIds = seenIds,
    )

    if (delta.totalFetchedIds.isNotEmpty() || !alreadySeeded) {
        settings.recordNotifiedIds(me.id, schoolId, delta.totalFetchedIds)
    }

    val context = VidyalayaaApp.instance
    if (allowSystemBanner &&
        delta.newAlerts.isNotEmpty() &&
        settings.deviceNotificationsEnabled(me.id, schoolId) &&
        PushRegistrar.hasOsNotificationPermission(context)
    ) {
        if (delta.newAlerts.size <= 3) {
            delta.newAlerts.forEach { alert ->
                PushRegistrar.showSystemNotification(
                    context = context,
                    title = alert.title,
                    body = alert.body,
                    link = alert.link,
                    schoolId = schoolId,
                    notificationIdSeed = alert.id.ifBlank { alert.title },
                )
            }
        } else {
            delta.newAlerts.take(2).forEach { alert ->
                PushRegistrar.showSystemNotification(
                    context = context,
                    title = alert.title,
                    body = alert.body,
                    link = alert.link,
                    schoolId = schoolId,
                    notificationIdSeed = alert.id.ifBlank { alert.title },
                )
            }
            PushRegistrar.showSystemNotification(
                context = context,
                title = me.school.schoolName.ifBlank { "Vidyalayaa" },
                body = "${delta.newAlerts.size} new school notifications awaiting review.",
                link = "/notifications",
                schoolId = schoolId,
                notificationIdSeed = "batch:${delta.newAlerts.first().id}",
            )
        }
        NotificationBus.emitUpdated()
    }

    return res.get("unread_count")?.toString()?.toIntOrNull() ?: delta.unreadCount
}

class PushRegistrar(
    private val api: ApiClient,
    private val settings: AppSettings,
) {
    val available: Boolean
        get() = FirebaseApp.getApps(VidyalayaaApp.instance).isNotEmpty()

    suspend fun registerIfPossible(userId: String = "", schoolId: String = settings.selectedSchoolId): Boolean {
        if (!available || schoolId.isBlank()) return false
        val token = withTimeoutOrNull(15_000) { currentToken() } ?: return false
        if (token.isBlank()) return false
        val tokenHash = hash(token)
        val saved = if (userId.isNotBlank()) settings.pushRegistrationHash(userId, schoolId) else settings.pushTokenHash
        if (saved == tokenHash) return true
        return runCatching {
            val response = api.post(
                "/push-tokens",
                buildJsonObject {
                    put("token", token)
                    put("platform", "ANDROID")
                },
            )
            val hashValue = (response as? JsonObject)
                ?.let { (it["token_hash"] ?: (it["data"] as? JsonObject)?.get("token_hash")) }
                ?.toString()?.trim('"')
            val resolvedHash = hashValue?.takeIf { it.isNotBlank() } ?: tokenHash
            settings.pushTokenHash = resolvedHash
            if (userId.isNotBlank()) settings.setPushRegistrationHash(userId, schoolId, resolvedHash)
            true
        }.getOrDefault(false)
    }

    suspend fun unregister(userId: String = "", schoolId: String = settings.selectedSchoolId): Boolean {
        val hashValue = (if (userId.isNotBlank() && schoolId.isNotBlank()) {
            settings.pushRegistrationHash(userId, schoolId)
        } else null) ?: settings.pushTokenHash ?: return false
        return runCatching {
            api.delete(
                "/push-tokens",
                buildJsonObject { put("token_hash", hashValue) },
            )
            if (userId.isNotBlank() && schoolId.isNotBlank()) {
                settings.setPushRegistrationHash(userId, schoolId, null)
            } else {
                settings.pushTokenHash = null
            }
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

        const val CHANNEL = "vidyalayaa_alerts"

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }

        fun hasOsNotificationPermission(context: Context): Boolean {
            val permissionOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            return permissionOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        fun maskNotificationIfLocked(
            appLockEnabled: Boolean,
            title: String,
            body: String,
        ): Pair<String, String> =
            if (appLockEnabled) {
                "Vidyalayaa" to "You have a new school update. Unlock Vidyalayaa to view."
            } else {
                title.ifBlank { "Vidyalayaa" } to body.ifBlank { "A school update is available." }
            }

        fun showSystemNotification(
            context: Context,
            title: String,
            body: String,
            link: String? = "/notifications",
            schoolId: String? = null,
            notificationIdSeed: String = title,
        ) {
            ensureChannel(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

            val appLockEnabled = AppSettings(context).appLockEnabled
            val (safeTitle, safeBody) = maskNotificationIfLocked(appLockEnabled, title, body)

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                data = buildNotificationOpenUri(link, schoolId)
            }
            val requestCode = notificationIdSeed.hashCode()
            val pending = PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val publicVersion = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(android.graphics.Color.parseColor("#47651B"))
                .setContentTitle("Vidyalayaa")
                .setContentText("New school update")
                .build()
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(android.graphics.Color.parseColor("#47651B"))
                .setContentTitle(safeTitle)
                .setContentText(safeBody)
                .setStyle(NotificationCompat.BigTextStyle().bigText(safeBody))
                .setVisibility(
                    if (appLockEnabled) NotificationCompat.VISIBILITY_PRIVATE
                    else NotificationCompat.VISIBILITY_PUBLIC,
                )
                .setPublicVersion(publicVersion)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(requestCode, notification)
            } catch (_: SecurityException) {
                // Permission revoked concurrently between checkSelfPermission and notify().
            }
        }
    }
}

class NotificationSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as? VidyalayaaApp)?.container ?: return Result.success()
        if (container.auth.session == null) return Result.success()
        val refreshed = runCatching { container.auth.refreshIfNeeded(false) }.getOrNull() ?: return Result.retry()
        if (refreshed.accessToken.isBlank()) return Result.success()
        val schoolId = container.settings.selectedSchoolId
        val cachedRaw = if (schoolId.isNotBlank()) container.secureStore.cached("me:$schoolId") else null
        val me = cachedRaw?.let { raw ->
            runCatching { Me.from(Json { ignoreUnknownKeys = true }.parseToJsonElement(raw).jsonObject) }.getOrNull()
        } ?: runCatching { container.repo.me() }.getOrNull() ?: return Result.retry()

        val activeSchool = me.school?.schoolId ?: return Result.success()
        if (!container.settings.deviceNotificationsEnabled(me.id, activeSchool)) return Result.success()
        return runCatching {
            syncNotifications(container, me, allowSystemBanner = true)
            Result.success()
        }.getOrElse { Result.retry() }
    }

    companion object {
        private const val WORK_NAME = "vidyalayaa_notification_sync"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<NotificationSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()
            runCatching {
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request,
                )
            }
        }

        fun cancel(context: Context) {
            runCatching { WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME) }
        }
    }
}

class VidyalayaaMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val container = (application as? VidyalayaaApp)?.container ?: return
        // Re-register on the next authenticated workspace sync without leaking tokens when signed out.
        container.settings.clearPushRegistrations()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val container = (application as? VidyalayaaApp)?.container ?: return
        val data = message.data
        val title = message.notification?.title ?: data["title"] ?: "Vidyalayaa"
        val body = message.notification?.body ?: data["body"] ?: data["message"] ?: "A school update is available."
        val link = data["link"] ?: data["url"] ?: data["deep_link"] ?: data["route"] ?: "/notifications"
        val schoolId = data["school_id"] ?: container.settings.selectedSchoolId
        val deliveryId = data["delivery_id"] ?: message.messageId ?: "$title:$body"
        val userId = container.auth.session?.userId.orEmpty()

        if (userId.isNotBlank() && schoolId.isNotBlank()) {
            if (!container.settings.deviceNotificationsEnabled(userId, schoolId)) {
                NotificationBus.emitUpdated()
                return
            }
            container.settings.recordNotifiedIds(userId, schoolId, listOf(deliveryId))
        }

        PushRegistrar.showSystemNotification(
            context = this,
            title = title,
            body = body,
            link = link,
            schoolId = schoolId.takeIf { it.isNotBlank() },
            notificationIdSeed = deliveryId,
        )
        NotificationBus.emitUpdated()
    }
}
