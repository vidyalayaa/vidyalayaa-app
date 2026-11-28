package com.vidyalayaa.app.ui.academics

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.double
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.data.model.strings
import com.vidyalayaa.app.files.FileStore
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.PersonAvatar
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.ShowDatePickerDialog
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.pretty
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.util.Locale

@Composable
fun AcademicsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val canWrite = me.can("academics.write")
    var sessions by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedSessionId by remember { mutableStateOf<String?>(null) }
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var expandedSectionId by remember { mutableStateOf<String?>(null) }
    var sectionSubjects by remember { mutableStateOf<Map<String, List<JsonObject>>>(emptyMap()) }
    var legacyAssignments by remember { mutableStateOf<Map<String, List<JsonObject>>>(emptyMap()) }
    var showSessionsDrawer by remember { mutableStateOf(false) }

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }

    var designateClassTarget by remember { mutableStateOf<JsonObject?>(null) }
    var addSubjectClassTarget by remember { mutableStateOf<JsonObject?>(null) }
    var createSessionOpen by remember { mutableStateOf(false) }
    var createClassOpen by remember { mutableStateOf(false) }

    LaunchedEffect(selectedSessionId, refresh) {
        loading = true
        error = null
        try {
            sessions = container.repo.lookup("academic_sessions")
            val activeSession = selectedSessionId
                ?: sessions.firstOrNull { it.bool("is_current") == true }?.string("id")
                ?: sessions.firstOrNull()?.string("id")
            if (selectedSessionId == null && activeSession != null) {
                selectedSessionId = activeSession
            }
            val res = container.repo.academicsClasses(selectedSessionId)
            classes = res.objects("data")
        } catch (t: Throwable) {
            offline = t.isOffline()
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(expandedSectionId) {
        val cid = expandedSectionId ?: return@LaunchedEffect
        val sub = runCatching { container.repo.classSubjects(cid).objects("data") }.getOrElse { emptyList() }
        val leg = runCatching { container.repo.unconfiguredAssignments(cid).objects("data") }.getOrElse { emptyList() }
        sectionSubjects = sectionSubjects + (cid to sub)
        legacyAssignments = legacyAssignments + (cid to leg)
    }

    if (designateClassTarget != null) {
        DesignateClassTeacherDialog(
            container = container,
            classroom = designateClassTarget!!,
            onDismiss = { designateClassTarget = null },
            onSaved = {
                designateClassTarget = null
                feedback = "Class teacher updated."
                refresh++
            },
        )
    }

    if (addSubjectClassTarget != null) {
        AddClassSubjectDialog(
            container = container,
            classroom = addSubjectClassTarget!!,
            onDismiss = { addSubjectClassTarget = null },
            onSaved = { cid ->
                addSubjectClassTarget = null
                feedback = "Subject assigned."
                expandedSectionId = null
                expandedSectionId = cid
                refresh++
            },
        )
    }

    if (createSessionOpen) {
        QuickCreateSessionDialog(
            container = container,
            onDismiss = { createSessionOpen = false },
            onSaved = {
                createSessionOpen = false
                feedback = "Academic session saved."
                refresh++
            },
        )
    }

    if (createClassOpen) {
        QuickCreateClassDialog(
            container = container,
            sessionId = selectedSessionId.orEmpty(),
            onDismiss = { createClassOpen = false },
            onSaved = {
                createClassOpen = false
                feedback = "Class section created."
                refresh++
            },
        )
    }

    val filtered = remember(classes, search) {
        if (search.isBlank()) classes
        else {
            val q = search.trim().lowercase(Locale.US)
            classes.filter {
                "${it.nonBlank("grade").orEmpty()} ${it.nonBlank("section").orEmpty()} ${it.nonBlank("class_teacher_name").orEmpty()}"
                    .lowercase(Locale.US).contains(q)
            }
        }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { "${it.nonBlank("grade") ?: "Class"}" }
    }

    LazyColumn(Modifier.fillMaxSize().background(brand.canvas)) {
        item {
            PageHeading(
                eyebrow = "ACADEMICS",
                title = "Classes, subjects & years",
                subtitle = "Academic sessions, grade sections, subject teachers, and year promotion",
                action = {
                    if (me.role == "school_admin") {
                        TextButton(onClick = { nav.navigate("academic-years") }) { Text("Promote Year") }
                    }
                },
            )
        }

        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (sessions.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sessions.forEach { s ->
                            val sid = s.string("id").orEmpty()
                            FilterChip(
                                selected = selectedSessionId == sid,
                                onClick = { selectedSessionId = sid },
                                label = { Text("${s.nonBlank("name") ?: "Session"}${if (s.bool("is_current") == true) " • Current" else ""}") },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search grade, section or teacher") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showSessionsDrawer = !showSessionsDrawer }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text(if (showSessionsDrawer) "Hide sessions" else "Academic sessions (${sessions.size})")
                    }
                    if (canWrite) {
                        Button(
                            onClick = { createClassOpen = true },
                            colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add class")
                        }
                    }
                }
            }
        }

        feedback?.let { msg ->
            item {
                Surface(color = brand.successSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                    Text(msg, color = brand.successInk, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }
        }

        if (showSessionsDrawer) {
            item {
                Box(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    SurfaceCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Academic Sessions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (canWrite) {
                                    TextButton(onClick = { createSessionOpen = true }) { Text("+ New") }
                                }
                            }
                            sessions.forEach { s ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(s.nonBlank("name") ?: "Session", style = MaterialTheme.typography.titleSmall)
                                        Text("${formatDate(s.nonBlank("starts_on"))} – ${formatDate(s.nonBlank("ends_on"))}", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                    }
                                    if (s.bool("is_current") == true) StatusBadge("CURRENT", true)
                                }
                            }
                        }
                    }
                }
            }
        }

        when {
            loading -> item { InlineLoading() }
            error != null -> item { ErrorState(error!!, offline) { refresh++ } }
            grouped.isEmpty() -> item { EmptyState("No classes configured", "Create an academic session and class section to begin.") }
            else -> {
                grouped.forEach { (gradeLabel, sections) ->
                    item {
                        Box(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                            Text("Grade $gradeLabel · ${sections.size} section(s)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = brand.ink)
                        }
                    }
                    items(sections) { sec ->
                        val cid = sec.string("id").orEmpty()
                        val expanded = expandedSectionId == cid
                        val studentCount = sec.int("student_count") ?: 0
                        val subjCount = sec.int("subject_count") ?: 0
                        val genderLine = listOfNotNull(
                            sec.int("male_count")?.takeIf { it > 0 }?.let { "$it M" },
                            sec.int("female_count")?.takeIf { it > 0 }?.let { "$it F" },
                        ).joinToString(" · ")

                        Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                            SurfaceCard(onClick = { expandedSectionId = if (expanded) null else cid }) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("Grade ${sec.nonBlank("grade")} · Section ${sec.nonBlank("section")}", style = MaterialTheme.typography.titleMedium, color = brand.ink)
                                            Text(
                                                listOfNotNull(
                                                    "$studentCount students",
                                                    genderLine.takeIf { it.isNotBlank() },
                                                    "$subjCount subjects",
                                                    sec.nonBlank("class_teacher_name")?.let { "Class Teacher: $it" },
                                                ).joinToString(" · "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = brand.muted,
                                            )
                                        }
                                        Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = brand.muted)
                                    }

                                    if (expanded) {
                                        HorizontalDivider(color = brand.line)
                                        if (canWrite) {
                                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(onClick = { designateClassTarget = sec }, shape = RoundedCornerShape(10.dp)) {
                                                    Text("Class teacher")
                                                }
                                                OutlinedButton(onClick = { addSubjectClassTarget = sec }, shape = RoundedCornerShape(10.dp)) {
                                                    Text("+ Assign subject")
                                                }
                                                OutlinedButton(onClick = { nav.navigate("materials") }, shape = RoundedCornerShape(10.dp)) {
                                                    Text("Materials")
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        scope.launch {
                                                            runCatching { container.repo.retireResource("classes", cid, "Archived via Academics") }
                                                                .onSuccess {
                                                                    feedback = "Section archived."
                                                                    refresh++
                                                                }
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                ) {
                                                    Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(15.dp), tint = brand.dangerInk)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Archive", color = brand.dangerInk)
                                                }
                                            }
                                        }

                                        val subs = sectionSubjects[cid].orEmpty()
                                        Text("Assigned subjects (${subs.size})", style = MaterialTheme.typography.labelLarge, color = brand.ink)
                                        if (subs.isEmpty()) {
                                            Text("No subjects configured for this section yet.", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                        } else {
                                            subs.forEach { sub ->
                                                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                    Column(Modifier.weight(1f)) {
                                                        Text(sub.nonBlank("subject_name") ?: sub.nonBlank("name") ?: "Subject", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                                        Text(sub.nonBlank("teacher_name") ?: "Teacher", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                                    }
                                                    if (canWrite) {
                                                        val assignId = sub.nonBlank("assignment_id") ?: sub.nonBlank("id")
                                                        if (!assignId.isNullOrBlank()) {
                                                            TextButton(onClick = {
                                                                scope.launch {
                                                                    runCatching { container.repo.retireResource("teacher_class_assignments", assignId, "Ended assignment") }
                                                                        .onSuccess {
                                                                            expandedSectionId = null
                                                                            expandedSectionId = cid
                                                                        }
                                                                }
                                                            }) { Text("Retire", color = brand.dangerInk) }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        val legacy = legacyAssignments[cid].orEmpty()
                                        if (legacy.isNotEmpty()) {
                                            Text("${legacy.size} unconfigured legacy assignment(s)", style = MaterialTheme.typography.labelSmall, color = brand.warningInk)
                                        }
                                    }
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
fun AcademicYearsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf("promote") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var workspace by remember { mutableStateOf<JsonObject?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    // Prepare Step 1 state
    var selectedRunId by remember { mutableStateOf("") }
    var targetSessionChoice by remember { mutableStateOf("") }
    var newSessionName by remember { mutableStateOf("") }
    var newStart by remember { mutableStateOf("") }
    var newEnd by remember { mutableStateOf("") }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showActPicker by remember { mutableStateOf(false) }
    var copyTeaching by remember { mutableStateOf(true) }
    var copyTimetable by remember { mutableStateOf(true) }
    var copyFees by remember { mutableStateOf(true) }

    // Plan Step 2 state
    var runStudents by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loadingStudents by remember { mutableStateOf(false) }
    var activationOn by remember { mutableStateOf("") }
    var rollMode by remember { mutableStateOf("KEEP") }
    var generateFees by remember { mutableStateOf(true) }
    // mapping: source_class_id -> Triple(outcome, target_class_id?, fee_structure_id?)
    var classMappings by remember { mutableStateOf<Map<String, Triple<String, String?, String?>>>(emptyMap()) }
    var previewResult by remember { mutableStateOf<JsonObject?>(null) }
    var confirmText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val timetableAvailable = me.featureOn("timetable") && me.can("timetable.write")

    LaunchedEffect(reloadKey) {
        loading = true
        error = null
        try {
            val ws = container.repo.promotionWorkspace()
            workspace = ws
            val years = ws.objects("years")
            val runs = ws.objects("runs")
            val source = years.firstOrNull { it.bool("is_current") == true && it.nonBlank("closed_at") == null }
            if (newStart.isBlank() && source != null) {
                runCatching { LocalDate.parse(source.nonBlank("ends_on")).plusDays(1) }
                    .onSuccess { d ->
                        newStart = d.toString()
                        newEnd = d.plusDays(364).toString()
                    }
            }
            if (selectedRunId.isBlank()) {
                selectedRunId = runs.firstOrNull { it.nonBlank("status") == "PREPARED" }?.string("id").orEmpty()
            }
        } catch (t: Throwable) {
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val runs = workspace?.objects("runs").orEmpty()
    val years = workspace?.objects("years").orEmpty()
    val allClasses = workspace?.objects("classes").orEmpty()
    val structures = workspace?.objects("structures").orEmpty()
    val currentSourceYear = years.firstOrNull { it.bool("is_current") == true && it.nonBlank("closed_at") == null }
    val selectedRun = runs.firstOrNull { it.string("id") == selectedRunId }

    LaunchedEffect(selectedRun?.string("id"), selectedRun?.string("status")) {
        previewResult = null
        confirmText = ""
        val run = selectedRun
        if (run == null || run.nonBlank("status") != "PREPARED") {
            runStudents = emptyList()
            classMappings = emptyMap()
            return@LaunchedEffect
        }
        val rid = run.string("id").orEmpty()
        val srcId = run.string("source_session_id").orEmpty()
        val tgtId = run.string("target_session_id").orEmpty()
        val tgtYear = years.firstOrNull { it.string("id") == tgtId }
        activationOn = tgtYear?.nonBlank("starts_on") ?: workspace?.nonBlank("today") ?: LocalDate.now().toString()
        val oldClasses = allClasses.filter { it.string("academic_session_id") == srcId }
        val nextClasses = allClasses.filter { it.string("academic_session_id") == tgtId }
        fun latestFeeFor(classId: String?): String? {
            if (classId.isNullOrBlank()) return null
            return structures.firstOrNull {
                it.string("academic_session_id") == tgtId && classId in it.strings("class_ids")
            }?.string("id")
        }
        classMappings = oldClasses.associate { c ->
            val g = c.nonBlank("grade").orEmpty()
            val sec = c.nonBlank("section").orEmpty()
            val nextGrade = g.toIntOrNull()?.plus(1)?.toString()
            val dest = nextClasses.firstOrNull { it.nonBlank("grade") == nextGrade && it.nonBlank("section") == sec }?.string("id")
            c.string("id").orEmpty() to Triple("PROMOTE", dest, latestFeeFor(dest))
        }
        loadingStudents = true
        runStudents = runCatching { container.repo.fetchAllPages("/promotion/$rid/students") }
            .getOrElse { workspace?.objects("students").orEmpty() }
        loadingStudents = false
    }

    if (showStartPicker) {
        ShowDatePickerDialog(newStart, { showStartPicker = false }) { newStart = it }
    }
    if (showEndPicker) {
        ShowDatePickerDialog(newEnd, { showEndPicker = false }) { newEnd = it }
    }
    if (showActPicker) {
        ShowDatePickerDialog(activationOn, { showActPicker = false }) { activationOn = it; previewResult = null }
    }

    LazyColumn(Modifier.fillMaxSize().background(brand.canvas)) {
        item {
            PageHeading(
                eyebrow = "ACADEMIC YEARS",
                title = "Year promotion & archive",
                subtitle = "Prepare → Map classes & students → Review & activate",
                onBack = { nav.popBackStack() },
            )
        }
        item {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = activeTab == "promote", onClick = { activeTab = "promote" }, label = { Text("Promote & activate") })
                FilterChip(selected = activeTab == "archive", onClick = { activeTab = "archive" }, label = { Text("Past year archive") })
            }
        }
        feedback?.let { msg ->
            item {
                Surface(color = brand.successSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                    Text(msg, color = brand.successInk, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }
        }
        if (loading) {
            item { InlineLoading() }
        } else if (error != null) {
            item { ErrorState(error!!) { reloadKey++ } }
        } else if (activeTab == "promote") {
            item {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SurfaceCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("CURRENT OPEN SESSION", style = MaterialTheme.typography.labelSmall, color = brand.muted, fontWeight = FontWeight.Bold)
                            Text(currentSourceYear?.nonBlank("name") ?: "No active session", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (currentSourceYear != null) {
                                Text("${formatDate(currentSourceYear.nonBlank("starts_on"))} – ${formatDate(currentSourceYear.nonBlank("ends_on"))}", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                            }
                        }
                    }

                    if (runs.isNotEmpty()) {
                        SurfaceCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("PREPARED / COMPLETED RUNS", style = MaterialTheme.typography.labelSmall, color = brand.muted, fontWeight = FontWeight.Bold)
                                val runLabels = mapOf("" to "Prepare another year") + runs.associate { r ->
                                    val rid = r.string("id").orEmpty()
                                    val srcName = years.firstOrNull { it.string("id") == r.string("source_session_id") }?.nonBlank("name") ?: "Source"
                                    val tgtName = years.firstOrNull { it.string("id") == r.string("target_session_id") }?.nonBlank("name") ?: "Target"
                                    val st = if (r.nonBlank("status") == "COMPLETED") "Completed" else "Prepared"
                                    rid to "$srcName → $tgtName · $st"
                                }
                                SelectField(
                                    label = "Active promotion run",
                                    value = selectedRunId,
                                    options = listOf("") + runs.mapNotNull { it.string("id") },
                                    labels = runLabels,
                                    onChange = { selectedRunId = it },
                                )
                            }
                        }
                    }

                    if (selectedRun == null) {
                        val existingTargets = if (currentSourceYear != null) {
                            val srcEnd = currentSourceYear.nonBlank("ends_on").orEmpty()
                            years.filter {
                                it.bool("is_current") != true &&
                                    it.nonBlank("closed_at") == null &&
                                    (it.nonBlank("starts_on").orEmpty() > srcEnd) &&
                                    runs.none { r -> r.string("target_session_id") == it.string("id") }
                            }
                        } else emptyList()

                        SurfaceCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("STEP 1 · PREPARE NEXT YEAR", style = MaterialTheme.typography.labelSmall, color = brand.accentInk, fontWeight = FontWeight.Bold)
                                if (currentSourceYear == null) {
                                    Text("Set an initial current academic year in Academic Sessions first.", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                } else {
                                    if (existingTargets.isNotEmpty()) {
                                        SelectField(
                                            label = "Target academic year",
                                            value = targetSessionChoice,
                                            options = listOf("") + existingTargets.mapNotNull { it.string("id") },
                                            labels = mapOf("" to "Create a new academic year") + existingTargets.associate {
                                                (it.string("id") ?: "") to "${it.nonBlank("name") ?: "Year"} (${formatDate(it.nonBlank("starts_on"))})"
                                            },
                                            onChange = { chosen ->
                                                targetSessionChoice = chosen
                                                if (chosen.isNotBlank() && allClasses.any { it.string("academic_session_id") == chosen }) {
                                                    copyTeaching = false
                                                    copyTimetable = false
                                                    copyFees = false
                                                }
                                            },
                                        )
                                    }
                                    if (targetSessionChoice.isBlank()) {
                                        LabeledField("New year name (e.g. 2027-2028)", newSessionName, { newSessionName = it })
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { showStartPicker = true }, modifier = Modifier.weight(1f)) { Text(newStart.ifBlank { "Starts on" }) }
                                            OutlinedButton(onClick = { showEndPicker = true }, modifier = Modifier.weight(1f)) { Text(newEnd.ifBlank { "Ends on" }) }
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Copy subjects & teacher assignments", style = MaterialTheme.typography.bodySmall)
                                        Switch(
                                            checked = copyTeaching,
                                            onCheckedChange = {
                                                copyTeaching = it
                                                if (!it) copyTimetable = false
                                            },
                                        )
                                    }
                                    if (timetableAvailable) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("Copy class timetables", style = MaterialTheme.typography.bodySmall)
                                            Switch(
                                                checked = copyTimetable && copyTeaching,
                                                enabled = copyTeaching,
                                                onCheckedChange = { copyTimetable = it },
                                            )
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Copy class fee structures", style = MaterialTheme.typography.bodySmall)
                                        Switch(checked = copyFees, onCheckedChange = { copyFees = it })
                                    }
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                busy = true; error = null; feedback = null
                                                try {
                                                    val body = buildJsonObject {
                                                        put("source_session_id", currentSourceYear.string("id").orEmpty())
                                                        if (targetSessionChoice.isNotBlank()) {
                                                            put("target_session_id", targetSessionChoice)
                                                        } else {
                                                            put(
                                                                "new_year",
                                                                buildJsonObject {
                                                                    put("name", newSessionName.trim())
                                                                    put("starts_on", newStart)
                                                                    put("ends_on", newEnd)
                                                                },
                                                            )
                                                        }
                                                        put("copy_teaching", copyTeaching)
                                                        put("copy_timetable", copyTeaching && copyTimetable && timetableAvailable)
                                                        put("copy_fees", copyFees)
                                                    }
                                                    val res = container.repo.promotionPrepare(body)
                                                    selectedRunId = res.string("id").orEmpty()
                                                    feedback = "Next year workspace prepared."
                                                    reloadKey++
                                                } catch (t: Throwable) {
                                                    error = t.friendlyMessage()
                                                } finally { busy = false }
                                            }
                                        },
                                        enabled = !busy && (targetSessionChoice.isNotBlank() || (newSessionName.isNotBlank() && newStart.isNotBlank() && newEnd.isNotBlank())),
                                        colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { Text(if (busy) "Preparing…" else "Prepare year") }
                                }
                            }
                        }
                    } else if (selectedRun.nonBlank("status") == "COMPLETED") {
                        SurfaceCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("ACADEMIC YEAR ACTIVATED", style = MaterialTheme.typography.labelSmall, color = brand.successInk, fontWeight = FontWeight.Bold)
                                Text("This promotion run is complete. Historical attendance, marks, and balances stay connected.", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                OutlinedButton(onClick = { activeTab = "archive" }) { Text("View past year archive") }
                            }
                        }
                    } else {
                        val srcId = selectedRun.string("source_session_id").orEmpty()
                        val tgtId = selectedRun.string("target_session_id").orEmpty()
                        val oldClasses = allClasses.filter { it.string("academic_session_id") == srcId }
                        val nextClasses = allClasses.filter { it.string("academic_session_id") == tgtId }
                        val targetLabels = mapOf("" to "None / Leaving") + nextClasses.associate {
                            (it.string("id") ?: "") to "Class ${it.nonBlank("grade") ?: ""} · ${it.nonBlank("section") ?: ""}"
                        }
                        val outcomes = listOf("PROMOTE", "REPEAT", "GRADUATED", "TRANSFERRED", "WITHDRAWN")

                        fun buildPlan(): JsonObject = buildJsonObject {
                            put("promotion_id", selectedRun.string("id").orEmpty())
                            put("activation_on", activationOn)
                            put("generate_fees", generateFees)
                            put("roll_numbers", rollMode)
                            put(
                                "mappings",
                                buildJsonArray {
                                    oldClasses.forEach { c ->
                                        val cid = c.string("id").orEmpty()
                                        val (outcome, targetCid, feeId) = classMappings[cid] ?: Triple("PROMOTE", null, null)
                                        add(
                                            buildJsonObject {
                                                put("source_class_id", cid)
                                                put("outcome", outcome)
                                                if (!targetCid.isNullOrBlank()) put("target_class_id", targetCid) else put("target_class_id", JsonNull)
                                                if (generateFees && !feeId.isNullOrBlank()) put("fee_structure_id", feeId) else put("fee_structure_id", JsonNull)
                                            },
                                        )
                                    }
                                },
                            )
                            put("exceptions", buildJsonArray { })
                        }

                        SurfaceCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("STEP 2 · MAP CLASSES & SETTINGS", style = MaterialTheme.typography.labelSmall, color = brand.accentInk, fontWeight = FontWeight.Bold)
                                OutlinedButton(onClick = { showActPicker = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Activation date: ${formatDate(activationOn)}")
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = rollMode == "KEEP", onClick = { rollMode = "KEEP"; previewResult = null }, label = { Text("Keep roll #") })
                                    FilterChip(selected = rollMode == "RENUMBER", onClick = { rollMode = "RENUMBER"; previewResult = null }, label = { Text("Renumber") })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Generate destination fee assessments", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = generateFees, onCheckedChange = { generateFees = it; previewResult = null })
                                }
                                if (loadingStudents) {
                                    Text("Loading source roster…", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                } else {
                                    Text("${runStudents.size} active students in source year", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                }
                                oldClasses.forEach { c ->
                                    val cid = c.string("id").orEmpty()
                                    val cur = classMappings[cid] ?: Triple("PROMOTE", null, null)
                                    HorizontalDivider(color = brand.line)
                                    Text("Class ${c.nonBlank("grade") ?: ""} · Section ${c.nonBlank("section") ?: ""}", style = MaterialTheme.typography.titleSmall, color = brand.ink)
                                    SelectField(
                                        label = "Outcome",
                                        value = cur.first,
                                        options = outcomes,
                                        labels = outcomes.associateWith { it.pretty() },
                                        onChange = { nextOut ->
                                            val newTarget = when (nextOut) {
                                                "REPEAT" -> nextClasses.firstOrNull {
                                                    it.nonBlank("grade") == c.nonBlank("grade") && it.nonBlank("section") == c.nonBlank("section")
                                                }?.string("id")
                                                "PROMOTE" -> cur.second
                                                else -> null
                                            }
                                            val feeId = newTarget?.let { tId ->
                                                structures.firstOrNull { it.string("academic_session_id") == tgtId && tId in it.strings("class_ids") }?.string("id")
                                            }
                                            classMappings = classMappings + (cid to Triple(nextOut, newTarget, feeId))
                                            previewResult = null
                                        },
                                    )
                                    if (cur.first in listOf("PROMOTE", "REPEAT")) {
                                        SelectField(
                                            label = "Destination class",
                                            value = cur.second.orEmpty(),
                                            options = listOf("") + nextClasses.mapNotNull { it.string("id") },
                                            labels = targetLabels,
                                            onChange = { tid ->
                                                val chosen = tid.takeIf { it.isNotBlank() }
                                                val feeId = chosen?.let { tId ->
                                                    structures.firstOrNull { it.string("academic_session_id") == tgtId && tId in it.strings("class_ids") }?.string("id")
                                                }
                                                classMappings = classMappings + (cid to Triple(cur.first, chosen, feeId))
                                                previewResult = null
                                            },
                                        )
                                        val destStructures = structures.filter {
                                            it.string("academic_session_id") == tgtId && !cur.second.isNullOrBlank() && cur.second!! in it.strings("class_ids")
                                        }
                                        if (generateFees && destStructures.isNotEmpty()) {
                                            SelectField(
                                                label = "Fee structure",
                                                value = cur.third.orEmpty(),
                                                options = listOf("") + destStructures.mapNotNull { it.string("id") },
                                                labels = mapOf("" to "None") + destStructures.associate {
                                                    (it.string("id") ?: "") to "Grade ${it.nonBlank("grade") ?: ""} · v${it.int("version") ?: 1}"
                                                },
                                                onChange = { fid ->
                                                    classMappings = classMappings + (cid to Triple(cur.first, cur.second, fid.takeIf { it.isNotBlank() }))
                                                    previewResult = null
                                                },
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            busy = true; error = null
                                            try {
                                                previewResult = container.repo.promotionPreview(buildPlan())
                                            } catch (t: Throwable) {
                                                error = t.friendlyMessage()
                                            } finally { busy = false }
                                        }
                                    },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text("Preview promotion") }

                                previewResult?.let { prev ->
                                    val blockers = prev.strings("blockers")
                                    val warnings = prev.strings("warnings")
                                    blockers.forEach { b -> Text("Blocker: $b", color = brand.dangerInk, style = MaterialTheme.typography.bodySmall) }
                                    warnings.forEach { w -> Text("Warning: $w", color = brand.warningInk, style = MaterialTheme.typography.bodySmall) }
                                    val counts = prev.obj("counts")
                                    if (counts != null) {
                                        Text(
                                            "Promote: ${counts.int("promoted") ?: 0} · Repeat: ${counts.int("repeating") ?: 0} · Graduated: ${counts.int("graduated") ?: 0} · Total: ${counts.int("total") ?: 0}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = brand.ink,
                                        )
                                    }
                                    prev.obj("fees")?.let { fObj ->
                                        if ((fObj.int("installments") ?: 0) > 0) {
                                            Text(
                                                "New-year fees: ${fObj.nonBlank("currency") ?: "INR"} ${fObj.nonBlank("amount") ?: "0"} (${fObj.int("installments") ?: 0} installments)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = brand.muted,
                                            )
                                        }
                                    }
                                    val token = prev.string("token").orEmpty()
                                    if (blockers.isEmpty() && token.isNotBlank()) {
                                        LabeledField("Type ACTIVATE to confirm", confirmText, { confirmText = it })
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    busy = true; error = null
                                                    try {
                                                        container.repo.promotionActivate(
                                                            buildJsonObject {
                                                                put("plan", buildPlan())
                                                                put("token", token)
                                                                put("confirmation", "ACTIVATE")
                                                            },
                                                        )
                                                        feedback = "New academic year activated!"
                                                        previewResult = null
                                                        confirmText = ""
                                                        reloadKey++
                                                    } catch (t: Throwable) {
                                                        error = t.friendlyMessage()
                                                    } finally { busy = false }
                                                }
                                            },
                                            enabled = !busy && confirmText.trim() == "ACTIVATE",
                                            colors = ButtonDefaults.buttonColors(containerColor = brand.dangerInk, contentColor = androidx.compose.ui.graphics.Color.White),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) { Text("Activate new academic year") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val todayStr = workspace?.nonBlank("today") ?: LocalDate.now().toString()
            val pastSessions = years.filter {
                !it.nonBlank("closed_at").isNullOrBlank() || (it.bool("is_current") != true && it.nonBlank("ends_on").orEmpty() <= todayStr)
            }.ifEmpty { years.filter { it.bool("is_current") != true } }
            item { YearHistoryPanel(container = container, pastSessions = pastSessions) }
        }
    }
}

@Composable
private fun YearHistoryPanel(container: AppContainer, pastSessions: List<JsonObject>) {
    val brand = MaterialTheme.brand
    var sessionId by remember { mutableStateOf(pastSessions.firstOrNull()?.string("id").orEmpty()) }
    var section by remember { mutableStateOf("students") }
    var page by remember { mutableIntStateOf(1) }
    var rows by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    val archiveTabs = listOf("students", "attendance", "results", "homework", "subjects", "timetable", "fees", "payments")

    LaunchedEffect(sessionId, section, page) {
        if (sessionId.isBlank()) return@LaunchedEffect
        loading = true
        rows = runCatching { container.repo.yearHistory(sessionId, section, page = page).objects("data") }
            .getOrElse { emptyList() }
        loading = false
    }

    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (pastSessions.isEmpty()) {
            EmptyState("No past years archived", "Archived academic years appear here after promotion.")
            return
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pastSessions.forEach { s ->
                val sid = s.string("id").orEmpty()
                FilterChip(selected = sessionId == sid, onClick = { sessionId = sid; page = 1 }, label = { Text(s.nonBlank("name") ?: "Session") })
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            archiveTabs.forEach { tab ->
                FilterChip(selected = section == tab, onClick = { section = tab; page = 1 }, label = { Text(tab.pretty()) })
            }
        }
        if (loading) InlineLoading()
        else if (rows.isEmpty()) EmptyState("No archived $section records", "No records stored for this archived year.")
        else {
            rows.forEach { row ->
                SurfaceCard {
                    val primary = row.nonBlank("student_name") ?: row.nonBlank("full_name") ?: row.nonBlank("title") ?: row.nonBlank("name") ?: row.nonBlank("subject_name") ?: row.nonBlank("id") ?: "Record"
                    val sub = listOfNotNull(row.nonBlank("student_code"), row.nonBlank("grade"), row.nonBlank("status"), row.nonBlank("date")).joinToString(" · ")
                    Text(primary, style = MaterialTheme.typography.titleSmall, color = brand.ink)
                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = brand.muted)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(enabled = page > 1, onClick = { page-- }) { Text("Previous") }
                Text("Page $page", style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterVertically))
                TextButton(enabled = rows.size >= 50, onClick = { page++ }) { Text("Next") }
            }
        }
    }
}

@Composable
fun TeacherRosterScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val brand = MaterialTheme.brand
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedClassId by remember { mutableStateOf<String?>(null) }
    var students by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        try {
            classes = container.repo.teachingClasses()
            selectedClassId = classes.firstOrNull()?.string("id")
        } catch (t: Throwable) {
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(selectedClassId) {
        val cid = selectedClassId ?: return@LaunchedEffect
        students = runCatching { container.repo.resourceList("students", pageSize = 100, filters = mapOf("class_id" to cid)).data }
            .getOrElse { emptyList() }
    }

    LazyColumn(Modifier.fillMaxSize().background(brand.canvas)) {
        item { PageHeading("Students & parents", "Roster across your assigned classes", onBack = { nav.popBackStack() }) }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                classes.forEach { c ->
                    val cid = c.string("id").orEmpty()
                    FilterChip(
                        selected = selectedClassId == cid,
                        onClick = { selectedClassId = cid },
                        label = { Text("Grade ${c.nonBlank("grade") ?: ""} ${c.nonBlank("section") ?: ""}") },
                    )
                }
            }
        }
        if (loading) item { InlineLoading() }
        else if (error != null) item { ErrorState(error!!) }
        else if (students.isEmpty()) item { EmptyState("No students in this class") }
        else {
            items(students) { st ->
                val sid = st.string("id").orEmpty()
                val fullName = "${st.nonBlank("first_name").orEmpty()} ${st.nonBlank("last_name").orEmpty()}".trim().ifBlank { st.nonBlank("student_code") ?: "Student" }
                Box(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    SurfaceCard(onClick = { if (sid.isNotBlank()) nav.navigate("resource/students/$sid") }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PersonAvatar(container, "student", sid, fullName, st.nonBlank("profile_photo_id") ?: st.nonBlank("photo_revision"), size = 40.dp)
                            Column(Modifier.weight(1f)) {
                                Text(fullName, style = MaterialTheme.typography.titleMedium, color = brand.ink)
                                Text(st.nonBlank("student_code").orEmpty(), style = MaterialTheme.typography.bodySmall, color = brand.muted)
                            }
                            StatusBadge(st.nonBlank("status") ?: "ACTIVE")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherAssessmentsScreen(container: AppContainer, me: Me, kind: String, nav: NavHostController) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedClassId by remember { mutableStateOf<String?>(null) }
    var exams by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    var rollExamTarget by remember { mutableStateOf<JsonObject?>(null) }
    var bulkExamTarget by remember { mutableStateOf<JsonObject?>(null) }

    LaunchedEffect(kind, refresh) {
        loading = true
        error = null
        try {
            val allClasses = container.repo.teachingClasses()
            classes = if (kind == "OFFICIAL") allClasses.filter { it.bool("is_class_teacher") == true } else allClasses
            if (selectedClassId == null) selectedClassId = classes.firstOrNull()?.string("id")
            val allExams = container.repo.resourceList("exams", pageSize = 100, filters = mapOf("class_id" to selectedClassId)).data
            exams = allExams.filter { (it.nonBlank("assessment_kind") ?: "OFFICIAL") == kind }
        } catch (t: Throwable) {
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    rollExamTarget?.let { exam ->
        RollMarksDialog(container = container, exam = exam, onDismiss = { rollExamTarget = null }, onDone = { rollExamTarget = null; refresh++ })
    }

    bulkExamTarget?.let { exam ->
        BulkMarksDialog(container = container, exam = exam, onDismiss = { bulkExamTarget = null }, onDone = { bulkExamTarget = null; refresh++ })
    }

    LazyColumn(Modifier.fillMaxSize().background(brand.canvas)) {
        item {
            PageHeading(
                eyebrow = if (kind == "SUBJECT_TEST") "SUBJECT TESTS" else "OFFICIAL RESULTS",
                title = if (kind == "SUBJECT_TEST") "Subject tests" else "Official exam results",
                subtitle = if (kind == "SUBJECT_TEST") "Create tests, enter marks by roll number or CSV" else "Class teacher exam marks entry",
                onBack = { nav.popBackStack() },
                action = {
                    if (kind == "SUBJECT_TEST" && me.can("assessments.write")) {
                        TextButton(onClick = { nav.navigate("resource/exams/new") }) { Text("+ New test") }
                    }
                },
            )
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                classes.forEach { c ->
                    val cid = c.string("id").orEmpty()
                    FilterChip(
                        selected = selectedClassId == cid,
                        onClick = { selectedClassId = cid; refresh++ },
                        label = { Text("Grade ${c.nonBlank("grade") ?: ""} ${c.nonBlank("section") ?: ""}") },
                    )
                }
            }
        }
        if (loading) item { InlineLoading() }
        else if (error != null) item { ErrorState(error!!) { refresh++ } }
        else if (exams.isEmpty()) item { EmptyState("No assessments found", if (kind == "OFFICIAL") "Official exam entry is open to class teachers." else "Create a subject test to record marks.") }
        else {
            items(exams) { exam ->
                val eid = exam.string("id").orEmpty()
                Box(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    SurfaceCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(exam.nonBlank("name") ?: "Exam", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = brand.ink)
                                    Text("${exam.nonBlank("exam_type") ?: ""} · Max ${exam.nonBlank("max_score") ?: "100"}", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                }
                                StatusBadge(exam.nonBlank("status") ?: "OPEN")
                            }
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { rollExamTarget = exam },
                                    colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                                    shape = RoundedCornerShape(10.dp),
                                ) { Text("Roll-no marks entry") }
                                OutlinedButton(onClick = { bulkExamTarget = exam }, shape = RoundedCornerShape(10.dp)) {
                                    Text("Upload CSV")
                                }
                                OutlinedButton(onClick = { nav.navigate("intelligence") }, shape = RoundedCornerShape(10.dp)) {
                                    Text("View sheet")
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
fun RollMarksDialog(
    container: AppContainer,
    exam: JsonObject,
    onDismiss: () -> Unit,
    onDone: () -> Unit,
) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val examId = exam.string("id").orEmpty()
    var rows by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var scoreText by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(examId) {
        loading = true
        try {
            val res = container.repo.marksEntrySheet(examId)
            rows = res.objects("students").ifEmpty { res.objects("data") }
        } catch (t: Throwable) {
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val current = rows.getOrNull(index)
    LaunchedEffect(index, rows) {
        scoreText = current?.double("score")?.toString().orEmpty()
        remarks = current?.nonBlank("remarks").orEmpty()
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Roll-number entry · ${exam.nonBlank("name") ?: "Exam"}") },
        text = {
            if (loading) InlineLoading()
            else if (current == null) Text("No students in exam roster.")
            else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Student ${index + 1} of ${rows.size}", style = MaterialTheme.typography.labelSmall, color = brand.muted)
                    Text(
                        "${current.nonBlank("roll_number")?.let { "Roll #$it · " } ?: ""}${listOfNotNull(current.nonBlank("first_name"), current.nonBlank("last_name")).joinToString(" ")}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { scoreText = it },
                        label = { Text("Score (Max ${exam.nonBlank("max_score") ?: "100"})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LabeledField("Remarks (optional)", remarks, { remarks = it })
                    error?.let { Text(it, color = brand.dangerInk, style = MaterialTheme.typography.bodySmall) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(enabled = index > 0 && !saving, onClick = { index-- }) { Text("<- Previous") }
                        TextButton(enabled = index < rows.lastIndex && !saving, onClick = { index++ }) { Text("Skip ->") }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cur = current ?: return@Button
                    val scoreNum = scoreText.toDoubleOrNull()
                    if (scoreNum == null) {
                        error = "Enter a numeric score."
                        return@Button
                    }
                    scope.launch {
                        saving = true; error = null
                        try {
                            container.repo.marksEntrySingle(buildJsonObject {
                                put("exam_id", examId)
                                put("student_id", cur.string("student_id") ?: cur.string("id"))
                                cur.nonBlank("subject_id")?.let { put("subject_id", it) }
                                put("score", scoreNum)
                                if (remarks.isNotBlank()) put("remarks", remarks.trim())
                            })
                            if (index < rows.lastIndex) index++ else onDone()
                        } catch (t: Throwable) {
                            error = t.friendlyMessage()
                        } finally { saving = false }
                    }
                },
                enabled = !saving && current != null,
                colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
            ) { Text(if (index < rows.lastIndex) "Save & Next" else "Save & Finish") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Close") } },
    )
}

@Composable
fun BulkMarksDialog(
    container: AppContainer,
    exam: JsonObject,
    onDismiss: () -> Unit,
    onDone: () -> Unit,
) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val examId = exam.string("id").orEmpty()
    var csvText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val (bytes, _, _) = container.files.readUri(uri, 5L * 1024L * 1024L)
                    csvText = String(bytes, Charsets.UTF_8)
                    message = "CSV loaded (${csvText.lines().size} lines)."
                }.onFailure { error = it.friendlyMessage() }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("CSV marks import · ${exam.nonBlank("name") ?: "Exam"}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true; error = null
                            try {
                                val res = container.repo.marksEntrySheet(examId)
                                val rows = res.objects("students").ifEmpty { res.objects("data") }
                                val csv = FileStore.toCsv(
                                    headers = listOf("student_code", "roll_number", "student_name", "score", "remarks"),
                                    rows = rows.map {
                                        listOf(
                                            it.nonBlank("student_code") ?: "",
                                            it.nonBlank("roll_number") ?: "",
                                            "${it.nonBlank("first_name").orEmpty()} ${it.nonBlank("last_name").orEmpty()}".trim(),
                                            it.double("score")?.toString() ?: "",
                                            it.nonBlank("remarks") ?: "",
                                        )
                                    },
                                )
                                container.files.saveTextAndShare(csv, "marks-template-$examId.csv")
                                message = "CSV template exported & ready to fill."
                            } catch (t: Throwable) {
                                error = t.friendlyMessage()
                            } finally { busy = false }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download pre-filled CSV template")
                }

                OutlinedButton(
                    onClick = { picker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*")) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Choose filled CSV file")
                }

                message?.let { Text(it, color = brand.successInk, style = MaterialTheme.typography.bodySmall) }
                error?.let { Text(it, color = brand.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        busy = true; error = null
                        try {
                            container.repo.marksBulkUpload(buildJsonObject {
                                put("exam_id", examId)
                                put("csv", csvText)
                            })
                            onDone()
                        } catch (t: Throwable) {
                            error = t.friendlyMessage()
                        } finally { busy = false }
                    }
                },
                enabled = !busy && csvText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
            ) { Text("Upload marks") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}

@Composable
private fun DesignateClassTeacherDialog(
    container: AppContainer,
    classroom: JsonObject,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val cid = classroom.string("id").orEmpty()
    var teachers by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedId by remember { mutableStateOf(classroom.nonBlank("class_teacher_id").orEmpty()) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(cid) {
        teachers = runCatching { container.repo.classTeachersLookup(cid).objects("data") }
            .getOrElse { container.repo.lookup("teachers") }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Designate Class Teacher") },
        text = {
            Column(Modifier.height(260.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                teachers.forEach { t ->
                    val tid = t.string("id").orEmpty()
                    FilterChip(
                        selected = selectedId == tid,
                        onClick = { selectedId = tid },
                        label = { Text(t.nonBlank("full_name") ?: t.nonBlank("email") ?: "Teacher") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        runCatching {
                            container.repo.update("classes", cid, buildJsonObject { put("class_teacher_id", selectedId) })
                            onSaved()
                        }
                        busy = false
                    }
                },
                enabled = !busy && selectedId.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddClassSubjectDialog(
    container: AppContainer,
    classroom: JsonObject,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val cid = classroom.string("id").orEmpty()
    var subjects by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var teachers by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedSubjectId by remember { mutableStateOf("") }
    var newCode by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var selectedTeacherId by remember { mutableStateOf("") }
    var startsOn by remember { mutableStateOf(LocalDate.now().toString()) }
    var showStartsPicker by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(cid) {
        subjects = runCatching { container.repo.classSubjectChoices(cid).objects("data") }.getOrElse { container.repo.subjects() }
        teachers = runCatching { container.repo.assignableTeachers().objects("data") }.getOrElse { container.repo.lookup("teachers") }
        selectedTeacherId = teachers.firstOrNull()?.string("id").orEmpty()
    }

    if (showStartsPicker) {
        ShowDatePickerDialog(startsOn, { showStartsPicker = false }) { startsOn = it }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Subject & Teacher") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select existing subject", style = MaterialTheme.typography.labelSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { s ->
                        val sid = s.string("id").orEmpty()
                        FilterChip(selected = selectedSubjectId == sid, onClick = { selectedSubjectId = if (selectedSubjectId == sid) "" else sid }, label = { Text(s.nonBlank("name") ?: "Subject") })
                    }
                }
                if (selectedSubjectId.isBlank()) {
                    Text("Or create subject:", style = MaterialTheme.typography.labelSmall)
                    LabeledField("Subject code", newCode, { newCode = it; error = null })
                    LabeledField("Subject name", newName, { newName = it; error = null })
                }
                Text("Assign teacher", style = MaterialTheme.typography.labelSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    teachers.forEach { t ->
                        val tid = t.string("id").orEmpty()
                        FilterChip(selected = selectedTeacherId == tid, onClick = { selectedTeacherId = tid; error = null }, label = { Text(t.nonBlank("full_name") ?: "Teacher") })
                    }
                }
                OutlinedButton(onClick = { showStartsPicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Effective from: ${formatDate(startsOn)}")
                }
                error?.let { Text(it, color = MaterialTheme.brand.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        runCatching {
                            container.repo.addClassSubject(cid, buildJsonObject {
                                if (selectedSubjectId.isNotBlank()) {
                                    put("subject_id", selectedSubjectId)
                                } else {
                                    put(
                                        "subject",
                                        buildJsonObject {
                                            put("code", newCode.trim())
                                            put("name", newName.trim())
                                        },
                                    )
                                }
                                put("teacher_id", selectedTeacherId)
                                put("starts_on", startsOn)
                            })
                        }.onSuccess { onSaved(cid) }
                            .onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                enabled = !busy && selectedTeacherId.isNotBlank() && startsOn.isNotBlank() && (selectedSubjectId.isNotBlank() || (newCode.isNotBlank() && newName.isNotBlank())),
            ) { Text("Assign") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun QuickCreateSessionDialog(container: AppContainer, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var startsOn by remember { mutableStateOf("") }
    var endsOn by remember { mutableStateOf("") }
    var showStart by remember { mutableStateOf(false) }
    var showEnd by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    if (showStart) ShowDatePickerDialog(startsOn, { showStart = false }) { startsOn = it }
    if (showEnd) ShowDatePickerDialog(endsOn, { showEnd = false }) { endsOn = it }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New academic session") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Session name (e.g. 2026-27)", name, { name = it; error = null })
                OutlinedButton(onClick = { showStart = true }, modifier = Modifier.fillMaxWidth()) { Text(startsOn.ifBlank { "Starts on (date)" }) }
                OutlinedButton(onClick = { showEnd = true }, modifier = Modifier.fillMaxWidth()) { Text(endsOn.ifBlank { "Ends on (date)" }) }
                error?.let { Text(it, color = MaterialTheme.brand.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        runCatching {
                            container.repo.create("academic_sessions", buildJsonObject {
                                put("name", name.trim())
                                put("starts_on", startsOn)
                                put("ends_on", endsOn)
                            })
                        }.onSuccess { onSaved() }
                            .onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                enabled = !busy && name.isNotBlank() && startsOn.isNotBlank() && endsOn.isNotBlank(),
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun QuickCreateClassDialog(container: AppContainer, sessionId: String, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    var grade by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }
    var teachers by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var teacherId by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        teachers = runCatching { container.repo.assignableTeachers().objects("data") }
            .getOrElse { runCatching { container.repo.lookup("teachers") }.getOrDefault(emptyList()) }
        if (teacherId.isBlank()) teacherId = teachers.firstOrNull()?.string("id").orEmpty()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New class section") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Grade (e.g. 10)", grade, { grade = it; error = null })
                LabeledField("Section (e.g. A)", section, { section = it; error = null })
                SelectField(
                    label = "Class Teacher",
                    value = teacherId,
                    options = teachers.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                    labels = teachers.associate { (it.string("id") ?: "") to (it.nonBlank("full_name") ?: "Teacher") },
                    onChange = { teacherId = it; error = null },
                )
                error?.let { Text(it, color = MaterialTheme.brand.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        runCatching {
                            container.repo.create("classes", buildJsonObject {
                                if (sessionId.isNotBlank()) put("academic_session_id", sessionId)
                                put("grade", grade.trim())
                                put("section", section.trim())
                                put("class_teacher_id", teacherId)
                            })
                        }.onSuccess { onSaved() }
                            .onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                enabled = !busy && sessionId.isNotBlank() && grade.isNotBlank() && section.isNotBlank() && teacherId.isNotBlank(),
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
