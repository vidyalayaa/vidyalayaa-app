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
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.pretty
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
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

    // Wizard states
    var preparedSessionId by remember { mutableStateOf<String?>(null) }
    var newSessionName by remember { mutableStateOf("") }
    var newStart by remember { mutableStateOf("") }
    var newEnd by remember { mutableStateOf("") }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var copyTeaching by remember { mutableStateOf(true) }
    var copyTimetable by remember { mutableStateOf(true) }
    var copyFees by remember { mutableStateOf(true) }
    var rollMode by remember { mutableStateOf("KEEP") }
    var generateFees by remember { mutableStateOf(false) }
    var previewResult by remember { mutableStateOf<JsonObject?>(null) }
    var confirmText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    if (showStartPicker) {
        ShowDatePickerDialog(newStart, { showStartPicker = false }) { newStart = it }
    }
    if (showEndPicker) {
        ShowDatePickerDialog(newEnd, { showEndPicker = false }) { newEnd = it }
    }

    LaunchedEffect(Unit) {
        loading = true
        try {
            workspace = container.repo.promotionWorkspace()
        } catch (t: Throwable) {
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    LazyColumn(Modifier.fillMaxSize().background(brand.canvas)) {
        item {
            PageHeading(
                eyebrow = "ACADEMIC YEARS",
                title = "Year promotion & archive",
                subtitle = "Roll forward classes cleanly or inspect archived past academic years",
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
            item { ErrorState(error!!) }
        } else if (activeTab == "promote") {
            val currentSession = workspace?.obj("current_session")
            val futureSessions = workspace?.objects("future_sessions").orEmpty()
            item {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SurfaceCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("CURRENT SESSION", style = MaterialTheme.typography.labelSmall, color = brand.muted, fontWeight = FontWeight.Bold)
                            Text(currentSession?.nonBlank("name") ?: "No active session", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${formatDate(currentSession?.nonBlank("starts_on"))} – ${formatDate(currentSession?.nonBlank("ends_on"))}", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                        }
                    }

                    SurfaceCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("STEP 1 · PREPARE NEXT YEAR", style = MaterialTheme.typography.labelSmall, color = brand.accentInk, fontWeight = FontWeight.Bold)
                            if (futureSessions.isNotEmpty()) {
                                Text("Or pick prepared session:", style = MaterialTheme.typography.labelSmall, color = brand.muted)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    futureSessions.forEach { fs ->
                                        val fid = fs.string("id").orEmpty()
                                        FilterChip(selected = preparedSessionId == fid, onClick = { preparedSessionId = fid }, label = { Text(fs.nonBlank("name") ?: "Future") })
                                    }
                                }
                            }
                            LabeledField("New session name (e.g. 2027-28)", newSessionName, { newSessionName = it })
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { showStartPicker = true }, modifier = Modifier.weight(1f)) { Text(newStart.ifBlank { "Starts on" }) }
                                OutlinedButton(onClick = { showEndPicker = true }, modifier = Modifier.weight(1f)) { Text(newEnd.ifBlank { "Ends on" }) }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Copy teaching assignments", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = copyTeaching, onCheckedChange = { copyTeaching = it })
                            }
                            if (me.featureOn("timetable")) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Copy timetable entries", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = copyTimetable, onCheckedChange = { copyTimetable = it })
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Copy class fee structures", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = copyFees, onCheckedChange = { copyFees = it })
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        busy = true; error = null
                                        try {
                                            val res = container.repo.promotionPrepare(buildJsonObject {
                                                preparedSessionId?.let { put("target_session_id", it) }
                                                if (newSessionName.isNotBlank()) put("name", newSessionName.trim())
                                                if (newStart.isNotBlank()) put("starts_on", newStart)
                                                if (newEnd.isNotBlank()) put("ends_on", newEnd)
                                                put("copy_teaching", copyTeaching)
                                                put("copy_timetable", copyTimetable && me.featureOn("timetable"))
                                                put("copy_fees", copyFees)
                                            })
                                            preparedSessionId = res.obj("target_session")?.string("id") ?: res.string("target_session_id") ?: preparedSessionId
                                            feedback = "Next year workspace prepared."
                                        } catch (t: Throwable) {
                                            error = t.friendlyMessage()
                                        } finally { busy = false }
                                    }
                                },
                                enabled = !busy,
                                colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Prepare session") }
                        }
                    }

                    if (preparedSessionId != null) {
                        SurfaceCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("STEP 2 · PREVIEW ROLLOVER", style = MaterialTheme.typography.labelSmall, color = brand.accentInk, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = rollMode == "KEEP", onClick = { rollMode = "KEEP" }, label = { Text("Keep roll #") })
                                    FilterChip(selected = rollMode == "RENUMBER", onClick = { rollMode = "RENUMBER" }, label = { Text("Renumber") })
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Generate fee assessments", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = generateFees, onCheckedChange = { generateFees = it })
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            busy = true; error = null
                                            try {
                                                previewResult = container.repo.promotionPreview(buildJsonObject {
                                                    put("target_session_id", preparedSessionId)
                                                    put("roll_numbers", rollMode)
                                                    put("generate_fees", generateFees)
                                                })
                                            } catch (t: Throwable) {
                                                error = t.friendlyMessage()
                                            } finally { busy = false }
                                        }
                                    },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text("Run promotion preview") }

                                previewResult?.let { prev ->
                                    val blockers = prev.strings("blockers")
                                    val warnings = prev.strings("warnings")
                                    blockers.forEach { b ->
                                        Text("Blocker: $b", color = brand.dangerInk, style = MaterialTheme.typography.bodySmall)
                                    }
                                    warnings.forEach { w ->
                                        Text("Warning: $w", color = brand.warningInk, style = MaterialTheme.typography.bodySmall)
                                    }
                                    val counts = prev.obj("counts")
                                    if (counts != null) {
                                        Text(
                                            "Students to promote: ${counts.int("promoted") ?: 0} · Repeat: ${counts.int("repeated") ?: 0} · Graduated: ${counts.int("graduated") ?: 0}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = brand.ink,
                                        )
                                    }
                                    val token = prev.string("token").orEmpty()
                                    if (blockers.isEmpty() && token.isNotBlank()) {
                                        LabeledField("Type ACTIVATE to confirm", confirmText, { confirmText = it })
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    busy = true; error = null
                                                    try {
                                                        container.repo.promotionActivate(buildJsonObject {
                                                            put("target_session_id", preparedSessionId)
                                                            put("token", token)
                                                        })
                                                        feedback = "New academic year activated!"
                                                        previewResult = null
                                                        confirmText = ""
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
            val pastSessions = workspace?.objects("past_sessions").orEmpty().ifEmpty { workspace?.objects("sessions").orEmpty() }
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
                    SurfaceCard(onClick = { if (sid.isNotBlank()) nav.navigate("resource-detail/students/$sid") }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PersonAvatar(container, "student", sid, fullName, st.nonBlank("photo_revision"), size = 40.dp)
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
                        TextButton(onClick = { nav.navigate("resource-detail/exams/new") }) { Text("+ New test") }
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
                                OutlinedButton(onClick = { nav.navigate("results") }, shape = RoundedCornerShape(10.dp)) {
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
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(cid) {
        subjects = runCatching { container.repo.classSubjectChoices(cid).objects("data") }.getOrElse { container.repo.subjects() }
        teachers = runCatching { container.repo.assignableTeachers().objects("data") }.getOrElse { container.repo.lookup("teachers") }
        selectedTeacherId = teachers.firstOrNull()?.string("id").orEmpty()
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
                        FilterChip(selected = selectedSubjectId == sid, onClick = { selectedSubjectId = sid }, label = { Text(s.nonBlank("name") ?: "Subject") })
                    }
                }
                Text("Or create subject:", style = MaterialTheme.typography.labelSmall)
                LabeledField("Subject code", newCode, { newCode = it })
                LabeledField("Subject name", newName, { newName = it })
                Text("Assign teacher", style = MaterialTheme.typography.labelSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    teachers.forEach { t ->
                        val tid = t.string("id").orEmpty()
                        FilterChip(selected = selectedTeacherId == tid, onClick = { selectedTeacherId = tid }, label = { Text(t.nonBlank("full_name") ?: "Teacher") })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        runCatching {
                            container.repo.addClassSubject(cid, buildJsonObject {
                                if (selectedSubjectId.isNotBlank()) put("subject_id", selectedSubjectId)
                                else {
                                    put("code", newCode.trim())
                                    put("name", newName.trim())
                                }
                                put("teacher_id", selectedTeacherId)
                            })
                            onSaved(cid)
                        }
                        busy = false
                    }
                },
                enabled = !busy && selectedTeacherId.isNotBlank() && (selectedSubjectId.isNotBlank() || (newCode.isNotBlank() && newName.isNotBlank())),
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
    if (showStart) ShowDatePickerDialog(startsOn, { showStart = false }) { startsOn = it }
    if (showEnd) ShowDatePickerDialog(endsOn, { showEnd = false }) { endsOn = it }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New academic session") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Session name (e.g. 2026-27)", name, { name = it })
                OutlinedButton(onClick = { showStart = true }, modifier = Modifier.fillMaxWidth()) { Text(startsOn.ifBlank { "Starts on (date)" }) }
                OutlinedButton(onClick = { showEnd = true }, modifier = Modifier.fillMaxWidth()) { Text(endsOn.ifBlank { "Ends on (date)" }) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        runCatching {
                            container.repo.create("academic_sessions", buildJsonObject {
                                put("name", name.trim())
                                put("starts_on", startsOn)
                                put("ends_on", endsOn)
                            })
                            onSaved()
                        }
                    }
                },
                enabled = name.isNotBlank() && startsOn.isNotBlank() && endsOn.isNotBlank(),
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New class section") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Grade (e.g. 10)", grade, { grade = it })
                LabeledField("Section (e.g. A)", section, { section = it })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        runCatching {
                            container.repo.create("classes", buildJsonObject {
                                if (sessionId.isNotBlank()) put("academic_session_id", sessionId)
                                put("grade", grade.trim())
                                put("section", section.trim())
                            })
                            onSaved()
                        }
                    }
                },
                enabled = grade.isNotBlank() && section.isNotBlank(),
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
