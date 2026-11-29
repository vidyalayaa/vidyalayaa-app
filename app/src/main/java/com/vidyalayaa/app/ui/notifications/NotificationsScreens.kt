package com.vidyalayaa.app.ui.notifications

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.array
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.push.NotificationBus
import com.vidyalayaa.app.push.NotificationSyncWorker
import com.vidyalayaa.app.push.PushRegistrar
import com.vidyalayaa.app.push.formatNotificationContent
import com.vidyalayaa.app.push.syncNotifications
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.ui.shell.normalizeRoute
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.relativeTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.OffsetDateTime

private val NOTIFICATION_KINDS = listOf(
    "STUDENT_ARRIVED",
    "STUDENT_DEPARTED",
    "STUDENT_ABSENT",
    "ATTENDANCE_CORRECTED",
    "FEE_REMINDER",
    "ANNOUNCEMENT",
    "DEVICE_ALERT",
    "SUBSCRIPTION_UPDATE",
    "CUSTOM",
)

private val NOTIFICATION_ROLES = listOf(
    "school_admin" to "School Admin",
    "principal" to "Principal",
    "teacher" to "Teacher",
    "finance_staff" to "Finance Staff",
    "parent" to "Parent",
    "student" to "Student",
)

/** Shared device notification permission, background sync & FCM registration card. */
@Composable
fun NotificationDeviceCard(
    container: AppContainer,
    me: Me,
    busy: Boolean,
    onBusyChange: (Boolean) -> Unit,
    onNotice: (String) -> Unit,
    onError: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val schoolId = me.school?.schoolId.orEmpty()

    var osPermitted by remember { mutableStateOf(PushRegistrar.hasOsNotificationPermission(context)) }
    var deviceEnabled by remember(me.id, schoolId) {
        mutableStateOf(container.settings.deviceNotificationsEnabled(me.id, schoolId))
    }

    fun activateNotifications() {
        onBusyChange(true)
        scope.launch {
            runCatching {
                container.settings.setDeviceNotificationsEnabled(me.id, schoolId, true)
                deviceEnabled = true
                NotificationSyncWorker.schedule(context)
                val fcmSynced = if (container.push.available && me.can("notifications.push")) {
                    container.push.registerIfPossible(me.id, schoolId)
                } else false
                if (me.can("notifications.read")) {
                    syncNotifications(container, me, allowSystemBanner = false)
                }
                NotificationBus.emitUpdated()
                fcmSynced
            }.onSuccess { fcmSynced ->
                osPermitted = PushRegistrar.hasOsNotificationPermission(context)
                onNotice(
                    when {
                        fcmSynced -> "Notifications and Firebase push alerts enabled for this school."
                        !container.push.available -> "In-app and background school notifications enabled on this device."
                        else -> "Notifications enabled for this school on this device."
                    },
                )
            }.onFailure { onError(it.friendlyMessage()) }
            onBusyChange(false)
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        osPermitted = granted && PushRegistrar.hasOsNotificationPermission(context)
        if (granted) {
            activateNotifications()
        } else {
            onError("Allow notifications in Android settings so school alerts appear in the notification bar.")
        }
    }

    val settingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        osPermitted = PushRegistrar.hasOsNotificationPermission(context)
        if (osPermitted) {
            activateNotifications()
        }
    }

    fun openAndroidNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        }
        runCatching { settingsLauncher.launch(intent) }
    }

    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Notifications, contentDescription = null, tint = palette.accentInk)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Notifications on this device", style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        !osPermitted -> "System notification permission is off. Allow alerts so updates appear in your notification bar."
                        !deviceEnabled -> "Device alerts are currently paused for this school."
                        container.push.available -> "Receiving instant Firebase push notifications and live inbox updates."
                        else -> "Receiving live school alerts and background sync notifications on this device."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
            }
            StatusBadge(
                text = when {
                    !osPermitted -> "OS BLOCKED"
                    deviceEnabled -> "ACTIVE"
                    else -> "PAUSED"
                },
                positive = osPermitted && deviceEnabled,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                enabled = !busy,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else if (!PushRegistrar.hasOsNotificationPermission(context)) {
                        openAndroidNotificationSettings()
                    } else {
                        activateNotifications()
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text(if (!osPermitted) "Allow notifications" else "Enable notifications") }
            if (!osPermitted) {
                TextButton(enabled = !busy, onClick = { openAndroidNotificationSettings() }) {
                    Text("Settings")
                }
            } else {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        onBusyChange(true)
                        scope.launch {
                            container.settings.setDeviceNotificationsEnabled(me.id, schoolId, false)
                            deviceEnabled = false
                            NotificationSyncWorker.cancel(context)
                            runCatching { container.push.unregister(me.id, schoolId) }
                            NotificationBus.emitUpdated()
                            onNotice("Notifications paused on this device.")
                            onBusyChange(false)
                        }
                    },
                ) { Text("Disable") }
            }
        }
    }
}

@Composable
fun NotificationsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val palette = MaterialTheme.brand
    val role = me.school?.role ?: me.role
    val manage = me.can("notifications.manage")
    val history = role in listOf("school_admin", "principal")

    var tab by remember { mutableStateOf("inbox") }
    var busy by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        PageHeading(
            title = "Notifications",
            subtitle = if (manage) "Reach your school community and manage school alerts."
            else "Updates from your school, all in one place.",
        )

        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NotificationDeviceCard(
                container = container,
                me = me,
                busy = busy,
                onBusyChange = { busy = it },
                onNotice = { statusError = null; statusNotice = it; refresh++ },
                onError = { statusNotice = null; statusError = it },
            )

            // Tabs strip
            val tabs = buildList {
                add("inbox" to "My notifications")
                if (manage) add("compose" to "Send notification")
                if (history) add("history" to "School history")
                if (manage) add("settings" to "Automatic alerts")
            }
            if (tabs.size > 1) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tabs.forEach { (key, label) ->
                        FilterChip(
                            selected = tab == key,
                            onClick = { tab = key; statusError = null },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent,
                                selectedLabelColor = palette.onAccent,
                            ),
                        )
                    }
                }
            }

            statusNotice?.let {
                Surface(shape = RoundedCornerShape(10.dp), color = palette.accentSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(it, modifier = Modifier.padding(12.dp), color = palette.accentInk, style = MaterialTheme.typography.bodySmall)
                }
            }
            statusError?.let {
                Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall)
            }

            when (tab) {
                "compose" -> ComposeNotificationTab(
                    container = container,
                    onSent = {
                        statusNotice = "Notification queued. Follow delivery in School history."
                        tab = if (history) "history" else "inbox"
                        refresh++
                    },
                    onError = { statusError = it },
                )
                "history" -> SchoolHistoryTab(
                    container = container,
                    manage = manage,
                    refreshTrigger = refresh,
                    onNotice = { statusNotice = it; refresh++ },
                    onError = { statusError = it },
                )
                "settings" -> AlertSettingsTab(
                    container = container,
                    onSaved = { statusNotice = "School notification settings saved." },
                    onError = { statusError = it },
                )
                else -> InboxTab(
                    container = container,
                    me = me,
                    nav = nav,
                    refreshTrigger = refresh,
                    onRefresh = { refresh++ },
                    onNotice = { statusNotice = it },
                )
            }
        }
    }
}

@Composable
private fun InboxTab(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
    refreshTrigger: Int,
    onRefresh: () -> Unit,
    onNotice: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val schoolId = me.school?.schoolId.orEmpty()
    val notifTick by NotificationBus.updates.collectAsStateWithLifecycle()
    var page by remember { mutableIntStateOf(1) }
    val pageSize = 25
    var total by remember { mutableIntStateOf(0) }
    var notifications by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var unreadOnly by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }

    LaunchedEffect(refreshTrigger, page, notifTick, me.id, schoolId) {
        if (!me.can("notifications.read")) {
            notifications = emptyList()
            total = 0
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = null
        try {
            val res = container.repo.notifications(
                mapOf("page" to page.toString(), "page_size" to pageSize.toString()),
            )
            val rows = res.objects("data").ifEmpty { res.objects("notifications") }
            notifications = rows
            total = res.int("total") ?: rows.size
            if (rows.isNotEmpty()) {
                container.settings.recordNotifiedIds(me.id, schoolId, rows.mapNotNull { it.string("id") })
            }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    fun isItemRead(item: JsonObject): Boolean {
        val id = item.string("id").orEmpty()
        val apiRead = item.bool("read") == true ||
            item.bool("is_read") == true ||
            !item.nonBlank("read_at").isNullOrBlank()
        return apiRead || container.settings.isNotificationRead(me.id, schoolId, id, item.nonBlank("created_at"))
    }

    val unreadItems = notifications.filter { !isItemRead(it) }
    val visible = if (unreadOnly) unreadItems else notifications

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(!unreadOnly, { unreadOnly = false }, { Text("All ($total)") })
            FilterChip(unreadOnly, { unreadOnly = true }, { Text("Unread (${unreadItems.size})") })
        }
        if (unreadItems.isNotEmpty()) {
            TextButton(onClick = {
                val ids = unreadItems.mapNotNull { it.string("id") }
                val latestMs = notifications.mapNotNull { item ->
                    val raw = item.nonBlank("created_at") ?: return@mapNotNull null
                    runCatching { Instant.parse(raw).toEpochMilli() }.getOrElse {
                        runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
                    }
                }.maxOrNull() ?: System.currentTimeMillis()
                container.settings.markNotificationsRead(me.id, schoolId, ids, readUpToEpochMs = latestMs)
                NotificationBus.emitUpdated()
                onNotice("All notifications marked as read.")
            }) {
                Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Mark all read")
            }
        }
    }

    when {
        loading -> InlineLoading()
        error != null -> ErrorState(error!!, offline) { onRefresh() }
        visible.isEmpty() -> EmptyState("All caught up", "You have no alerts matching this filter.")
        else -> {
            visible.forEach { item ->
                val formatted = formatNotificationContent(item)
                val isRead = isItemRead(item)

                SurfaceCard(
                    onClick = {
                        if (!isRead && formatted.id.isNotBlank()) {
                            container.settings.markNotificationsRead(me.id, schoolId, listOf(formatted.id))
                            NotificationBus.emitUpdated()
                        }
                        val target = normalizeRoute(formatted.link)
                        if (!target.isNullOrBlank() && target != "notifications") {
                            runCatching { nav.navigate(target) { launchSingleTop = true } }
                        }
                    },
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier
                                .padding(top = 6.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (!isRead) palette.accentInk else palette.line),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    formatted.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isRead) FontWeight.Normal else FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusBadge(formatted.kind.pretty(), roleBadge = true)
                            }
                            if (formatted.body.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(formatted.body, style = MaterialTheme.typography.bodyMedium, color = if (isRead) palette.muted else palette.ink)
                            }
                            if (!formatted.createdAt.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(relativeTime(formatted.createdAt), style = MaterialTheme.typography.labelSmall, color = palette.muted)
                            }
                        }
                    }
                }
            }

            if (total > pageSize || page > 1) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(enabled = page > 1, onClick = { page -= 1 }) { Text("Previous") }
                    Text("Page $page · $total records", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    OutlinedButton(enabled = page * pageSize < total, onClick = { page += 1 }) { Text("Next") }
                }
            }
        }
    }
}

@Composable
private fun ComposeNotificationTab(
    container: AppContainer,
    onSent: () -> Unit,
    onError: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("MEMBERS") } // MEMBERS | ROLES | ALL
    var selectedRoles by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var memberSearch by remember { mutableStateOf("") }
    var members by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var membersLoading by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<JsonObject?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(audience, memberSearch) {
        if (audience != "MEMBERS") return@LaunchedEffect
        delay(250)
        membersLoading = true
        runCatching { container.repo.notificationsMembers(memberSearch.trim().takeIf { it.isNotEmpty() }) }
            .onSuccess { members = it.objects("data") }
            .onFailure { onError(it.friendlyMessage()) }
        membersLoading = false
    }

    SurfaceCard {
        Text("A message for your community", style = MaterialTheme.typography.titleMedium)
        Text("Select active school accounts. No contact details leave your school.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
        Spacer(Modifier.height(10.dp))
        LabeledField("Title (max 120)", title, { if (it.length <= 120) title = it })
        Spacer(Modifier.height(8.dp))
        LabeledField("Message (max 1000)", body, { if (it.length <= 1000) body = it }, singleLine = false)
        Spacer(Modifier.height(8.dp))
        SelectField(
            label = "Send to",
            value = audience,
            options = listOf("MEMBERS", "ROLES", "ALL"),
            labels = mapOf("MEMBERS" to "Selected members", "ROLES" to "Selected roles", "ALL" to "Entire school"),
            onChange = { audience = it },
        )
        Spacer(Modifier.height(8.dp))
        when (audience) {
            "ROLES" -> {
                Text("Recipient roles", style = MaterialTheme.typography.titleSmall)
                NOTIFICATION_ROLES.forEach { (rKey, rLabel) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = rKey in selectedRoles,
                            onCheckedChange = { c ->
                                selectedRoles = if (c) (selectedRoles + rKey).distinct() else selectedRoles.filter { it != rKey }
                            },
                        )
                        Text(rLabel, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            "ALL" -> Text("All active accounts in this school will receive this message.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
            "MEMBERS" -> {
                OutlinedTextField(
                    value = memberSearch,
                    onValueChange = { memberSearch = it },
                    label = { Text("Find members by name or email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${selectedIds.size} selected", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { selectedIds = emptyList() }) { Text("Clear selection") }
                }
                if (membersLoading) InlineLoading()
                members.forEach { m ->
                    val uid = m.string("user_id") ?: m.string("id").orEmpty()
                    val devices = m.int("push_devices") ?: 0
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIds = if (uid in selectedIds) selectedIds.filter { it != uid } else (selectedIds + uid)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = uid in selectedIds, onCheckedChange = { c ->
                            selectedIds = if (c) (selectedIds + uid).distinct() else selectedIds.filter { it != uid }
                        })
                        Column(Modifier.weight(1f)) {
                            Text(m.nonBlank("full_name") ?: m.nonBlank("email") ?: "Member", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${(m.nonBlank("role") ?: "").pretty()} · " + if (devices > 0) "$devices push device(s)" else "Push not enabled",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                            )
                        }
                    }
                }
            }
        }
        val recipientValid = audience == "ALL" ||
            (audience == "ROLES" && selectedRoles.isNotEmpty()) ||
            (audience == "MEMBERS" && selectedIds.isNotEmpty())
        if (!recipientValid) {
            Text(
                text = if (audience == "ROLES") "Select at least one recipient role." else "Select at least one member.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
            )
        }
        Spacer(Modifier.height(10.dp))
        Button(
            enabled = !busy && title.isNotBlank() && body.isNotBlank() && recipientValid,
            onClick = {
                busy = true
                scope.launch {
                    runCatching {
                        container.repo.previewNotification(
                            buildJsonObject {
                                put("title", title.trim())
                                put("body", body.trim())
                                put("audience", audience)
                                put("roles", buildJsonArray { selectedRoles.forEach { add(JsonPrimitive(it)) } })
                                put("user_ids", buildJsonArray { selectedIds.forEach { add(JsonPrimitive(it)) } })
                            },
                        )
                    }.onSuccess { preview = it }
                        .onFailure { onError(it.friendlyMessage()) }
                    busy = false
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (busy) "Checking recipients…" else "Review recipients")
        }
    }

    preview?.let { p ->
        val uids = p.array("user_ids")?.map { it.toString().trim('"') }.orEmpty()
        AlertDialog(
            onDismissRequest = { if (!busy) preview = null },
            containerColor = palette.surface,
            title = { Text("Confirm notification") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(body, style = MaterialTheme.typography.bodySmall)
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.accentSoft, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${p.int("recipients") ?: uids.size} recipient(s) · ${p.int("push_ready") ?: 0} with push enabled · ${p.int("devices") ?: 0} device(s)",
                            modifier = Modifier.padding(10.dp),
                            color = palette.accentInk,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                container.repo.sendNotification(
                                    buildJsonObject {
                                        put("title", title.trim())
                                        put("body", body.trim())
                                        put("audience", audience)
                                        put(
                                            "roles",
                                            buildJsonArray {
                                                if (audience == "ROLES") selectedRoles.forEach { add(JsonPrimitive(it)) }
                                            },
                                        )
                                        put(
                                            "user_ids",
                                            buildJsonArray {
                                                if (audience == "MEMBERS") selectedIds.forEach { add(JsonPrimitive(it)) }
                                            },
                                        )
                                    },
                                )
                            }.onSuccess {
                                preview = null
                                title = ""
                                body = ""
                                selectedIds = emptyList()
                                onSent()
                            }.onFailure { onError(it.friendlyMessage()) }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text(if (busy) "Queuing…" else "Queue notification") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { preview = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SchoolHistoryTab(
    container: AppContainer,
    manage: Boolean,
    refreshTrigger: Int,
    onNotice: (String) -> Unit,
    onError: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var detailsMessageId by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(1) }
    val pageSize = 25
    var total by remember { mutableIntStateOf(0) }
    var messages by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var deliveries by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reasonAction by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) } // title, id, isCancel
    var reasonText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(refreshTrigger, kind, status, detailsMessageId, page) {
        loading = true
        error = null
        try {
            if (detailsMessageId != null) {
                val res = container.repo.notificationDeliveries(detailsMessageId!!)
                deliveries = res.objects("data")
                total = res.int("total") ?: deliveries.size
            } else {
                val res = container.repo.notificationHistory(
                    buildMap {
                        if (kind.isNotBlank()) put("kind", kind)
                        if (status.isNotBlank()) put("status", status)
                        put("page", page.toString())
                        put("page_size", pageSize.toString())
                    },
                )
                messages = res.objects("data")
                total = res.int("total") ?: messages.size
            }
        } catch (e: Throwable) {
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    if (detailsMessageId != null) {
        OutlinedButton(onClick = { detailsMessageId = null; page = 1 }) { Text("Back to school history") }
    } else {
        SurfaceCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    SelectField(
                        label = "Type",
                        value = kind,
                        options = listOf("") + NOTIFICATION_KINDS,
                        labels = (listOf("") + NOTIFICATION_KINDS).associateWith { if (it.isBlank()) "All types" else it.pretty() },
                        onChange = { kind = it; page = 1 },
                    )
                }
                Box(Modifier.weight(1f)) {
                    val statuses = listOf("", "PENDING", "PROCESSING", "COMPLETED", "DEAD")
                    SelectField(
                        label = "Status",
                        value = status,
                        options = statuses,
                        labels = statuses.associateWith { if (it.isBlank()) "All" else it.pretty() },
                        onChange = { status = it; page = 1 },
                    )
                }
            }
        }
    }

    val list = if (detailsMessageId != null) deliveries else messages
    when {
        loading -> InlineLoading()
        error != null -> ErrorState(error!!, false) { onNotice("Refreshed.") }
        list.isEmpty() -> EmptyState("No delivery records found")
        else -> {
            list.forEach { n ->
                val id = n.string("id").orEmpty()
                val formatted = formatNotificationContent(n)
                val msgTitle = if (detailsMessageId != null) {
                    n.nonBlank("full_name") ?: n.nonBlank("email") ?: formatted.title
                } else formatted.title
                val msgStatus = n.nonBlank("status") ?: ""
                val lastErr = n.nonBlank("last_error")
                SurfaceCard(
                    onClick = if (detailsMessageId == null && id.isNotBlank()) ({ detailsMessageId = id; page = 1 }) else null,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(msgTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                listOfNotNull(
                                    n.nonBlank("kind")?.pretty(),
                                    n.nonBlank("channel"),
                                    n.int("recipients")?.let { "$it recipients" },
                                    n.int("accepted")?.let { "$it accepted" },
                                    n.int("failed")?.takeIf { it > 0 }?.let { "$it failed" },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                            )
                            lastErr?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = palette.dangerInk) }
                        }
                        StatusBadge(msgStatus.pretty(), positive = msgStatus in listOf("COMPLETED", "ACCEPTED", "DELIVERED"))
                    }
                    if (manage && detailsMessageId == null && msgStatus in listOf("PENDING", "QUEUED")) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = { reasonAction = Triple("Cancel pending notification", id, true); reasonText = "" }) {
                            Text("Cancel queued")
                        }
                    }
                    val canRetry = manage && detailsMessageId != null && (
                        msgStatus in listOf("FAILED", "DEAD") ||
                            (msgStatus == "SUPPRESSED" && lastErr in listOf("NO_ENABLED_DEVICE", "SCHOOL_POLICY_DISABLED"))
                        )
                    if (canRetry) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = { reasonAction = Triple("Retry delivery", id, false); reasonText = "" }) {
                            Text("Retry delivery")
                        }
                    }
                }
            }
            if (detailsMessageId == null && (total > pageSize || page > 1)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(enabled = page > 1, onClick = { page -= 1 }) { Text("Previous") }
                    Text("Page $page · $total records", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    OutlinedButton(enabled = page * pageSize < total, onClick = { page += 1 }) { Text("Next") }
                }
            }
        }
    }

    reasonAction?.let { (dialogTitle, targetId, isCancel) ->
        AlertDialog(
            onDismissRequest = { if (!busy) reasonAction = null },
            containerColor = palette.surface,
            title = { Text(dialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Actions are recorded in your school's audit history.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    LabeledField("Reason (min 5 characters)", reasonText, { reasonText = it }, singleLine = false)
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy && reasonText.trim().length >= 5,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                if (isCancel) container.repo.cancelNotification(targetId, reasonText.trim())
                                else container.repo.retryNotification(targetId, reasonText.trim())
                            }.onSuccess {
                                reasonAction = null
                                onNotice("Notification updated.")
                            }.onFailure { onError(it.friendlyMessage()) }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text(if (busy) "Working…" else "Confirm") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { reasonAction = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AlertSettingsTab(
    container: AppContainer,
    onSaved: () -> Unit,
    onError: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var version by remember { mutableIntStateOf(0) }
    var enabled by remember { mutableStateOf(true) }
    var channels by remember { mutableStateOf(mapOf("PUSH" to true, "EMAIL" to true, "SMS" to false)) }
    var kinds by remember { mutableStateOf(NOTIFICATION_KINDS.associateWith { true }) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val s = container.repo.notificationSettings()
            version = s.int("version") ?: 0
            enabled = s.bool("enabled") ?: true
            val ch = s.obj("channels")
            if (ch != null) {
                channels = mapOf(
                    "PUSH" to (ch.bool("PUSH") ?: true),
                    "EMAIL" to (ch.bool("EMAIL") ?: true),
                    "SMS" to (ch.bool("SMS") ?: false),
                )
            }
            val kd = s.obj("kinds")
            if (kd != null) {
                kinds = NOTIFICATION_KINDS.associateWith { k -> kd.bool(k) ?: true }
            }
        } catch (e: Throwable) {
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    when {
        loading -> InlineLoading()
        error != null -> ErrorState(error!!, false) { reload++ }
        else -> SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Settings, contentDescription = null, tint = palette.accentInk)
                Spacer(Modifier.width(8.dp))
                Text("School alert controls", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Enable school notifications", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }
            HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp))
            Text("Delivery channels", style = MaterialTheme.typography.titleSmall)
            listOf("PUSH" to "Firebase push (FCM)", "EMAIL" to "Email", "SMS" to "SMS").forEach { (k, label) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = channels[k] == true, onCheckedChange = { c -> channels = channels + (k to c) })
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }
            HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp))
            Text("Notification types", style = MaterialTheme.typography.titleSmall)
            NOTIFICATION_KINDS.forEach { k ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = kinds[k] == true, onCheckedChange = { c -> kinds = kinds + (k to c) })
                    Text(k.pretty(), style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                container.repo.updateNotificationSettings(
                                    buildJsonObject {
                                        put("version", version)
                                        put("enabled", enabled)
                                        put("channels", buildJsonObject { channels.forEach { (k, v) -> put(k, v) } })
                                        put("kinds", buildJsonObject { kinds.forEach { (k, v) -> put(k, v) } })
                                    },
                                )
                            }.onSuccess { updated ->
                                version = updated.int("version") ?: (version + 1)
                                onSaved()
                            }
                                .onFailure { onError(it.friendlyMessage()) }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.weight(1f),
                ) { Text(if (busy) "Saving…" else "Save alert settings") }
                OutlinedButton(enabled = !busy, onClick = { reload++ }) { Text("Reload") }
            }
        }
    }
}
