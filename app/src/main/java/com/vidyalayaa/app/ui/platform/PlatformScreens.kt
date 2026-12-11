package com.vidyalayaa.app.ui.platform

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.BuildConfig
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.array
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.double
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.ui.admin.SchoolInfoScreen
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InfoRow
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDateTime
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.relativeTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

private val PLATFORM_SECTIONS = listOf(
    "schools" to "Schools",
    "health" to "Health",
    "devices" to "Devices",
    "firmware" to "Firmware",
    "plans" to "Plans",
    "support-grants" to "Support access",
    "support-requests" to "Support tickets",
    "notifications" to "Push dispatch",
    "notices" to "Notices",
    "audit" to "Audit log",
    "organizations" to "Campus groups",
    "usage" to "Usage",
    "offboarding" to "Offboarding",
)

@Composable
fun PlatformScreen(
    container: AppContainer,
    me: Me,
    section: String,
    nav: NavHostController,
) {
    if (section.startsWith("school-profile:")) {
        val sid = section.removePrefix("school-profile:")
        SchoolInfoScreen(container = container, me = me, nav = nav, schoolId = sid)
        return
    }

    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var search by remember(section) { mutableStateOf("") }
    var page by remember(section) { mutableIntStateOf(1) }
    var refresh by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }

    var showAddSchool by remember { mutableStateOf(false) }
    var showRegisterDevice by remember { mutableStateOf(false) }
    var showGlobalProvisioning by remember { mutableStateOf(false) }
    var showCreateGrant by remember { mutableStateOf(false) }
    var showCreateOrg by remember { mutableStateOf(false) }
    var provisionedSecret by remember { mutableStateOf<JsonObject?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        PageHeading(
            eyebrow = "VIDYALAYAA PLATFORM",
            title = "Every school. One clear view.",
            subtitle = "Partner schools, device inventory, plans, and approved support.",
        )

        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = palette.accentSoft, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Platform access requires MFA. Student records require an approved, time-limited support grant.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accentInk,
                    )
                }
            }

            // Section strip
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PLATFORM_SECTIONS.forEach { (k, lbl) ->
                    FilterChip(
                        selected = section == k,
                        onClick = { if (section != k) nav.navigate("platform/$k") { launchSingleTop = true } },
                        label = { Text(lbl) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                    )
                }
            }

            // Primary action bar matching Platform.tsx
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showAddSchool = true },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add school")
                }
                OutlinedButton(onClick = { showRegisterDevice = true }) { Text("Register hardware") }
                if (section == "devices") {
                    OutlinedButton(onClick = { showGlobalProvisioning = true }) { Text("Provisioning") }
                }
                if (section == "organizations") {
                    OutlinedButton(onClick = { showCreateOrg = true }) { Text("Add organization") }
                }
                if (section == "support-grants") {
                    OutlinedButton(onClick = { showCreateGrant = true }) { Text("Request access") }
                }
            }

            notice?.let {
                Surface(shape = RoundedCornerShape(10.dp), color = palette.successSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(it, modifier = Modifier.padding(12.dp), color = palette.successInk, style = MaterialTheme.typography.bodySmall)
                }
            }

            when (section) {
                "health" -> PlatformHealthPanel(container, refresh)
                "firmware" -> PlatformFirmwarePanel(container, refresh) { notice = it; refresh++ }
                "notifications" -> PlatformNotificationsPanel(container, refresh) { notice = it; refresh++ }
                else -> PlatformPagedListSection(
                    container = container,
                    section = section,
                    nav = nav,
                    search = search,
                    onSearchChange = { search = it; page = 1 },
                    page = page,
                    onPageChange = { page = it },
                    refresh = refresh,
                    onRefresh = { refresh++ },
                    onNotice = { notice = it; refresh++ },
                    onDeviceCredentials = { provisionedSecret = it; refresh++ },
                )
            }
        }
    }

    if (showAddSchool) {
        CreateSchoolDialog(container, { showAddSchool = false }) { showAddSchool = false; notice = "School created."; refresh++ }
    }
    if (showRegisterDevice) {
        RegisterDeviceDialog(container, { showRegisterDevice = false }) { creds ->
            showRegisterDevice = false
            provisionedSecret = creds
            refresh++
        }
    }
    if (showGlobalProvisioning) {
        GlobalProvisioningDialog(container, { showGlobalProvisioning = false }) {
            showGlobalProvisioning = false
            notice = "Global device provisioning updated."
        }
    }
    if (showCreateGrant) {
        CreateSupportGrantDialog(container, { showCreateGrant = false }) {
            showCreateGrant = false
            notice = "Support access requested."
            refresh++
        }
    }
    if (showCreateOrg) {
        CreateOrganizationDialog(container, { showCreateOrg = false }) {
            showCreateOrg = false
            notice = "Organization created."
            refresh++
        }
    }
    provisionedSecret?.let { creds ->
        ProvisioningCredentialsDialog(creds) { provisionedSecret = null }
    }
}

@Composable
private fun PlatformHealthPanel(container: AppContainer, refresh: Int) {
    val palette = MaterialTheme.brand
    var ops by remember { mutableStateOf<JsonObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        runCatching { container.repo.platformGet("/operations") }
            .onSuccess { ops = it }
            .onFailure { error = it.friendlyMessage() }
        loading = false
    }

    when {
        loading -> InlineLoading()
        error != null -> ErrorState(error!!, false) {}
        ops != null -> {
            val metrics = ops!!.obj("metrics") ?: JsonObject(emptyMap())
            val workers = ops!!.objects("workers")
            SectionTitle("Platform metrics")
            metrics.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (k, v) ->
                        StatTile(k.pretty(), v.toString().trim('"'), modifier = Modifier.weight(1f), accent = palette.accentSoft)
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            ops!!.nonBlank("server_time")?.let {
                Text("Observed ${formatDateTime(it)}", style = MaterialTheme.typography.labelSmall, color = palette.muted)
            }
            SectionTitle("Background workers (${workers.size})")
            if (workers.isEmpty()) {
                EmptyState("No active workers", "Start the background worker to process reports and notifications.")
            } else {
                workers.forEach { w ->
                    val state = w.nonBlank("state") ?: "UNKNOWN"
                    val ready = w.bool("ready") == true
                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(w.nonBlank("worker_name") ?: w.string("id") ?: "Worker", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Seen ${relativeTime(w.nonBlank("last_seen_at"))} · Success ${w.nonBlank("last_success_at")?.let { relativeTime(it) } ?: "—"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted,
                                )
                                w.nonBlank("last_error_code")?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = palette.dangerInk) }
                            }
                            StatusBadge(if (state == "RUNNING" && !ready) "NOT_READY" else state, positive = state == "RUNNING" && ready)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformFirmwarePanel(
    container: AppContainer,
    refresh: Int,
    onDone: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var releases by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var imageBytes by remember { mutableStateOf<Pair<ByteArray, String>?>(null) }
    var manifestJson by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var pendingToggle by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var approvalReason by remember { mutableStateOf("") }
    var acceptanceRef by remember { mutableStateOf("") }
    var devices by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var inspectDevice by remember { mutableStateOf<JsonObject?>(null) }
    var verifyDevice by remember { mutableStateOf<JsonObject?>(null) }
    var assignDevice by remember { mutableStateOf<JsonObject?>(null) }

    val binPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val (b, name, _) = container.files.readUri(uri, 16L * 1024L * 1024L)
                    imageBytes = b to name
                }.onFailure { error = it.friendlyMessage() }
            }
        }
    }

    LaunchedEffect(refresh) {
        loading = true
        runCatching {
            releases = container.repo.platformGet("/firmware-releases", mapOf("page" to "1")).objects("data")
            devices = container.repo.platformGet("/devices", mapOf("page" to "1")).objects("data")
        }.onFailure { error = it.friendlyMessage() }
        loading = false
    }

    SurfaceCard {
        Text("Publish signed firmware release", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = { binPicker.launch(arrayOf("application/octet-stream", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(imageBytes?.second ?: "Choose signed .bin image")
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = manifestJson,
            onValueChange = { manifestJson = it },
            label = { Text("Release manifest JSON") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.height(8.dp))
        Button(
            enabled = !busy && imageBytes != null && manifestJson.isNotBlank(),
            onClick = {
                val (b, name) = imageBytes ?: return@Button
                busy = true
                scope.launch {
                    runCatching { container.repo.uploadFirmwareRelease(b, name, manifestJson.trim()) }
                        .onSuccess { imageBytes = null; manifestJson = ""; onDone("Release published (disabled by default).") }
                        .onFailure { error = it.friendlyMessage() }
                    busy = false
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (busy) "Uploading…" else "Publish signed release") }
    }

    if (loading) InlineLoading()
    else releases.forEach { rel ->
        val version = rel.nonBlank("version").orEmpty()
        val enabled = rel.bool("enabled") == true
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${version.ifBlank { "Release" }} · ${rel.nonBlank("channel") ?: ""}", style = MaterialTheme.typography.titleSmall)
                    Text("${rel.nonBlank("hardware_model") ?: ""} · Sec v${rel.int("security_version") ?: 0}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                }
                StatusBadge(if (enabled) "ENABLED" else "DISABLED", positive = enabled)
            }
            if (version.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    enabled = !busy,
                    onClick = {
                        approvalReason = ""
                        acceptanceRef = ""
                        pendingToggle = version to !enabled
                    },
                ) { Text(if (enabled) "Disable release" else "Enable accepted release") }
            }
        }
    }

    pendingToggle?.let { (ver, targetEnabled) ->
        AlertDialog(
            onDismissRequest = { if (!busy) pendingToggle = null },
            containerColor = palette.surface,
            title = { Text(if (targetEnabled) "Enable firmware $ver" else "Disable firmware $ver") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledField("Reason (min 10 chars) *", approvalReason, { approvalReason = it }, singleLine = false)
                    LabeledField("Acceptance / sign-off ref (min 10 chars) *", acceptanceRef, { acceptanceRef = it })
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy && approvalReason.trim().length >= 10 && acceptanceRef.trim().length >= 10,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                container.repo.platformPatch(
                                    "/firmware-releases/$ver",
                                    buildJsonObject {
                                        put("enabled", targetEnabled)
                                        put("reason", approvalReason.trim())
                                        put("acceptance_ref", acceptanceRef.trim())
                                    },
                                )
                            }.onSuccess {
                                pendingToggle = null
                                onDone(if (targetEnabled) "Release enabled." else "Release disabled.")
                            }.onFailure {
                                pendingToggle = null
                                error = it.friendlyMessage()
                            }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text(if (busy) "Saving…" else "Confirm") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { pendingToggle = null }) { Text("Cancel") } },
        )
    }

    if (!loading && devices.isNotEmpty()) {
        SectionTitle("Reader hardware & update assignments (${devices.size})")
        devices.forEach { dev ->
            val sync = otaSyncState(dev)
            val conn = dev.nonBlank("connectivity") ?: "OFFLINE"
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(dev.nonBlank("device_code") ?: "Device", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${dev.nonBlank("school_name") ?: "Unassigned"} · FW ${dev.nonBlank("firmware_version") ?: "—"} · OTA ${dev.nonBlank("assigned_ota_version") ?: "—"} (${sync.code})",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                        )
                    }
                    StatusBadge(conn, positive = conn == "ONLINE")
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { inspectDevice = dev }) { Text("Inspect") }
                    OutlinedButton(onClick = { verifyDevice = dev }) { Text("Verify hardware") }
                    OutlinedButton(onClick = { assignDevice = dev }) { Text("Assign update") }
                }
            }
        }
    }

    inspectDevice?.let { dev ->
        DeviceInspectDialog(
            device = dev,
            onVerify = { inspectDevice = null; verifyDevice = dev },
            onAssign = { inspectDevice = null; assignDevice = dev },
            onDismiss = { inspectDevice = null },
        )
    }
    verifyDevice?.let { dev ->
        VerifyHardwareDialog(container, dev, { verifyDevice = null }) {
            verifyDevice = null; onDone("Hardware verification saved.")
        }
    }
    assignDevice?.let { dev ->
        AssignOtaDialog(container, dev, { assignDevice = null }) {
            assignDevice = null; onDone("OTA assignment updated.")
        }
    }
}

@Composable
private fun PlatformNotificationsPanel(
    container: AppContainer,
    refresh: Int,
    onNotice: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var schools by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedSchoolId by remember { mutableStateOf("") }
    var deliveryMode by remember { mutableStateOf("now") } // now | schedule | daily
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var sendAt by remember { mutableStateOf("") }
    var timeOfDay by remember { mutableStateOf("08:00") }
    var history by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var daily by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(refresh) {
        loading = true
        runCatching {
            schools = container.repo.platformGet("/schools", mapOf("page_size" to "100")).objects("data")
                .filter { it.nonBlank("status") == "ACTIVE" }
            if (selectedSchoolId.isBlank()) selectedSchoolId = schools.firstOrNull()?.string("id").orEmpty()
            history = container.repo.platformGet("/notifications", mapOf("page" to "1")).objects("data")
            daily = container.repo.platformGet("/notifications/daily", mapOf("page" to "1")).objects("data")
        }.onFailure { error = it.friendlyMessage() }
        loading = false
    }

    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Notifications, contentDescription = null, tint = palette.accentInk)
            Spacer(Modifier.width(8.dp))
            Text("Send or schedule school push", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        SelectField(
            label = "School",
            value = selectedSchoolId,
            options = schools.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
            labels = schools.associate { (it.string("id") ?: "") to "${it.nonBlank("name") ?: ""} (${it.nonBlank("school_code") ?: ""})" },
            onChange = { selectedSchoolId = it },
        )
        Spacer(Modifier.height(6.dp))
        SelectField(
            label = "Delivery",
            value = deliveryMode,
            options = listOf("now", "schedule", "daily"),
            labels = mapOf("now" to "Send immediately", "schedule" to "Schedule one-time (ISO)", "daily" to "Daily recurring (HH:MM)"),
            onChange = { deliveryMode = it },
        )
        Spacer(Modifier.height(6.dp))
        LabeledField("Title", title, { title = it })
        Spacer(Modifier.height(6.dp))
        LabeledField("Message", body, { body = it }, singleLine = false)
        if (deliveryMode == "schedule") {
            Spacer(Modifier.height(6.dp))
            LabeledField("Scheduled ISO UTC (e.g. 2026-12-01T08:00:00Z)", sendAt, { sendAt = it })
        } else if (deliveryMode == "daily") {
            Spacer(Modifier.height(6.dp))
            LabeledField("Local time (HH:MM)", timeOfDay, { timeOfDay = it })
        }
        error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
        Spacer(Modifier.height(8.dp))
        Button(
            enabled = !busy && selectedSchoolId.isNotBlank() && title.isNotBlank() && body.isNotBlank() &&
                (deliveryMode != "schedule" || sendAt.isNotBlank()) &&
                (deliveryMode != "daily" || timeOfDay.isNotBlank()),
            onClick = {
                busy = true
                error = null
                scope.launch {
                    runCatching {
                        val endpoint = if (deliveryMode == "daily") "/notifications/daily" else "/notifications"
                        val req = buildJsonObject {
                            put("school_id", selectedSchoolId)
                            put("title", title.trim())
                            put("body", body.trim())
                            when (deliveryMode) {
                                "now" -> put("scheduled_at", JsonNull)
                                "schedule" -> put("scheduled_at", sendAt.trim())
                                "daily" -> put("local_time", timeOfDay.trim())
                            }
                        }
                        container.repo.platformPost(endpoint, req)
                    }.onSuccess {
                        title = ""; body = ""; sendAt = ""
                        onNotice(if (deliveryMode == "daily") "Daily schedule saved." else "Platform notification queued.")
                    }.onFailure { error = it.friendlyMessage() }
                    busy = false
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (busy) "Submitting…" else "Dispatch notification") }
    }

    if (loading) InlineLoading()
    if (daily.isNotEmpty()) {
        SectionTitle("Daily schedules (${daily.size})")
        daily.forEach { d ->
            val did = d.string("id").orEmpty()
            val st = d.nonBlank("status") ?: "ACTIVE"
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(d.nonBlank("title") ?: "Daily alert", style = MaterialTheme.typography.titleSmall)
                        Text("${d.nonBlank("school_name") ?: ""} · ${d.nonBlank("local_time") ?: d.nonBlank("send_time") ?: ""}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    }
                    StatusBadge(st.pretty(), positive = st == "ACTIVE")
                }
                if (st == "ACTIVE" && did.isNotBlank()) {
                    TextButton(onClick = { scope.launch { runCatching { container.repo.platformPost("/notifications/daily/$did/cancel") }; onNotice("Schedule stopped.") } }) {
                        Text("Stop schedule", color = palette.dangerInk)
                    }
                }
            }
        }
    }
    if (history.isNotEmpty()) {
        SectionTitle("Dispatch history (${history.size})")
        history.forEach { h ->
            SurfaceCard {
                Text(h.nonBlank("title") ?: "Notification", style = MaterialTheme.typography.titleSmall)
                Text("${h.nonBlank("school_name") ?: ""} · ${h.nonBlank("status")?.pretty() ?: ""}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
        }
    }
}

@Composable
private fun PlatformPagedListSection(
    container: AppContainer,
    section: String,
    nav: NavHostController,
    search: String,
    onSearchChange: (String) -> Unit,
    page: Int,
    onPageChange: (Int) -> Unit,
    refresh: Int,
    onRefresh: () -> Unit,
    onNotice: (String) -> Unit,
    onDeviceCredentials: (JsonObject) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var total by remember { mutableIntStateOf(0) }

    var subscriptionSchool by remember { mutableStateOf<JsonObject?>(null) }
    var campusSchool by remember { mutableStateOf<JsonObject?>(null) }
    var firstAdminSchool by remember { mutableStateOf<JsonObject?>(null) }
    var closureTarget by remember { mutableStateOf<Pair<JsonObject, String>?>(null) }
    var planEditor by remember { mutableStateOf<JsonObject?>(null) }
    var supportGrant by remember { mutableStateOf<JsonObject?>(null) }
    var ticketDialog by remember { mutableStateOf<JsonObject?>(null) }
    var auditInspector by remember { mutableStateOf<JsonObject?>(null) }
    var devReasonAction by remember { mutableStateOf<Pair<JsonObject, String>?>(null) }
    var inspectDevice by remember { mutableStateOf<JsonObject?>(null) }
    var verifyDevice by remember { mutableStateOf<JsonObject?>(null) }
    var assignDevice by remember { mutableStateOf<JsonObject?>(null) }

    LaunchedEffect(section, page, search, refresh) {
        if (search.isNotBlank()) delay(250)
        loading = true
        error = null
        try {
            val res = container.repo.platformGet("/$section", mapOf("page" to page.toString(), "search" to search.trim()))
            items = res.objects("data")
            total = res.int("total") ?: items.size
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    if (section in listOf("schools", "devices", "audit", "organizations", "support-requests")) {
        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            label = { Text("Search ${section.pretty()}") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    when {
        loading -> InlineLoading()
        error != null -> ErrorState(error!!, offline) { onRefresh() }
        items.isEmpty() -> EmptyState("No records in ${section.pretty()}")
        else -> {
            items.forEach { row ->
                val title = row.nonBlank("name")
                    ?: row.nonBlank("school_name")
                    ?: row.nonBlank("subject")
                    ?: row.nonBlank("action")
                    ?: row.nonBlank("device_code")
                    ?: row.nonBlank("ticket_ref")
                    ?: row.string("id") ?: "Record"
                val status = row.nonBlank("subscription_status") ?: row.nonBlank("status") ?: row.nonBlank("code")
                SurfaceCard(
                    onClick = if (section == "audit") ({ auditInspector = row }) else null,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            val subtitle = when (section) {
                                "schools" -> "${row.nonBlank("school_code") ?: ""} · ${row.nonBlank("plan") ?: ""} · ${row.nonBlank("timezone") ?: ""}"
                                "devices" -> "${row.nonBlank("device_code") ?: ""} · ${row.nonBlank("school_name") ?: "Unassigned"} · ${row.nonBlank("last_seen_at")?.let { relativeTime(it) } ?: "Never seen"}"
                                "plans" -> "Code: ${row.nonBlank("code") ?: ""} · Active: ${row.bool("is_active") ?: true}"
                                "support-grants" -> "${row.nonBlank("school_label") ?: ""} · Ticket ${row.nonBlank("ticket_ref") ?: ""} · Expires ${formatDateTime(row.nonBlank("expires_at"))}"
                                "support-requests" -> "${row.nonBlank("school_name") ?: ""} · ${row.nonBlank("category")?.pretty() ?: ""}"
                                "usage" -> "${row.nonBlank("on_date") ?: ""} · Students ${row.int("active_students") ?: 0} · Devices ${row.int("devices") ?: 0} · Push ${row.int("notifications_sent") ?: 0}"
                                "offboarding" -> "Policy ${row.nonBlank("policy_ref") ?: ""} · Legal hold: ${row.bool("legal_hold") ?: false}"
                                else -> row.nonBlank("reason") ?: row.nonBlank("description") ?: row.nonBlank("occurred_at")?.let { formatDateTime(it) }.orEmpty()
                            }
                            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                        if (status != null) {
                            StatusBadge(status.pretty(), positive = status in listOf("ACTIVE", "TRIALING", "RESOLVED", "ONLINE", "COMPLETED"))
                        }
                    }

                    // Contextual action rows per section matching Platform.tsx
                    when (section) {
                        "schools" -> {
                            val onboardState = row.obj("admin_onboarding")?.nonBlank("state")
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { nav.navigate("platform/school-profile:${row.string("id").orEmpty()}") }) { Text("Profile") }
                                OutlinedButton(onClick = { subscriptionSchool = row }) { Text("Subscription") }
                                OutlinedButton(onClick = { campusSchool = row }) { Text("Campus") }
                                if (onboardState != "assigned") {
                                    OutlinedButton(onClick = { firstAdminSchool = row }) {
                                        Text(if (onboardState == "invited") "Admin invite" else "Invite Admin")
                                    }
                                }
                                OutlinedButton(onClick = { closureTarget = row to "request" }) { Text("Closure") }
                            }
                        }
                        "devices" -> {
                            val sync = otaSyncState(row)
                            val conn = row.nonBlank("connectivity")
                            if (conn != null || row.nonBlank("assigned_ota_version") != null) {
                                Text(
                                    "Connectivity: ${conn ?: "OFFLINE"} · FW ${row.nonBlank("firmware_version") ?: "—"} · OTA ${row.nonBlank("assigned_ota_version") ?: "—"} (${sync.code})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(onClick = { inspectDevice = row }) { Text("Inspect") }
                                OutlinedButton(onClick = { verifyDevice = row }) { Text("Verify hardware") }
                                OutlinedButton(onClick = { assignDevice = row }) { Text("Assign update") }
                                if (row.nonBlank("status") != "REVOKED") {
                                    OutlinedButton(onClick = { devReasonAction = row to "rotate" }) { Text("Rotate cred") }
                                    TextButton(onClick = { devReasonAction = row to "revoke" }) { Text("Revoke", color = palette.dangerInk) }
                                }
                            }
                        }
                        "plans" -> {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(onClick = { planEditor = row }) { Text("Edit plan") }
                        }
                        "support-grants" -> {
                            val activeGrant = row.nonBlank("approved_by") != null && row.nonBlank("revoked_at") == null
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(enabled = activeGrant, onClick = { supportGrant = row }) { Text("Open scoped data") }
                        }
                        "support-requests" -> {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(onClick = { ticketDialog = row }) { Text("Respond") }
                        }
                        "offboarding" -> {
                            val st = row.nonBlank("status")
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (st == "APPROVED") {
                                    OutlinedButton(onClick = { closureTarget = row to "close" }) { Text("Close school") }
                                }
                                if (row.nonBlank("irreversible_at") == null && st !in listOf("PURGED", "CANCELLED")) {
                                    OutlinedButton(onClick = { closureTarget = row to "hold" }) { Text("Legal hold") }
                                }
                                if (st == "CLOSED" && row.bool("legal_hold") != true) {
                                    OutlinedButton(onClick = { closureTarget = row to "purge" }) { Text("Purge") }
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(enabled = page > 1, onClick = { onPageChange(page - 1) }) { Text("Previous") }
                Text("Page $page · $total", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(enabled = page * 25 < total, onClick = { onPageChange(page + 1) }) { Text("Next") }
            }
        }
    }

    subscriptionSchool?.let { s ->
        SubscriptionEditorDialog(container, s, { subscriptionSchool = null }) {
            subscriptionSchool = null; onNotice("Subscription saved.")
        }
    }
    campusSchool?.let { s ->
        AssignCampusDialog(container, s, { campusSchool = null }) {
            campusSchool = null; onNotice("Campus group updated.")
        }
    }
    firstAdminSchool?.let { s ->
        FirstAdminInviteDialog(container, s, { firstAdminSchool = null }) {
            firstAdminSchool = null; onNotice("Administrator invitation updated.")
        }
    }
    closureTarget?.let { (r, mode) ->
        OffboardingActionDialog(container, r, mode, { closureTarget = null }) {
            closureTarget = null; onNotice("Offboarding action recorded.")
        }
    }
    planEditor?.let { p ->
        PlanEditorDialog(container, p, { planEditor = null }) {
            planEditor = null; onNotice("Plan updated.")
        }
    }
    supportGrant?.let { g ->
        SupportDataDialog(container, g) { supportGrant = null }
    }
    ticketDialog?.let { t ->
        SupportTicketRespondDialog(container, t, { ticketDialog = null }) {
            ticketDialog = null; onNotice("Ticket response saved.")
        }
    }
    auditInspector?.let { a ->
        AlertDialog(
            onDismissRequest = { auditInspector = null },
            containerColor = palette.surface,
            title = { Text("Audited change") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoRow("Action", a.nonBlank("action") ?: "—")
                    InfoRow("Actor", a.nonBlank("actor_id") ?: "System")
                    Text("Before:", style = MaterialTheme.typography.labelLarge)
                    Surface(shape = RoundedCornerShape(8.dp), color = palette.surfaceMuted, modifier = Modifier.fillMaxWidth()) {
                        Text((a.obj("before") ?: JsonObject(emptyMap())).toString(), modifier = Modifier.padding(8.dp), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("After:", style = MaterialTheme.typography.labelLarge)
                    Surface(shape = RoundedCornerShape(8.dp), color = palette.surfaceMuted, modifier = Modifier.fillMaxWidth()) {
                        Text((a.obj("after") ?: JsonObject(emptyMap())).toString(), modifier = Modifier.padding(8.dp), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { auditInspector = null }) { Text("Close") } },
        )
    }
    devReasonAction?.let { (dev, act) ->
        var reason by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!busy) devReasonAction = null },
            containerColor = palette.surface,
            title = { Text(if (act == "rotate") "Rotate device credential" else "Revoke device") },
            text = { LabeledField("Reason *", reason, { reason = it }, singleLine = false) },
            confirmButton = {
                Button(
                    enabled = !busy && reason.trim().length >= 3,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                container.repo.platformPost(
                                    "/devices/${dev.string("id").orEmpty()}/$act",
                                    buildJsonObject { put("reason", reason.trim()) },
                                )
                            }.onSuccess { res ->
                                devReasonAction = null
                                if (res.nonBlank("device_secret") != null) onDeviceCredentials(res)
                                else onNotice("Device updated.")
                            }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { devReasonAction = null }) { Text("Cancel") } },
        )
    }
    inspectDevice?.let { dev ->
        DeviceInspectDialog(
            device = dev,
            onVerify = { inspectDevice = null; verifyDevice = dev },
            onAssign = { inspectDevice = null; assignDevice = dev },
            onDismiss = { inspectDevice = null },
        )
    }
    verifyDevice?.let { dev ->
        VerifyHardwareDialog(container, dev, { verifyDevice = null }) {
            verifyDevice = null; onNotice("Hardware verification saved.")
        }
    }
    assignDevice?.let { dev ->
        AssignOtaDialog(container, dev, { assignDevice = null }) {
            assignDevice = null; onNotice("OTA assignment updated.")
        }
    }
}

@Composable
private fun CreateSchoolDialog(container: AppContainer, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var timezone by remember { mutableStateOf("Asia/Kolkata") }
    var planCode by remember { mutableStateOf("BASIC") }
    var trialEnd by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Add school") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("School code *", code, { code = it })
                LabeledField("School name *", name, { name = it })
                LabeledField("Timezone *", timezone, { timezone = it })
                SelectField("Plan", planCode, listOf("BASIC", "PROFESSIONAL", "ENTERPRISE"), onChange = { planCode = it })
                LabeledField("Email (optional)", email, { email = it })
                LabeledField("Trial ends (optional ISO)", trialEnd, { trialEnd = it })
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && code.isNotBlank() && name.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.platformPost(
                                "/schools",
                                buildJsonObject {
                                    put("school_code", code.trim())
                                    put("name", name.trim())
                                    put("timezone", timezone.trim())
                                    put("plan_code", planCode)
                                    if (email.isNotBlank()) put("email", email.trim())
                                    if (trialEnd.isNotBlank()) put("trial_ends_at", trialEnd.trim())
                                },
                            )
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Create school") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun RegisterDeviceDialog(container: AppContainer, onDismiss: () -> Unit, onCreated: (JsonObject) -> Unit) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var schools by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var schoolId by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var serial by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        schools = runCatching { container.repo.platformGet("/schools", mapOf("page_size" to "100")).objects("data") }.getOrDefault(emptyList())
        if (schoolId.isBlank()) schoolId = schools.firstOrNull()?.string("id").orEmpty()
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Register hardware") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField(
                    label = "School",
                    value = schoolId,
                    options = schools.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                    labels = schools.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "School") },
                    onChange = { schoolId = it },
                )
                LabeledField("Device code *", code, { code = it })
                LabeledField("Friendly name *", name, { name = it })
                LabeledField("Hardware serial *", serial, { serial = it })
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && schoolId.isNotBlank() && code.isNotBlank() && name.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.platformPost(
                                "/devices",
                                buildJsonObject {
                                    put("school_id", schoolId)
                                    put("device_code", code.trim())
                                    put("name", name.trim())
                                    put("hardware_serial", serial.trim())
                                },
                            )
                        }.onSuccess { onCreated(it) }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Register") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ProvisioningCredentialsDialog(creds: JsonObject, onDismiss: () -> Unit) {
    val palette = MaterialTheme.brand
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Provisioning credentials") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Shown once. Copy these credentials securely.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                listOf("device_code", "device_secret", "claim_code").forEach { k ->
                    creds.nonBlank(k)?.let { v ->
                        Text(k.pretty(), style = MaterialTheme.typography.labelLarge)
                        Surface(shape = RoundedCornerShape(8.dp), color = palette.surfaceMuted, modifier = Modifier.fillMaxWidth()) {
                            Text(v, modifier = Modifier.padding(8.dp), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)) {
                Text("Stored securely")
            }
        },
    )
}

@Composable
private fun GlobalProvisioningDialog(container: AppContainer, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var origin by remember { mutableStateOf("") }
    var cert by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching { container.repo.platformGet("/device-provisioning") }.onSuccess { s ->
            origin = s.nonBlank("api_origin") ?: BuildConfig.API_BASE_URL
            cert = s.nonBlank("root_ca").orEmpty()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Global device provisioning") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("HTTPS API origin", origin, { origin = it })
                LabeledField("Root CA PEM", cert, { cert = it }, singleLine = false)
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && origin.isNotBlank() && cert.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.platformPut("/device-provisioning", buildJsonObject {
                                put("api_origin", origin.trim())
                                put("root_ca", cert.trim())
                            })
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Save provisioning") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CreateSupportGrantDialog(container: AppContainer, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var schools by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var schoolId by remember { mutableStateOf("") }
    var ticketRef by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var scopes by remember { mutableStateOf(setOf("students")) }
    var minutes by remember { mutableStateOf("60") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        schools = runCatching { container.repo.platformGet("/schools", mapOf("page_size" to "100")).objects("data") }.getOrDefault(emptyList())
        if (schoolId.isBlank()) schoolId = schools.firstOrNull()?.string("id").orEmpty()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Request support access") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField(
                    label = "School",
                    value = schoolId,
                    options = schools.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                    labels = schools.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "School") },
                    onChange = { schoolId = it },
                )
                LabeledField("Ticket reference *", ticketRef, { ticketRef = it })
                LabeledField("Reason *", reason, { reason = it }, singleLine = false)
                Text("Data scopes", style = MaterialTheme.typography.titleSmall)
                listOf("students", "attendance", "marks", "fees").forEach { sc ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = sc in scopes, onCheckedChange = { c -> scopes = if (c) scopes + sc else scopes - sc })
                        Text(sc.pretty(), style = MaterialTheme.typography.bodySmall)
                    }
                }
                LabeledField("Duration (minutes)", minutes, { minutes = it }, keyboardType = KeyboardType.Number)
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && schoolId.isNotBlank() && ticketRef.isNotBlank() && reason.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.platformPost("/support-grants", buildJsonObject {
                                put("school_id", schoolId)
                                put("ticket_ref", ticketRef.trim())
                                put("reason", reason.trim())
                                put("scope", buildJsonArray { scopes.forEach { add(JsonPrimitive(it)) } })
                                put("minutes", minutes.toIntOrNull() ?: 60)
                            })
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Submit grant") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CreateOrganizationDialog(container: AppContainer, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Add organization") },
        text = { LabeledField("Organization name *", name, { name = it }) },
        confirmButton = {
            Button(
                enabled = !busy && name.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching { container.repo.platformPost("/organizations", buildJsonObject { put("name", name.trim()) }) }
                            .onSuccess { onSaved() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SubscriptionEditorDialog(container: AppContainer, school: JsonObject, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var plans by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var planId by remember { mutableStateOf(school.string("plan_id").orEmpty()) }
    var status by remember { mutableStateOf(school.nonBlank("subscription_status") ?: "TRIALING") }
    var periodEnd by remember { mutableStateOf(school.nonBlank("current_period_end") ?: "") }
    var reason by remember { mutableStateOf("") }
    var billingRef by remember { mutableStateOf(school.nonBlank("billing_ref") ?: "") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        plans = runCatching { container.repo.platformGet("/plans").objects("data") }.getOrDefault(emptyList())
        if (planId.isBlank()) {
            planId = plans.firstOrNull { it.nonBlank("code") == (school.nonBlank("plan_code") ?: school.nonBlank("plan")) }?.string("id")
                ?: plans.firstOrNull()?.string("id").orEmpty()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Subscription · ${school.nonBlank("name") ?: ""}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField(
                    label = "Plan",
                    value = planId,
                    options = plans.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                    labels = plans.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Plan") },
                    onChange = { planId = it },
                )
                SelectField("Status", status, listOf("TRIALING", "ACTIVE", "PAST_DUE", "SUSPENDED", "CANCELLED", "EXPIRED"), onChange = { status = it })
                LabeledField("Period end ISO (optional)", periodEnd, { periodEnd = it })
                LabeledField("Billing ref (optional)", billingRef, { billingRef = it })
                LabeledField("Reason *", reason, { reason = it }, singleLine = false)
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && planId.isNotBlank() && reason.trim().length >= 5,
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.platformPatch(
                                "/schools/${school.string("id").orEmpty()}/subscription",
                                buildJsonObject {
                                    put("plan_id", planId)
                                    put("status", status)
                                    if (periodEnd.isNotBlank()) put("current_period_end", periodEnd.trim())
                                    if (billingRef.isNotBlank()) put("billing_ref", billingRef.trim()) else put("billing_ref", JsonNull)
                                    put("reason", reason.trim())
                                },
                            )
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Save subscription") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AssignCampusDialog(container: AppContainer, school: JsonObject, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var orgs by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var orgId by remember { mutableStateOf(school.string("organization_id").orEmpty()) }
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        orgs = runCatching { container.repo.platformGet("/organizations").objects("data") }.getOrDefault(emptyList())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Assign Enterprise campus group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField(
                    label = "Organization",
                    value = orgId,
                    options = listOf("") + orgs.mapNotNull { it.string("id") },
                    labels = mapOf("" to "None") + orgs.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Org") },
                    onChange = { orgId = it },
                )
                LabeledField("Reason *", reason, { reason = it }, singleLine = false)
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && reason.trim().length >= 3,
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.platformPatch(
                                "/schools/${school.string("id").orEmpty()}/organization",
                                buildJsonObject {
                                    if (orgId.isBlank()) put("organization_id", JsonNull) else put("organization_id", orgId)
                                    put("reason", reason.trim())
                                },
                            )
                        }.onSuccess { onSaved() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun FirstAdminInviteDialog(container: AppContainer, school: JsonObject, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val onboard = school.obj("admin_onboarding")
    var fullName by remember { mutableStateOf(onboard?.nonBlank("full_name").orEmpty()) }
    var email by remember { mutableStateOf(onboard?.nonBlank("email").orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("School Admin for ${school.nonBlank("name") ?: ""}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Full name *", fullName, { fullName = it })
                LabeledField("Email *", email, { email = it })
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && fullName.isNotBlank() && email.contains("@"),
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.platformPost(
                                "/schools/${school.string("id").orEmpty()}/administrator-invitation",
                                buildJsonObject {
                                    put("full_name", fullName.trim())
                                    put("email", email.trim())
                                    put("resend", onboard?.nonBlank("state") == "invited")
                                },
                            )
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Send invitation") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun PlanEditorDialog(container: AppContainer, plan: JsonObject, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(plan.nonBlank("name").orEmpty()) }
    var isActive by remember { mutableStateOf(plan.bool("is_active") ?: true) }
    val origFeatures = plan.obj("features") ?: JsonObject(emptyMap())
    var features by remember {
        mutableStateOf(origFeatures.entries.associate { (k, v) -> k to (v.toString() == "true") })
    }
    val origLimits = plan.obj("limits") ?: JsonObject(emptyMap())
    var limits by remember {
        mutableStateOf(origLimits.entries.associate { (k, v) -> k to v.toString().trim('"') })
    }
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Edit ${plan.nonBlank("name") ?: ""} plan") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Plan name", name, { name = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                    Text("Available for new subscriptions", style = MaterialTheme.typography.bodySmall)
                }
                Text("Included features", style = MaterialTheme.typography.titleSmall)
                features.entries.forEach { (k, v) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = v, onCheckedChange = { c -> features = features + (k to c) })
                        Text(k.pretty(), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Limits", style = MaterialTheme.typography.titleSmall)
                limits.entries.forEach { (k, v) ->
                    LabeledField(k.pretty(), v, { nv -> limits = limits + (k to nv) }, keyboardType = KeyboardType.Number)
                }
                LabeledField("Reason *", reason, { reason = it }, singleLine = false)
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && reason.trim().length >= 5,
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.platformPatch(
                                "/plans/${plan.string("id").orEmpty()}",
                                buildJsonObject {
                                    put("name", name.trim())
                                    put("is_active", isActive)
                                    put("features", buildJsonObject { features.forEach { (k, v) -> put(k, v) } })
                                    put("limits", buildJsonObject { limits.forEach { (k, v) -> put(k, v.toLongOrNull() ?: 0L) } })
                                    put("reason", reason.trim())
                                },
                            )
                        }.onSuccess { onSaved() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Save plan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SupportDataDialog(container: AppContainer, grant: JsonObject, onDismiss: () -> Unit) {
    val palette = MaterialTheme.brand
    val gid = grant.string("id").orEmpty()
    val rawScope = grant.array("scope").map { it.toString().trim('"') }
    val features = if ("marks" in rawScope) rawScope + "academic-intelligence" else rawScope
    var selected by remember { mutableStateOf(features.firstOrNull() ?: "students") }
    var data by remember { mutableStateOf<JsonObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(gid, selected) {
        loading = true
        err = null
        runCatching { container.repo.platformGet("/support-grants/$gid/$selected", mapOf("page" to "1")) }
            .onSuccess { data = it }
            .onFailure { err = it.friendlyMessage() }
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Support ticket ${grant.nonBlank("ticket_ref") ?: ""}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Read-only audited access. Expires ${formatDateTime(grant.nonBlank("expires_at"))}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    features.forEach { f ->
                        FilterChip(selected == f, { selected = f }, { Text(f.pretty()) })
                    }
                }
                when {
                    loading -> InlineLoading()
                    err != null -> ErrorState(err!!, false) {}
                    data != null -> {
                        val rows = data!!.objects("data")
                        if (selected == "academic-intelligence") {
                            InfoRow("Average %", data!!.double("average")?.toString() ?: "—")
                            InfoRow("Appeared", (data!!.int("appeared") ?: 0).toString())
                        } else if (rows.isEmpty()) {
                            Text("No records.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            rows.take(20).forEach { r ->
                                SurfaceCard {
                                    r.entries.filter { (k, _) -> k != "id" && !k.endsWith("_id") }.take(5).forEach { (k, v) ->
                                        InfoRow(k.pretty(), v.toString().trim('"'))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun SupportTicketRespondDialog(container: AppContainer, ticket: JsonObject, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf(ticket.nonBlank("status") ?: "IN_PROGRESS") }
    var response by remember { mutableStateOf(ticket.nonBlank("response").orEmpty()) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Respond: ${ticket.nonBlank("subject") ?: ""}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(ticket.nonBlank("description").orEmpty(), style = MaterialTheme.typography.bodySmall, color = palette.muted)
                SelectField("Status", status, listOf("OPEN", "IN_PROGRESS", "RESOLVED"), onChange = { status = it })
                LabeledField("Response (min 5 chars) *", response, { response = it }, singleLine = false)
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && response.trim().length >= 5,
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.platformPatch(
                                "/support-requests/${ticket.string("id").orEmpty()}",
                                buildJsonObject {
                                    put("status", status)
                                    put("response", response.trim())
                                },
                            )
                        }.onSuccess { onSaved() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Save response") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun OffboardingActionDialog(container: AppContainer, row: JsonObject, mode: String, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var policyRef by remember { mutableStateOf(row.nonBlank("policy_ref").orEmpty()) }
    var reason by remember { mutableStateOf("") }
    var holdEnabled by remember { mutableStateOf(!(row.bool("legal_hold") ?: false)) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                when (mode) {
                    "close" -> "Close school"
                    "hold" -> "Legal hold"
                    "purge" -> "Request data deletion"
                    else -> "Request school closure"
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (mode == "hold") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = holdEnabled, onCheckedChange = { holdEnabled = it })
                        Text("Block permanent deletion (Legal hold)", style = MaterialTheme.typography.bodySmall)
                    }
                }
                LabeledField("Policy reference *", policyRef, { policyRef = it })
                LabeledField("Reason *", reason, { reason = it }, singleLine = false)
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && policyRef.isNotBlank() && reason.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            val id = row.string("id").orEmpty()
                            val path = when (mode) {
                                "close" -> "/offboarding/$id/close"
                                "hold" -> "/offboarding/$id/hold"
                                "purge" -> "/offboarding/$id/purge"
                                else -> "/schools/$id/offboarding"
                            }
                            val body = buildJsonObject {
                                if (mode == "close") put("confirm", "CLOSE_SCHOOL")
                                if (mode == "hold") put("enabled", holdEnabled)
                                if (mode == "purge") put("confirm", "DELETE_SCHOOL_DATA")
                                put("policy_ref", policyRef.trim())
                                put("reason", reason.trim())
                            }
                            container.repo.platformPost(path, body)
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Confirm") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

internal data class OtaSyncState(val code: String, val note: String)

internal fun otaSyncState(row: JsonObject): OtaSyncState {
    val assignedVer = row.nonBlank("assigned_ota_version")
    val assignedEnabled = row.bool("assigned_ota_enabled") == true
    if (assignedVer == null || !assignedEnabled) {
        return OtaSyncState("NONE", "No active OTA assignment.")
    }
    if (row.nonBlank("firmware_version") == assignedVer) {
        return OtaSyncState("UP_TO_DATE", "Device is running the assigned release.")
    }
    val status = row.nonBlank("status") ?: "UNKNOWN"
    if (status != "ACTIVE") {
        return OtaSyncState("BLOCKED", "Device status is $status.")
    }
    if (row.nonBlank("hardware_verified_at") == null) {
        return OtaSyncState("BLOCKED", "Verify physical hardware before OTA can be offered.")
    }
    if (row.bool("assigned_release_enabled") != true) {
        return OtaSyncState("BLOCKED", "Assigned firmware release is currently disabled.")
    }
    if (row.nonBlank("hardware_model") != row.nonBlank("assigned_release_hardware_model")) {
        return OtaSyncState("BLOCKED", "Device hardware model does not match release.")
    }
    return OtaSyncState("PENDING_OTA", "Ready for download on the device's next online heartbeat.")
}

internal fun formatWifiSignal(rssi: Int?): String {
    if (rssi == null) return "—"
    val quality = when {
        rssi >= -55 -> "Strong"
        rssi >= -70 -> "Good"
        rssi >= -82 -> "Fair"
        else -> "Weak"
    }
    return "$rssi dBm ($quality)"
}

@Composable
private fun DeviceInspectDialog(
    device: JsonObject,
    onVerify: () -> Unit,
    onAssign: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val ota = remember(device) { otaSyncState(device) }
    val connectivity = device.nonBlank("connectivity") ?: "OFFLINE"
    val verified = device.nonBlank("hardware_verified_at") != null
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("${device.nonBlank("device_code") ?: "Device"} — ${device.nonBlank("name") ?: "Reader"}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${device.nonBlank("school_name") ?: "Unassigned"} · Health, hardware & OTA",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(connectivity, positive = connectivity == "ONLINE")
                    StatusBadge(if (verified) "Verified" else "Unverified", positive = verified)
                    StatusBadge(ota.code, positive = ota.code == "UP_TO_DATE")
                }
                SectionTitle("Health & telemetry")
                InfoRow("Device status", device.nonBlank("status") ?: "—")
                InfoRow("Last seen", formatDateTime(device.nonBlank("last_seen_at")))
                InfoRow("Last sync", formatDateTime(device.nonBlank("last_sync_at")))
                InfoRow("NFC reader", device.nonBlank("reader_status") ?: "UNKNOWN")
                InfoRow("DS3231 RTC", device.nonBlank("rtc_status") ?: "UNKNOWN")
                InfoRow("Wi-Fi signal", formatWifiSignal(device.int("wifi_rssi_dbm")))
                InfoRow("Storage used", device.int("storage_used_pct")?.let { "$it%" } ?: "—")
                InfoRow("Pending queue", (device.int("pending_event_count") ?: 0).toString())
                InfoRow("Purged seq", (device.int("last_purged_sequence") ?: 0).toString())
                InfoRow("Config version", device.int("config_version")?.toString() ?: "—")

                SectionTitle("Hardware verification")
                InfoRow("Serial", device.nonBlank("hardware_serial") ?: "—")
                InfoRow("Hardware model", device.nonBlank("hardware_model") ?: "—")
                InfoRow("Chip revision", device.int("verified_chip_revision")?.toString() ?: "—")
                InfoRow("Flash size", device.int("verified_flash_bytes")?.let { "$it B" } ?: "—")
                InfoRow("Verified at", formatDateTime(device.nonBlank("hardware_verified_at")))
                InfoRow("Verification ref", device.nonBlank("hardware_verification_ref") ?: "—")
                device.nonBlank("revoked_at")?.let {
                    InfoRow("Revoked at", formatDateTime(it))
                    InfoRow("Revoke reason", device.nonBlank("revoked_reason") ?: "—")
                }

                SectionTitle("OTA status")
                Text(ota.note, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                InfoRow("Running firmware", device.nonBlank("firmware_version") ?: "—")
                InfoRow("Assigned version", device.nonBlank("assigned_ota_version") ?: "—")
                InfoRow("Assignment active", device.bool("assigned_ota_enabled")?.toString() ?: "—")
                InfoRow("Channel", device.nonBlank("assigned_ota_channel") ?: "—")
                InfoRow("Release enabled", device.bool("assigned_release_enabled")?.toString() ?: "—")
                InfoRow("Security version", device.int("assigned_release_security_version")?.toString() ?: "—")
                InfoRow("Image size", device.int("assigned_release_size")?.let { "$it B" } ?: "—")
                InfoRow("Assigned at", formatDateTime(device.nonBlank("assigned_ota_at")))
                InfoRow("Acceptance ref", device.nonBlank("assigned_ota_ref") ?: "—")
                InfoRow("Reason", device.nonBlank("assigned_ota_reason") ?: "—")

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onVerify, modifier = Modifier.weight(1f)) { Text("Verify hardware") }
                    OutlinedButton(onClick = onAssign, modifier = Modifier.weight(1f)) { Text("Assign update") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun VerifyHardwareDialog(
    container: AppContainer,
    device: JsonObject,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var chipRev by remember { mutableStateOf(device.int("verified_chip_revision")?.toString() ?: "300") }
    var flashBytes by remember { mutableStateOf(device.int("verified_flash_bytes")?.toString() ?: "4194304") }
    var verificationRef by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Record physical hardware verification") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Profile: ESP32_ECO3_4MB", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                LabeledField("Chip revision *", chipRev, { chipRev = it }, keyboardType = KeyboardType.Number)
                LabeledField("Flash bytes *", flashBytes, { flashBytes = it }, keyboardType = KeyboardType.Number)
                LabeledField("Verification ref *", verificationRef, { verificationRef = it })
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && chipRev.toIntOrNull() != null && flashBytes.toIntOrNull() != null && verificationRef.trim().length >= 3,
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            container.repo.platformPatch(
                                "/devices/${device.string("id").orEmpty()}/hardware",
                                buildJsonObject {
                                    put("hardware_model", "ESP32_ECO3_4MB")
                                    put("chip_revision", chipRev.toInt())
                                    put("flash_bytes", flashBytes.toInt())
                                    put("verification_ref", verificationRef.trim())
                                },
                            )
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AssignOtaDialog(
    container: AppContainer,
    device: JsonObject,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var version by remember { mutableStateOf(device.nonBlank("assigned_ota_version").orEmpty()) }
    var enabled by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }
    var acceptanceRef by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Assign or withdraw reader update") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Firmware version *", version, { version = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = enabled, onCheckedChange = { enabled = it })
                    Text("Enabled for download", style = MaterialTheme.typography.bodySmall)
                }
                LabeledField("Reason (min 10 chars) *", reason, { reason = it }, singleLine = false)
                LabeledField("Acceptance ref (min 10 chars) *", acceptanceRef, { acceptanceRef = it })
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && version.isNotBlank() && reason.trim().length >= 10 && acceptanceRef.trim().length >= 10,
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            container.repo.platformPost(
                                "/devices/${device.string("id").orEmpty()}/ota",
                                buildJsonObject {
                                    put("version", version.trim())
                                    put("enabled", enabled)
                                    put("reason", reason.trim())
                                    put("acceptance_ref", acceptanceRef.trim())
                                },
                            )
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Confirm") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}
