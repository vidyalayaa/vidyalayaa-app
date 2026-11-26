package com.vidyalayaa.app.ui.homework

import android.net.Uri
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.ShowDatePickerDialog
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatDateTime
import com.vidyalayaa.app.util.todayIso
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun mimeForFileName(name: String): String = when {
    name.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
    name.endsWith(".png", ignoreCase = true) -> "image/png"
    else -> "image/jpeg"
}

private fun sanitizeUploadFileName(raw: String): String =
    raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        .takeLast(100)
        .replace(Regex("\\.(PDF|PNG|JPG|JPEG)$")) { it.value.lowercase(Locale.ROOT) }

@Composable
fun HomeworkScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
    basePath: String = "/homework",
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val isParent = basePath.startsWith("/parent/")
    val canWrite = !isParent && (me.school?.role in listOf("school_admin", "teacher")) && me.can("assignments.write")

    var day by remember { mutableStateOf(todayIso()) }
    var selectedClassId by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(1) }
    var showDatePicker by remember { mutableStateOf(false) }

    var diary by remember { mutableStateOf<JsonObject?>(null) }
    var subjects by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var actionNotice by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    var showEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<JsonObject?>(null) }
    var deletingItem by remember { mutableStateOf<JsonObject?>(null) }
    var deletingBusy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!isParent) {
            subjects = runCatching { container.repo.subjects() }.getOrDefault(emptyList())
        }
    }

    LaunchedEffect(basePath, day, selectedClassId, page, refresh) {
        loading = true
        error = null
        try {
            val q = buildMap {
                put("date", day)
                put("kind", "HOMEWORK")
                put("page", page.toString())
                if (selectedClassId.isNotBlank()) put("class_id", selectedClassId)
            }
            diary = container.api.get("$basePath/diary", q).jsonObject
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val classes = diary?.objects("classes").orEmpty()
    val entries = diary?.objects("data").orEmpty()
    val total = diary?.int("total") ?: entries.size
    val datesWithHomework = diary?.objects("dates").orEmpty()
        .associate { (it.string("date") ?: "") to (it.int("count") ?: 0) }
    val grouped = entries.groupBy { it.nonBlank("subject") ?: it.nonBlank("subject_name") ?: "General homework" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canWrite) {
                ExtendedFloatingActionButton(
                    onClick = { editingItem = null; showEditor = true },
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add homework") },
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 88.dp),
        ) {
            PageHeading(
                title = "Homework diary",
                subtitle = "One day at a time. Every subject in its place.",
                onBack = if (isParent) ({ nav.popBackStack() }) else null,
            )
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SurfaceCard {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(onClick = {
                            runCatching { LocalDate.parse(day).minusDays(1).toString() }.onSuccess { day = it; page = 1 }
                        }) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous date")
                        }
                        OutlinedButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(formatDate(day))
                        }
                        IconButton(onClick = {
                            runCatching { LocalDate.parse(day).plusDays(1).toString() }.onSuccess { day = it; page = 1 }
                        }) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Next date")
                        }
                        TextButton(onClick = { day = todayIso(); page = 1 }) { Text("Today") }
                    }
                    if (!isParent && classes.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        SelectField(
                            label = "Class and section",
                            value = selectedClassId,
                            options = listOf("") + classes.mapNotNull { it.string("id") },
                            labels = mapOf("" to "All my classes") + classes.associate {
                                (it.string("id") ?: "") to "Class ${it.nonBlank("grade") ?: ""} · Section ${it.nonBlank("section") ?: ""}"
                            },
                            onChange = { selectedClassId = it; page = 1 },
                        )
                    }
                }

                // Month calendar highlighting dates with homework
                HomeworkMonthCard(
                    selectedDay = day,
                    counts = datesWithHomework,
                    onSelectDay = { day = it; page = 1 },
                )

                actionNotice?.let {
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.accentSoft, modifier = Modifier.fillMaxWidth()) {
                        Text(it, modifier = Modifier.padding(12.dp), color = palette.accentInk, style = MaterialTheme.typography.bodySmall)
                    }
                }
                actionError?.let {
                    Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall)
                }

                SectionTitle(
                    if (day == todayIso()) "Today · ${formatDate(day)}" else formatDate(day),
                )

                when {
                    loading -> InlineLoading()
                    error != null -> ErrorState(error!!, offline) { refresh++ }
                    entries.isEmpty() -> EmptyState(
                        "No homework for this date",
                        "Choose another date to browse your diary.",
                    )
                    else -> {
                        grouped.forEach { (subjectLabel, rows) ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                                Icon(Icons.Filled.Book, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(subjectLabel, style = MaterialTheme.typography.titleMedium)
                            }
                            rows.forEach { row ->
                                val id = row.string("id").orEmpty()
                                val title = row.nonBlank("title") ?: "Homework"
                                val body = row.nonBlank("body") ?: row.nonBlank("description")
                                val instructions = row.nonBlank("instructions")
                                val storagePath = row.nonBlank("storage_path")
                                val refUrl = row.nonBlank("reference_url") ?: row.nonBlank("reference_link") ?: row.nonBlank("link")
                                val dueAt = row.nonBlank("due_at") ?: row.nonBlank("due_date")

                                SurfaceCard {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "Class ${row.nonBlank("grade") ?: ""} · Section ${row.nonBlank("section") ?: ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.muted,
                                            )
                                            Text(title, style = MaterialTheme.typography.titleMedium)
                                        }
                                        if (canWrite) {
                                            IconButton(onClick = { editingItem = row; showEditor = true }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit homework")
                                            }
                                            IconButton(onClick = { deletingItem = row }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete homework", tint = palette.dangerInk)
                                            }
                                        }
                                    }
                                    if (!body.isNullOrBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(body, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    if (!instructions.isNullOrBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Surface(shape = RoundedCornerShape(10.dp), color = palette.surfaceMuted, modifier = Modifier.fillMaxWidth()) {
                                            Column(Modifier.padding(10.dp)) {
                                                Text("Instructions", style = MaterialTheme.typography.labelLarge)
                                                Spacer(Modifier.height(2.dp))
                                                Text(instructions, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Assigned ${formatDate(row.nonBlank("assigned_on") ?: day)} · " +
                                            if (dueAt != null) "Submit by ${formatDateTime(dueAt)}" else "No submission deadline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted,
                                    )
                                    if (!storagePath.isNullOrBlank() || (!refUrl.isNullOrBlank() && refUrl.startsWith("https://"))) {
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (!storagePath.isNullOrBlank() && id.isNotBlank()) {
                                                OutlinedButton(
                                                    onClick = {
                                                        scope.launch {
                                                            actionError = null
                                                            runCatching {
                                                                val ticket = container.repo.materialDownloadUrl(id)
                                                                val url = ticket.nonBlank("url") ?: error("Download URL unavailable.")
                                                                val fileName = row.nonBlank("filename") ?: storagePath.substringAfterLast('/')
                                                                container.files.downloadAndOpen(
                                                                    container.api,
                                                                    url,
                                                                    fileName.ifBlank { "homework-attachment" },
                                                                    mimeForFileName(fileName),
                                                                )
                                                                actionNotice = "Downloaded $fileName."
                                                            }.onFailure { actionError = it.friendlyMessage() }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Attachment")
                                                }
                                            }
                                            if (!refUrl.isNullOrBlank() && refUrl.startsWith("https://")) {
                                                OutlinedButton(
                                                    onClick = { runCatching { uriHandler.openUri(refUrl) } },
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Reference")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (total > 50 || page > 1) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(enabled = page > 1, onClick = { page-- }) { Text("Previous") }
                                Text("$total homework · Page $page", style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(enabled = page * 50 < total, onClick = { page++ }) { Text("Next") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        ShowDatePickerDialog(
            initialIso = day,
            onDismiss = { showDatePicker = false },
            onSelected = { day = it; page = 1; showDatePicker = false },
        )
    }

    if (showEditor) {
        AssignmentEditorDialog(
            container = container,
            kind = "HOMEWORK",
            initial = editingItem,
            defaultDate = day,
            defaultClassId = selectedClassId.takeIf { it.isNotBlank() },
            defaultSubjectId = null,
            classes = classes,
            subjects = subjects,
            onDismiss = { showEditor = false },
            onSaved = {
                showEditor = false
                actionNotice = if (editingItem == null) "Homework added." else "Homework updated."
                refresh++
            },
        )
    }

    deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { if (!deletingBusy) deletingItem = null },
            containerColor = palette.surface,
            title = { Text("Delete homework") },
            text = { Text("Delete \"${item.nonBlank("title") ?: "homework"}\"? This removes it from diaries and keeps an audit trail.") },
            confirmButton = {
                Button(
                    enabled = !deletingBusy,
                    onClick = {
                        deletingBusy = true
                        scope.launch {
                            runCatching { container.repo.deleteHomework(item.string("id").orEmpty()) }
                                .onSuccess { deletingItem = null; actionNotice = "Homework deleted."; refresh++ }
                                .onFailure { actionError = it.friendlyMessage() }
                            deletingBusy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.dangerInk, contentColor = palette.onAction),
                ) { Text(if (deletingBusy) "Deleting…" else "Delete homework") }
            },
            dismissButton = { TextButton(enabled = !deletingBusy, onClick = { deletingItem = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun HomeworkMonthCard(
    selectedDay: String,
    counts: Map<String, Int>,
    onSelectDay: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val parsed = runCatching { LocalDate.parse(selectedDay) }.getOrDefault(LocalDate.now())
    val ym = YearMonth.of(parsed.year, parsed.month)
    val firstDow = ym.atDay(1).dayOfWeek.value - 1 // 0..6 (Mon..Sun)
    val daysInMonth = ym.lengthOfMonth()
    val today = todayIso()

    SurfaceCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = { onSelectDay(ym.minusMonths(1).atDay(1).toString()) }) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
            }
            Text(
                ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = { onSelectDay(ym.plusMonths(1).atDay(1).toString()) }) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                Text(
                    d,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val cells = List(firstDow) { null } + (1..daysInMonth).map { it }
        val padded = cells + List((7 - cells.size % 7) % 7) { null }
        padded.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { dayNum ->
                    if (dayNum == null) {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val iso = ym.atDay(dayNum).toString()
                        val hasHw = (counts[iso] ?: 0) > 0
                        val selected = iso == selectedDay
                        val isToday = iso == today
                        val bg = when {
                            selected -> palette.action
                            hasHw -> palette.accentSoft
                            else -> palette.surface
                        }
                        val fg = when {
                            selected -> palette.onAction
                            else -> palette.ink
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .then(if (isToday && !selected) Modifier.clickable { onSelectDay(iso) } else Modifier.clickable { onSelectDay(iso) }),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    dayNum.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = fg,
                                )
                                if (hasHw && !selected) {
                                    Box(Modifier.size(4.dp).clip(CircleShape).background(palette.accentInk))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MaterialsScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
    basePath: String = "/materials",
    presetClassId: String? = null,
    presetSubjectId: String? = null,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val canManage = !basePath.startsWith("/parent/") &&
        (me.school?.role in listOf("school_admin", "teacher")) && me.can("assignments.write")

    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var subjects by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedClassId by remember(presetClassId) { mutableStateOf(presetClassId.orEmpty()) }
    var selectedSubjectId by remember(presetSubjectId) { mutableStateOf(presetSubjectId.orEmpty()) }
    var search by remember { mutableStateOf("") }
    var materials by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var actionNotice by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }

    var showEditor by remember { mutableStateOf(false) }
    var editingMat by remember { mutableStateOf<JsonObject?>(null) }
    var archivingMat by remember { mutableStateOf<JsonObject?>(null) }
    var archiveReason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(refresh) {
        try {
            classes = container.repo.classes()
            subjects = container.repo.subjects()
            if (selectedClassId.isBlank() && classes.isNotEmpty()) {
                selectedClassId = classes.first().string("id").orEmpty()
            }
            if (selectedSubjectId.isBlank() && subjects.isNotEmpty()) {
                selectedSubjectId = subjects.first().string("id").orEmpty()
            }
        } catch (_: Throwable) {}
    }

    LaunchedEffect(basePath, selectedClassId, selectedSubjectId, refresh) {
        if (selectedClassId.isBlank() || selectedSubjectId.isBlank()) {
            materials = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = null
        try {
            val res = container.api.get(
                basePath,
                mapOf("class_id" to selectedClassId, "subject_id" to selectedSubjectId, "page_size" to "50"),
            ).jsonObject
            materials = res.objects("data").ifEmpty { res.objects("materials") }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val filtered = materials.filter {
        search.isBlank() ||
            (it.nonBlank("title") ?: "").contains(search, ignoreCase = true) ||
            (it.nonBlank("body") ?: it.nonBlank("description") ?: "").contains(search, ignoreCase = true)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canManage && selectedClassId.isNotBlank() && selectedSubjectId.isNotBlank()) {
                ExtendedFloatingActionButton(
                    onClick = { editingMat = null; showEditor = true },
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add material") },
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 88.dp),
        ) {
            PageHeading(
                title = "Study materials",
                subtitle = "Course notes, guides and printable attachments",
                onBack = { nav.popBackStack() },
            )
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SurfaceCard {
                    SelectField(
                        label = "Class and section",
                        value = selectedClassId,
                        options = classes.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                        labels = classes.associate {
                            (it.string("id") ?: "") to "Class ${it.nonBlank("grade") ?: ""} · ${it.nonBlank("section") ?: ""}"
                        },
                        onChange = { selectedClassId = it },
                    )
                    Spacer(Modifier.height(8.dp))
                    SelectField(
                        label = "Subject",
                        value = selectedSubjectId,
                        options = subjects.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                        labels = subjects.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Subject") },
                        onChange = { selectedSubjectId = it },
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search study materials") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                actionNotice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }
                actionError?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }

                when {
                    loading -> InlineLoading()
                    error != null -> ErrorState(error!!, offline) { refresh++ }
                    filtered.isEmpty() -> EmptyState(
                        "No materials available",
                        "Upload PDF or image study materials for your students, or select another subject.",
                    )
                    else -> filtered.forEach { mat ->
                        val id = mat.string("id").orEmpty()
                        val title = mat.nonBlank("title") ?: "Study Material"
                        val body = mat.nonBlank("body") ?: mat.nonBlank("description")
                        val fileName = mat.nonBlank("filename") ?: mat.nonBlank("storage_path")?.substringAfterLast('/')
                        val hasFile = mat.bool("has_attachment") == true || !fileName.isNullOrBlank() || !mat.nonBlank("storage_path").isNullOrBlank()

                        SurfaceCard {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.titleMedium)
                                    if (!fileName.isNullOrBlank()) {
                                        Text(
                                            fileName.replace(Regex("^[0-9a-f-]{36}-"), ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.muted,
                                        )
                                    }
                                }
                                StatusBadge(mat.nonBlank("subject_name") ?: "Material", positive = true)
                            }
                            if (!body.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(body, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (hasFile && id.isNotBlank()) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                actionError = null
                                                runCatching {
                                                    val ticket = container.repo.materialDownloadUrl(id)
                                                    val url = ticket.nonBlank("url") ?: error("Invalid material address.")
                                                    val name = (fileName ?: "study-material").ifBlank { "study-material" }
                                                    container.files.downloadAndOpen(container.api, url, name, mimeForFileName(name))
                                                    actionNotice = "Opened $name."
                                                }.onFailure { actionError = it.friendlyMessage() }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open / Download")
                                    }
                                }
                                if (canManage) {
                                    OutlinedButton(onClick = { editingMat = mat; showEditor = true }) { Text("Edit") }
                                    OutlinedButton(onClick = { archivingMat = mat; archiveReason = "" }) { Text("Archive") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AssignmentEditorDialog(
            container = container,
            kind = "MATERIAL",
            initial = editingMat,
            defaultDate = todayIso(),
            defaultClassId = selectedClassId.takeIf { it.isNotBlank() },
            defaultSubjectId = selectedSubjectId.takeIf { it.isNotBlank() },
            classes = classes,
            subjects = subjects,
            onDismiss = { showEditor = false },
            onSaved = {
                showEditor = false
                actionNotice = if (editingMat == null) "Study material uploaded." else "Study material updated."
                refresh++
            },
        )
    }

    archivingMat?.let { mat ->
        AlertDialog(
            onDismissRequest = { if (!busy) archivingMat = null },
            containerColor = palette.surface,
            title = { Text("Archive study material") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Archive \"${mat.nonBlank("title") ?: "material"}\"?")
                    LabeledField("Reason", archiveReason, { archiveReason = it })
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy && archiveReason.trim().length >= 3,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching { container.repo.retireResource("assignments", mat.string("id").orEmpty(), archiveReason.trim()) }
                                .onSuccess { archivingMat = null; actionNotice = "Material archived."; refresh++ }
                                .onFailure { actionError = it.friendlyMessage() }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.dangerInk, contentColor = palette.onAction),
                ) { Text(if (busy) "Archiving…" else "Archive material") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { archivingMat = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AssignmentEditorDialog(
    container: AppContainer,
    kind: String,
    initial: JsonObject?,
    defaultDate: String,
    defaultClassId: String?,
    defaultSubjectId: String?,
    classes: List<JsonObject>,
    subjects: List<JsonObject>,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var classId by remember { mutableStateOf(initial?.string("class_id") ?: defaultClassId ?: classes.firstOrNull()?.string("id").orEmpty()) }
    var subjectId by remember { mutableStateOf(initial?.string("subject_id") ?: defaultSubjectId ?: subjects.firstOrNull()?.string("id").orEmpty()) }
    var title by remember { mutableStateOf(initial?.nonBlank("title").orEmpty()) }
    var body by remember { mutableStateOf(initial?.nonBlank("body") ?: initial?.nonBlank("description").orEmpty()) }
    var instructions by remember { mutableStateOf(initial?.nonBlank("instructions").orEmpty()) }
    var assignedOn by remember { mutableStateOf(initial?.nonBlank("assigned_on") ?: defaultDate) }
    var referenceUrl by remember { mutableStateOf(initial?.nonBlank("reference_url").orEmpty()) }
    var pickedFile by remember { mutableStateOf<Triple<ByteArray, String, String>?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val data = container.files.readUri(uri, 10L * 1024L * 1024L)
                    if (!Regex("\\.(pdf|png|jpe?g)$", RegexOption.IGNORE_CASE).containsMatchIn(data.second)) {
                        error("Choose a PDF, PNG or JPEG file.")
                    }
                    pickedFile = data
                    error = null
                }.onFailure { error = it.friendlyMessage() }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = {
            Text(
                when {
                    kind == "MATERIAL" && initial == null -> "New study material"
                    kind == "MATERIAL" -> "Edit study material"
                    initial == null -> "Add homework"
                    else -> "Edit homework"
                },
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (initial == null) {
                    SelectField(
                        label = "Class and section",
                        value = classId,
                        options = classes.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                        labels = classes.associate {
                            (it.string("id") ?: "") to "Class ${it.nonBlank("grade") ?: ""} · ${it.nonBlank("section") ?: ""}"
                        },
                        onChange = { classId = it },
                    )
                    SelectField(
                        label = "Subject",
                        value = subjectId,
                        options = subjects.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                        labels = subjects.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Subject") },
                        onChange = { subjectId = it },
                    )
                }
                LabeledField("Title", title, { title = it })
                LabeledField(
                    if (kind == "MATERIAL") "Notes or description" else "Homework description",
                    body,
                    { body = it },
                    singleLine = false,
                )
                if (kind == "HOMEWORK") {
                    LabeledField("Instructions (optional)", instructions, { instructions = it }, singleLine = false)
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Assigned on: ${formatDate(assignedOn)}")
                    }
                    LabeledField("Reference URL (https://...)", referenceUrl, { referenceUrl = it })
                }
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("application/pdf", "image/png", "image/jpeg")) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(pickedFile?.second ?: "Attach PDF / PNG / JPEG (max 10 MB)")
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    if (title.isBlank()) { error = "Enter a title."; return@Button }
                    if (kind == "MATERIAL" && body.isBlank() && pickedFile == null && initial?.bool("has_attachment") != true) {
                        error = "Add notes or attach a file."
                        return@Button
                    }
                    if (referenceUrl.isNotBlank() && !referenceUrl.trim().startsWith("https://")) {
                        error = "Reference link must start with https://"
                        return@Button
                    }
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            var storagePath = initial?.nonBlank("storage_path")
                            pickedFile?.let { (bytes, rawName, _) ->
                                val cleanName = sanitizeUploadFileName(rawName)
                                val ticket = container.repo.requestMaterialUpload(
                                    buildJsonObject {
                                        put("class_id", classId)
                                        put("subject_id", subjectId)
                                        put("filename", cleanName)
                                    },
                                )
                                val uploadUrl = ticket.nonBlank("signedUrl")
                                    ?: ticket.nonBlank("signed_url")
                                    ?: ticket.nonBlank("url")
                                val path = ticket.nonBlank("path") ?: error("Upload ticket missing path.")
                                if (!uploadUrl.isNullOrBlank()) {
                                    container.api.uploadRawAbsoluteUrl(uploadUrl, mimeForFileName(cleanName), bytes)
                                } else {
                                    val token = ticket.nonBlank("token") ?: error("Upload token unavailable.")
                                    val sbUrl = com.vidyalayaa.app.BuildConfig.SUPABASE_URL.trimEnd('/')
                                    val signedEndpoint = "$sbUrl/storage/v1/object/upload/sign/school-documents/$path?token=$token"
                                    container.api.uploadRawAbsoluteUrl(signedEndpoint, mimeForFileName(cleanName), bytes)
                                }
                                storagePath = path
                            }

                            val payload = buildJsonObject {
                                if (initial == null) {
                                    put("class_id", classId)
                                    put("subject_id", subjectId)
                                    put("kind", kind)
                                    if (kind == "HOMEWORK") put("assigned_on", assignedOn)
                                }
                                put("title", title.trim())
                                if (body.isNotBlank()) put("body", body.trim()) else put("body", JsonNull)
                                if (kind == "HOMEWORK") {
                                    if (instructions.isNotBlank()) put("instructions", instructions.trim()) else put("instructions", JsonNull)
                                    if (referenceUrl.isNotBlank()) put("reference_url", referenceUrl.trim()) else put("reference_url", JsonNull)
                                }
                                if (!storagePath.isNullOrBlank()) put("storage_path", storagePath)
                            }
                            if (initial == null) {
                                container.repo.create("assignments", payload)
                            } else {
                                container.repo.update("assignments", initial.string("id").orEmpty(), payload)
                            }
                            onSaved()
                        } catch (e: Throwable) {
                            error = e.friendlyMessage()
                        } finally {
                            busy = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )

    if (showDatePicker) {
        ShowDatePickerDialog(
            initialIso = assignedOn,
            onDismiss = { showDatePicker = false },
            onSelected = { assignedOn = it; showDatePicker = false },
        )
    }
}
