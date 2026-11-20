package com.vidyalayaa.app.ui.resources

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.ApiException
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.Paged
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.double
import com.vidyalayaa.app.data.model.hasValue
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.data.repo.FieldSpec
import com.vidyalayaa.app.data.repo.FieldType
import com.vidyalayaa.app.data.repo.RESOURCE_SPECS
import com.vidyalayaa.app.data.repo.ResourceSpec
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.LoadState
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.pretty
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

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
        "weekday" -> com.vidyalayaa.app.util.weekdayName((primitive.content.toIntOrNull() ?: 1) - 1)
        "starts_on", "ends_on", "due_on", "on_date", "issued_at", "starts_at", "ends_at" -> {
            val text = primitive.content
            if (key.endsWith("_at") && text.length <= 8) com.vidyalayaa.app.util.formatTime(text) else formatDate(text)
        }
        "published_at", "due_at", "created_at" -> com.vidyalayaa.app.util.formatDateTime(primitive.content)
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
    var state by remember { mutableStateOf<LoadState<Paged>>(LoadState.Loading) }
    var loadingMore by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(1) }
    var refreshKey by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    suspend fun load(nextPage: Int, append: Boolean) {
        if (!append) state = LoadState.Loading
        try {
            val result = container.repo.resourceList(resource, nextPage, 30, search)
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

    LaunchedEffect(resource, refreshKey) { load(1, false) }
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
            if (canWrite && featureOn) {
                ExtendedFloatingActionButton(
                    onClick = { nav.navigate("resource-detail/$resource/new") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add") },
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
            Spacer(Modifier.height(10.dp))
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
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(current.value.data) { row ->
                                val id = row.string("id").orEmpty()
                                SurfaceCard(onClick = {
                                    if (id.isNotBlank()) nav.navigate("resource-detail/$resource/$id")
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
                                                Text(
                                                    detail,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        val status = row.nonBlank("status")
                                        if (status != null) {
                                            StatusBadge(
                                                status,
                                                positive = status in setOf("ACTIVE", "PUBLISHED", "PAID", "OPEN"),
                                            )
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
                                            scope.launch {
                                                load(page + 1, true)
                                                loadingMore = false
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            if (loadingMore) "Loading…" else
                                                "Load more (${current.value.total - current.value.data.size} remaining)",
                                        )
                                    }
                                } else {
                                    Text(
                                        "${current.value.total} record${if (current.value.total == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    val spec = RESOURCE_SPECS[resource]
    if (spec == null) return
    val creating = id == "new"
    val canWrite = spec.writePermission?.let { me.allows(it) } == true
    var state by remember { mutableStateOf<LoadState<Unit>>(LoadState.Loading) }
    var values by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var booleans by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var lookups by remember { mutableStateOf<Map<String, List<JsonObject>>>(emptyMap()) }
    var lookupLabels by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val readOnly = !creating && !canWrite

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
                        FieldType.NUMBER -> record.double(field.key)?.let { com.vidyalayaa.app.util.formatNumber(it) }.orEmpty()
                        FieldType.DATETIME -> record.nonBlank(field.key)?.replace("T", " ")?.take(16).orEmpty()
                        else -> record.nonBlank(field.key).orEmpty()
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
        val list = lookups[ref].orEmpty()
        val found = list.firstOrNull { it.string("id") == value }
        if (found == null) return lookupLabels[value] ?: value
        return found.nonBlank("full_name") ?: found.nonBlank("name") ?: found.nonBlank("title")
            ?: listOfNotNull(found.nonBlank("first_name"), found.nonBlank("last_name")).joinToString(" ")
                .ifBlank {
                    listOfNotNull(found.nonBlank("grade"), found.nonBlank("section")).joinToString(" ")
                        .ifBlank { found.nonBlank("student_code") ?: value }
                }
    }

    fun buildBody(): JsonObject = buildJsonObject {
        spec.fields.forEach { field ->
            if (field.type == FieldType.CHECKBOX) {
                put(field.key, booleans[field.key] == true)
            } else {
                val raw = values[field.key]?.trim().orEmpty()
                if (raw.isBlank()) {
                    if (!field.optional) put(field.key, "")
                } else when (field.type) {
                    FieldType.NUMBER -> put(field.key, raw.toDoubleOrNull() ?: 0.0)
                    FieldType.DATETIME -> put(field.key, raw.replace(" ", "T").let {
                        if (it.length == 16) "$it:00" else it
                    })
                    else -> put(field.key, raw)
                }
            }
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PageHeading(
                if (creating) "New ${spec.title.lowercase().removeSuffix("s")}" else "Edit record",
                spec.title,
                onBack = { nav.popBackStack() },
                action = {
                    if (!creating && canWrite) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete")
                        }
                    }
                },
            )
            when (val current = state) {
                LoadState.Loading -> InlineLoading()
                is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
                is LoadState.Ready -> {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp).padding(bottom = 40.dp),
                    ) {
                        SurfaceCard {
                            Text(
                                if (readOnly) "Read-only view" else "Required details",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.height(10.dp))
                            spec.fields.forEach { field ->
                                FieldInput(
                                    field = field,
                                    value = values[field.key].orEmpty(),
                                    checked = booleans[field.key] == true,
                                    enabled = !readOnly && !saving,
                                    lookups = lookups[field.ref],
                                    lookupLabel = { value -> field.ref?.let { lookupLabel(it, value) } ?: value },
                                    onChange = { values = values + (field.key to it) },
                                    onChecked = { booleans = booleans + (field.key to it) },
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                        if (error != null) {
                            Spacer(Modifier.height(10.dp))
                            Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (!readOnly) {
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    saving = true
                                    error = null
                                    scope.launch {
                                        try {
                                            if (creating) {
                                                container.repo.create(resource, buildBody())
                                            } else {
                                                container.repo.update(resource, id, buildBody())
                                            }
                                            nav.popBackStack()
                                        } catch (e: Throwable) {
                                            error = (e as? ApiException)?.let { apiErrorText(it) }
                                                ?: e.friendlyMessage()
                                        } finally {
                                            saving = false
                                        }
                                    }
                                },
                                enabled = !saving,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                            ) {
                                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                else Text(if (creating) "Create record" else "Save changes")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this record?") },
            text = { Text("This is permanently removed for your school and cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        try {
                            container.repo.delete(resource, id)
                            nav.popBackStack()
                        } catch (e: Throwable) {
                            error = e.friendlyMessage()
                        }
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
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
                Modifier.fillMaxWidth().clickable(enabled = enabled) { onChecked(!checked) }
                    .padding(vertical = 6.dp),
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
    enabled: Boolean = true,
    labelFor: (String) -> String = { it.pretty() },
    onChange: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedTextField(
            value = if (value.isBlank()) "" else labelFor(value),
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
