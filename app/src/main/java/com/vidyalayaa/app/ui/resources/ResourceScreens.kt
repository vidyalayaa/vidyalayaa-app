package com.vidyalayaa.app.ui.resources

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.BuildConfig
import com.vidyalayaa.app.data.model.ApiException
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.Paged
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.double
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.data.repo.FieldSpec
import com.vidyalayaa.app.data.repo.FieldType
import com.vidyalayaa.app.data.repo.RESOURCE_SPECS
import com.vidyalayaa.app.data.repo.ResourceSpec
import com.vidyalayaa.app.nfc.NfcBus
import com.vidyalayaa.app.ui.attendance.AttendanceRuleBuilderEditor
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.LoadState
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.ShowDatePickerDialog
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatDateTime
import com.vidyalayaa.app.util.formatNumber
import com.vidyalayaa.app.util.formatTime
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.weekdayName
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.Locale

private fun Me.allows(permission: String): Boolean =
    school?.permissions?.contains(permission) == true

internal fun recordTitle(row: JsonObject, spec: ResourceSpec): String {
    for (key in listOf("full_name", "title", "name", "label")) {
        row.nonBlank(key)?.let { return it }
    }
    if (spec.key == "students") {
        val name = listOf("first_name", "last_name").mapNotNull { row.nonBlank(it) }.joinToString(" ")
        if (name.isNotBlank()) return name
    }
    if (spec.key == "classes") {
        val name = listOf("grade", "section").mapNotNull { row.nonBlank(it) }.joinToString(" ")
        if (name.isNotBlank()) return name
    }
    val first = spec.columns.firstOrNull()?.key
    return first?.let { row.nonBlank(it) } ?: "Record"
}

internal fun columnValue(row: JsonObject, key: String): String {
    if (key.endsWith("_id")) {
        row.nonBlank(key.removeSuffix("_id") + "_label")?.let { return it }
    }
    val value = row[key] ?: return "—"
    if (value is JsonNull) return "—"
    val primitive = runCatching { value.jsonPrimitive }.getOrNull() ?: return value.toString()
    return when (key) {
        "site" -> primitive.content
        "weekday" -> weekdayName((primitive.content.toIntOrNull() ?: 1) - 1)
        "starts_on", "ends_on", "due_on", "on_date", "issued_at", "starts_at", "ends_at" -> {
            val text = primitive.content
            if (key.endsWith("_at") && text.length <= 8) formatTime(text) else formatDate(text)
        }
        "published_at", "due_at", "created_at" -> formatDateTime(primitive.content)
        "amount_due", "amount_paid" -> primitive.content
        else -> {
            val content = primitive.content
            if (content == "true" || content == "false") content.pretty() else content
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResourceListScreen(
    container: AppContainer,
    me: Me,
    resource: String,
    nav: NavHostController,
) {
    val palette = MaterialTheme.brand
    val spec = RESOURCE_SPECS[resource]
    if (spec == null) {
        Box(Modifier.fillMaxSize()) { EmptyState("Unknown section", "This resource is not part of Vidyalayaa.") }
        return
    }
    if (!me.allows(spec.permission)) {
        Box(Modifier.fillMaxSize()) {
            ErrorState("Your role can't open ${spec.title.lowercase()}.")
        }
        return
    }
    var search by remember { mutableStateOf("") }
    var filterValues by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var filterLookups by remember { mutableStateOf<Map<String, List<JsonObject>>>(emptyMap()) }
    var state by remember { mutableStateOf<LoadState<Paged>>(LoadState.Loading) }
    var loadingMore by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(1) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    var showCardIssue by remember { mutableStateOf(false) }
    var blockingCard by remember { mutableStateOf<JsonObject?>(null) }

    LaunchedEffect(resource) {
        if (spec.filters.isNotEmpty()) {
            val map = mutableMapOf<String, List<JsonObject>>()
            spec.filters.forEach { key ->
                val ref = spec.fields.find { it.key == key }?.ref ?: return@forEach
                map[key] = runCatching { container.repo.lookup(ref) }.getOrDefault(emptyList())
            }
            filterLookups = map
        }
    }

    suspend fun load(nextPage: Int, append: Boolean) {
        if (!append) state = LoadState.Loading
        try {
            val filters = filterValues.filterValues { it.isNotBlank() }
            val result = container.repo.resourceList(resource, nextPage, 30, search, filters)
            val current = (state as? LoadState.Ready)?.value
            state = LoadState.Ready(
                if (append && current != null) Paged(
                    current.data + result.data,
                    result.total,
                    result.page,
                    result.pageSize,
                ) else result,
            )
            page = nextPage
        } catch (error: Throwable) {
            if (!append) state = LoadState.Failed(error.friendlyMessage(), error.isOffline())
        }
    }

    LaunchedEffect(resource, refreshKey, filterValues) { load(1, false) }
    LaunchedEffect(search, resource) {
        if (search.isEmpty()) return@LaunchedEffect
        delay(400)
        refreshKey++
    }

    val canWrite = spec.writePermission?.let { me.allows(it) } == true
    val featureOn = spec.feature?.let { me.features[it] != false } ?: true

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canWrite && featureOn && !spec.immutable) {
                ExtendedFloatingActionButton(
                    onClick = {
                        if (resource == "nfc_cards") showCardIssue = true
                        else nav.navigate("resource/$resource/new")
                    },
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    icon = { Icon(if (resource == "nfc_cards") Icons.Filled.Radio else Icons.Filled.Add, contentDescription = null) },
                    text = { Text(if (resource == "nfc_cards") "Issue card" else "Add") },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PageHeading(spec.title, spec.description)
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(spec.searchHint) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
            if (spec.filters.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    spec.filters.forEach { key ->
                        val f = spec.fields.find { it.key == key } ?: return@forEach
                        if (f.options.isNotEmpty()) {
                            (listOf("") + f.options).forEach { opt ->
                                val selected = (filterValues[f.key] ?: "") == opt
                                FilterChip(
                                    selected = selected,
                                    onClick = { filterValues = filterValues + (f.key to opt) },
                                    label = { Text(if (opt.isBlank()) "All ${f.label}" else opt.pretty()) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                                )
                            }
                        } else if (f.ref != null) {
                            val opts = filterLookups[f.key].orEmpty()
                            if (opts.isNotEmpty()) {
                                FilterChip(
                                    selected = (filterValues[f.key] ?: "").isBlank(),
                                    onClick = { filterValues = filterValues + (f.key to "") },
                                    label = { Text("All ${f.label}") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                                )
                                opts.take(10).forEach { item ->
                                    val id = item.string("id").orEmpty()
                                    val lbl = item.nonBlank("name") ?: item.nonBlank("title")
                                        ?: listOfNotNull(item.nonBlank("grade"), item.nonBlank("section")).joinToString(" ")
                                            .ifBlank { item.nonBlank("full_name") ?: id.take(6) }
                                    FilterChip(
                                        selected = filterValues[f.key] == id,
                                        onClick = { filterValues = filterValues + (f.key to id) },
                                        label = { Text(lbl) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            if (!featureOn) {
                EmptyState("Not included in your plan", "Ask your school administrator about this feature.")
                return@Column
            }
            when (val current = state) {
                LoadState.Loading -> InlineLoading()
                is LoadState.Failed -> ErrorState(current.message, current.offline) { refreshKey++ }
                is LoadState.Ready -> {
                    if (current.value.data.isEmpty()) {
                        EmptyState(
                            if (search.isBlank()) "No ${spec.title.lowercase()} yet" else "No matches",
                            if (search.isBlank() && canWrite) "Use Add to create the first record." else null,
                        )
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(current.value.data) { row ->
                                val id = row.string("id").orEmpty()
                                val status = row.nonBlank("status")
                                SurfaceCard(onClick = {
                                    if (id.isNotBlank()) nav.navigate("resource/$resource/$id")
                                }) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                recordTitle(row, spec),
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val detail = spec.columns
                                                .filter { it.key != spec.columns.firstOrNull()?.key }
                                                .map { columnValue(row, it.key) }
                                                .filter { it != "—" }
                                                .take(3)
                                                .joinToString(" · ")
                                            if (detail.isNotBlank()) {
                                                Text(detail, style = MaterialTheme.typography.bodyMedium, color = palette.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        if (status != null) {
                                            StatusBadge(status, positive = status in setOf("ACTIVE", "PUBLISHED", "PAID", "OPEN"))
                                        }
                                        if (resource == "nfc_cards" && canWrite && status == "ACTIVE") {
                                            IconButton(onClick = { blockingCard = row }) {
                                                Icon(Icons.Filled.Block, contentDescription = "Block card", tint = palette.dangerInk)
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                if (current.value.hasNext) {
                                    TextButton(
                                        onClick = {
                                            if (loadingMore) return@TextButton
                                            loadingMore = true
                                            scope.launch { load(page + 1, true); loadingMore = false }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(if (loadingMore) "Loading…" else "Load more (${current.value.total - current.value.data.size} remaining)")
                                    }
                                } else {
                                    Text(
                                        "${current.value.total} record${if (current.value.total == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted,
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCardIssue) {
        IssueCardResourceDialog(container, { showCardIssue = false }) { showCardIssue = false; refreshKey++ }
    }

    blockingCard?.let { card ->
        BlockCardResourceDialog(container, card, { blockingCard = null }) { blockingCard = null; refreshKey++ }
    }
}

@Composable
private fun IssueCardResourceDialog(
    container: AppContainer,
    onDismiss: () -> Unit,
    onIssued: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var students by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var studentId by remember { mutableStateOf("") }
    var cardUid by remember { mutableStateOf("") }
    var cardSerial by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        students = runCatching { container.repo.lookup("students") }.getOrDefault(emptyList())
        if (studentId.isBlank()) studentId = students.firstOrNull()?.string("id").orEmpty()
        NfcBus.lastTap.collect { tap ->
            val scanned = tap?.cardUid
            if (!scanned.isNullOrBlank()) {
                cardUid = scanned.uppercase(Locale.US)
                NfcBus.consume()
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Issue NFC Student Card") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tap a physical NFC card to the phone or enter the hex card UID.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                SelectField(
                    label = "Student",
                    value = studentId,
                    options = students.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                    labels = students.associate {
                        val full = listOfNotNull(it.nonBlank("first_name"), it.nonBlank("last_name")).joinToString(" ")
                            .ifBlank { it.nonBlank("student_code") ?: "Student" }
                        (it.string("id") ?: "") to "$full (${it.nonBlank("student_code") ?: ""})"
                    },
                    onChange = { studentId = it },
                )
                LabeledField("NFC Card UID (Hex)", cardUid, { cardUid = it.uppercase(Locale.US) })
                LabeledField("Printed Card Serial (optional)", cardSerial, { cardSerial = it })
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && studentId.isNotBlank() && cardUid.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.issueCard(
                                buildJsonObject {
                                    put("student_id", studentId)
                                    put("card_uid", cardUid.trim().uppercase(Locale.US))
                                    if (cardSerial.isNotBlank()) put("card_serial", cardSerial.trim())
                                },
                            )
                        }.onSuccess { onIssued() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Issuing…" else "Issue card") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun BlockCardResourceDialog(
    container: AppContainer,
    card: JsonObject,
    onDismiss: () -> Unit,
    onBlocked: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Block NFC card") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Block card ${card.nonBlank("card_serial") ?: card.nonBlank("card_uid") ?: ""}?", style = MaterialTheme.typography.bodySmall)
                LabeledField("Reason *", reason, { reason = it }, singleLine = false)
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && reason.trim().length >= 3,
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.blockCard(
                                card.string("id").orEmpty(),
                                buildJsonObject { put("reason", reason.trim()) },
                            )
                        }.onSuccess { onBlocked() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.dangerInk, contentColor = palette.onAction),
            ) { Text(if (busy) "Blocking…" else "Block card") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResourceDetailScreen(
    container: AppContainer,
    me: Me,
    resource: String,
    id: String,
    nav: NavHostController,
) {
    val palette = MaterialTheme.brand
    val spec = RESOURCE_SPECS[resource] ?: return
    val creating = id == "new"
    val canWrite = spec.writePermission?.let { me.allows(it) } == true && !spec.immutable
    var state by remember { mutableStateOf<LoadState<Unit>>(LoadState.Loading) }
    var values by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var booleans by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var lookups by remember { mutableStateOf<Map<String, List<JsonObject>>>(emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var retireReason by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var pickDateField by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val readOnly = !creating && !canWrite

    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                saving = true
                error = null
                runCatching {
                    val (bytes, rawName, _) = container.files.readUri(uri, 10L * 1024L * 1024L)
                    val clean = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_").takeLast(100)
                    val ticket = container.repo.requestMaterialUpload(
                        buildJsonObject {
                            put("class_id", values["class_id"]?.trim().orEmpty())
                            values["subject_id"]?.trim()?.takeIf { it.isNotBlank() }?.let { put("subject_id", it) }
                            put("filename", clean)
                        },
                    )
                    val path = ticket.nonBlank("path") ?: error("Upload ticket missing path.")
                    val uploadUrl = ticket.nonBlank("signedUrl") ?: ticket.nonBlank("url")
                    val mime = if (clean.endsWith(".pdf", true)) "application/pdf" else if (clean.endsWith(".png", true)) "image/png" else "image/jpeg"
                    if (!uploadUrl.isNullOrBlank()) {
                        container.api.uploadRawAbsoluteUrl(uploadUrl, mime, bytes)
                    } else {
                        val token = ticket.nonBlank("token") ?: error("Upload token unavailable.")
                        val signedEndpoint = "${BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/upload/sign/school-documents/$path?token=$token"
                        container.api.uploadRawAbsoluteUrl(signedEndpoint, mime, bytes)
                    }
                    values = values + ("storage_path" to path)
                }.onFailure { error = it.friendlyMessage() }
                saving = false
            }
        }
    }

    LaunchedEffect(resource, id, refresh) {
        state = LoadState.Loading
        try {
            val record = if (creating) JsonObject(emptyMap()) else container.repo.resourceForEdit(resource, id)
            val textValues = mutableMapOf<String, String>()
            val boolValues = mutableMapOf<String, Boolean>()
            spec.fields.forEach { field ->
                if (field.type == FieldType.CHECKBOX) {
                    boolValues[field.key] = record.bool(field.key) ?: false
                } else {
                    textValues[field.key] = when (field.type) {
                        FieldType.NUMBER -> record.double(field.key)?.let { formatNumber(it) }.orEmpty()
                        FieldType.DATETIME -> record.nonBlank(field.key)?.replace("T", " ")?.take(16).orEmpty()
                        else -> record.nonBlank(field.key) ?: record[field.key]?.toString()?.takeIf { it != "null" }.orEmpty()
                    }
                }
            }
            values = textValues
            booleans = boolValues
            val loaded = mutableMapOf<String, List<JsonObject>>()
            spec.fields.mapNotNull { it.ref }.distinct().forEach { ref ->
                runCatching { container.repo.lookup(ref) }.getOrDefault(emptyList()).let { loaded[ref] = it }
            }
            lookups = loaded
            state = LoadState.Ready(Unit)
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    fun lookupLabel(ref: String, value: String): String {
        val found = lookups[ref].orEmpty().firstOrNull { it.string("id") == value } ?: return value
        return found.nonBlank("full_name") ?: found.nonBlank("name") ?: found.nonBlank("title")
            ?: listOfNotNull(found.nonBlank("first_name"), found.nonBlank("last_name")).joinToString(" ")
                .ifBlank {
                    listOfNotNull(found.nonBlank("grade"), found.nonBlank("section")).joinToString(" ")
                        .ifBlank { found.nonBlank("student_code") ?: value }
                }
    }

    fun buildBody(): JsonObject = buildResourceBody(spec, values, booleans, creating)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PageHeading(
                if (creating) "New ${spec.title.lowercase().removeSuffix("s")}" else "Edit record",
                spec.title,
                onBack = { nav.popBackStack() },
                action = {
                    if (!creating && (canWrite || spec.isRetirable)) {
                        IconButton(onClick = { confirmDelete = true; retireReason = "" }) {
                            Icon(Icons.Filled.Delete, contentDescription = if (spec.isRetirable) "Retire" else "Delete")
                        }
                    }
                },
            )
            when (val current = state) {
                LoadState.Loading -> InlineLoading()
                is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
                is LoadState.Ready -> {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 40.dp),
                    ) {
                        SurfaceCard {
                            Text(if (readOnly) "Read-only view" else "Required details", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            spec.fields.forEach { field ->
                                when {
                                    resource == "attendance_rule_versions" && field.key == "rules" -> {
                                        AttendanceRuleBuilderEditor(
                                            rulesJsonText = values["rules"].orEmpty(),
                                            onRulesJsonChange = { values = values + ("rules" to it) },
                                        )
                                    }
                                    resource == "assignments" && field.key == "storage_path" -> {
                                        OutlinedButton(
                                            enabled = !readOnly && !saving,
                                            onClick = { attachmentPicker.launch(arrayOf("application/pdf", "image/*")) },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(values["storage_path"]?.takeIf { it.isNotBlank() }?.substringAfterLast('/') ?: "Attach file (PDF/Image)")
                                        }
                                    }
                                    field.type == FieldType.DATE -> {
                                        val cur = values[field.key].orEmpty()
                                        OutlinedButton(
                                            enabled = !readOnly && !saving,
                                            onClick = { pickDateField = field.key },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("${field.label}: ${if (cur.isBlank()) "Select date" else formatDate(cur)}")
                                        }
                                    }
                                    else -> FieldInput(
                                        field = field,
                                        value = values[field.key].orEmpty(),
                                        checked = booleans[field.key] == true,
                                        enabled = !readOnly && !saving,
                                        lookups = lookups[field.ref],
                                        lookupLabel = { value -> field.ref?.let { lookupLabel(it, value) } ?: value },
                                        onChange = { values = values + (field.key to it) },
                                        onChecked = { booleans = booleans + (field.key to it) },
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                        if (error != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(error!!, color = palette.dangerInk, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (!readOnly) {
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    // Client-side validation for required fields
                                    val missing = validateRequiredFields(spec, values, booleans)
                                    if (missing.isNotEmpty()) {
                                        error = "Please fill in all required fields: ${missing.joinToString(", ")}"
                                        return@Button
                                    }
                                    saving = true
                                    error = null
                                    scope.launch {
                                        try {
                                            if (creating) container.repo.create(resource, buildBody())
                                            else container.repo.update(resource, id, buildBody())
                                            nav.popBackStack()
                                        } catch (e: Throwable) {
                                            error = (e as? ApiException)?.let { apiErrorText(it) } ?: e.friendlyMessage()
                                        } finally {
                                            saving = false
                                        }
                                    }
                                },
                                enabled = !saving,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                            ) {
                                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.onAccent)
                                else Text(if (creating) "Create record" else "Save changes")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }

    pickDateField?.let { fKey ->
        ShowDatePickerDialog(values[fKey], { pickDateField = null }) { chosen ->
            values = values + (fKey to chosen)
            pickDateField = null
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = palette.surface,
            title = { Text(if (spec.isRetirable) "Retire this record?" else "Delete this record?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (spec.isRetirable) "Retiring archives this record while preserving historical audit integrity."
                        else "This is permanently removed for your school and cannot be undone.",
                    )
                    if (spec.isRetirable) {
                        LabeledField("Reason (min 3 chars)", retireReason, { retireReason = it })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !spec.isRetirable || retireReason.trim().length >= 3,
                    onClick = {
                        confirmDelete = false
                        scope.launch {
                            try {
                                if (spec.isRetirable) container.repo.retireResource(resource, id, retireReason.trim())
                                else container.repo.delete(resource, id)
                                nav.popBackStack()
                            } catch (e: Throwable) {
                                error = e.friendlyMessage()
                            }
                        }
                    },
                ) { Text(if (spec.isRetirable) "Retire" else "Delete", color = palette.dangerInk) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

internal fun apiErrorText(error: ApiException): String {
    val details = error.details?.toString()
    return if (details.isNullOrBlank() || details == "null") error.message else "${error.message}\n$details"
}

@Composable
private fun FieldInput(
    field: FieldSpec,
    value: String,
    checked: Boolean,
    enabled: Boolean,
    lookups: List<JsonObject>?,
    lookupLabel: (String) -> String,
    onChange: (String) -> Unit,
    onChecked: (Boolean) -> Unit,
) {
    when (field.type) {
        FieldType.CHECKBOX -> {
            Row(
                Modifier.fillMaxWidth().clickable(enabled = enabled) { onChecked(!checked) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = checked, onCheckedChange = onChecked, enabled = enabled)
                Text(field.label, style = MaterialTheme.typography.bodyLarge)
            }
        }
        FieldType.SELECT -> SelectField(
            label = field.label,
            value = value,
            options = field.options,
            enabled = enabled,
            onChange = onChange,
        )
        else -> {
            if (field.ref != null && lookups != null) {
                SelectField(
                    label = field.label,
                    value = value,
                    options = lookups.mapNotNull { it.string("id") },
                    labelFor = { id -> lookupLabel(id) },
                    enabled = enabled,
                    onChange = onChange,
                )
            } else {
                LabeledField(
                    label = field.label + if (field.optional) " (optional)" else "",
                    value = value,
                    onValueChange = onChange,
                    enabled = enabled,
                    keyboardType = if (field.type == FieldType.NUMBER) KeyboardType.Decimal else KeyboardType.Text,
                    singleLine = field.type != FieldType.TEXTAREA,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectField(
    label: String,
    value: String,
    options: List<String>,
    labels: Map<String, String> = emptyMap(),
    enabled: Boolean = true,
    labelFor: (String) -> String = { labels[it] ?: it.pretty() },
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedTextField(
            value = if (value.isBlank()) labels[""] ?: "" else labelFor(value),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            placeholder = { Text("Select") },
            trailingIcon = {
                TextButton(onClick = { expanded = true }, enabled = enabled) { Text("Choose") }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(labelFor(option)) },
                    onClick = {
                        expanded = false
                        onChange(option)
                    },
                )
            }
        }
    }
}

/**
 * Validates required fields before saving. Returns a list of missing required field labels,
 * or empty list if all required fields are filled.
 */
internal fun validateRequiredFields(
    spec: ResourceSpec,
    values: Map<String, String>,
    booleans: Map<String, Boolean>,
): List<String> {
    val missing = mutableListOf<String>()
    spec.fields.forEach { field ->
        if (!field.optional) {
            val hasValue = when (field.type) {
                FieldType.CHECKBOX -> booleans[field.key] == true
                else -> values[field.key]?.trim()?.isNotBlank() == true
            }
            if (!hasValue) {
                missing.add(field.label)
            }
        }
    }
    return missing
}

internal fun buildResourceBody(
    spec: ResourceSpec,
    values: Map<String, String>,
    booleans: Map<String, Boolean>,
    creating: Boolean,
): JsonObject = buildJsonObject {
    spec.fields.forEach { field ->
        if (field.type == FieldType.CHECKBOX) {
            put(field.key, booleans[field.key] == true)
        } else {
            val raw = values[field.key]?.trim().orEmpty()
            if (raw.isBlank()) {
                if (!field.optional) {
                    put(field.key, "")
                } else if (!creating && field.key != "assigned_on") {
                    put(field.key, JsonNull)
                }
            } else if (spec.key == "attendance_rule_versions" && field.key == "rules") {
                val parsed = runCatching { Json.parseToJsonElement(raw) }.getOrNull()
                if (parsed is JsonObject) put(field.key, parsed) else put(field.key, raw)
            } else when (field.type) {
                FieldType.NUMBER -> {
                    val asInt = raw.toIntOrNull()
                    if (asInt != null) put(field.key, asInt) else put(field.key, raw.toDoubleOrNull() ?: 0.0)
                }
                FieldType.DATETIME -> {
                    val iso = raw.replace(" ", "T")
                    val withTime = when {
                        iso.matches(Regex("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}$")) -> "${iso}:00Z"
                        iso.matches(Regex("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}$")) -> "${iso}Z"
                        else -> iso
                    }
                    put(field.key, withTime)
                }
                else -> put(field.key, raw)
            }
        }
    }
}
