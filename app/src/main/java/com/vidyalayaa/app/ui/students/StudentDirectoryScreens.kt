package com.vidyalayaa.app.ui.students

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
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
import com.vidyalayaa.app.nfc.NfcBus
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InfoRow
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.PersonAvatar
import com.vidyalayaa.app.ui.components.PhotoEditorDialog
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.ShowDatePickerDialog
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatMoney
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.todayIso
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

private val STUDENT_CSV_HEADERS = listOf(
    "student_code", "first_name", "last_name", "email", "date_of_birth", "gender",
    "status", "class_grade", "class_section", "roll_number", "starts_on",
    "parent_full_name", "parent_email", "parent_phone", "relationship",
)

@Composable
fun StudentDirectoryScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val role = me.school?.role ?: me.role
    val isAdmin = role == "school_admin"
    val canEdit = isAdmin && me.can("students.write")
    val canAdmit = canEdit && me.can("parents.write")

    var search by remember { mutableStateOf("") }
    var sessionId by remember { mutableStateOf("") }
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var unassignedCount by remember { mutableIntStateOf(0) }
    var expandedKeys by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    var profileStudentId by remember { mutableStateOf<String?>(null) }
    var admitPresetClass by remember { mutableStateOf<String?>(null) }
    var showImportCsv by remember { mutableStateOf(false) }
    var showImportPhotos by remember { mutableStateOf(false) }

    LaunchedEffect(search, refresh) {
        if (search.isNotBlank()) delay(250)
        loading = true
        error = null
        try {
            val allClasses = mutableListOf<JsonObject>()
            var page = 1
            var unassigned = 0
            while (true) {
                val res = container.api.get(
                    "/student-directory/classes",
                    mapOf(
                        "page" to page.toString(),
                        "page_size" to com.vidyalayaa.app.data.repo.SchoolRepository.MAX_PAGE_SIZE.toString(),
                        "search" to search.trim(),
                    ),
                ).jsonObject
                if (page == 1) unassigned = res.int("unassigned_count") ?: 0
                val data = res.objects("data")
                allClasses.addAll(data)
                val total = res.int("total") ?: data.size
                if (data.isEmpty() || allClasses.size >= total) break
                page++
            }
            classes = allClasses
            unassignedCount = unassigned
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val sessions = classes.associate { (it.string("academic_session_id") ?: "") to (it.nonBlank("session_name") ?: "Session") }
    val grouped = classes.filter { sessionId.isBlank() || it.string("academic_session_id") == sessionId }
        .filter { search.isBlank() || (it.int("student_count") ?: 0) > 0 }
        .groupBy { "${it.string("academic_session_id") ?: ""}:${it.nonBlank("grade") ?: ""}" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canAdmit) {
                ExtendedFloatingActionButton(
                    onClick = { admitPresetClass = "" },
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add student") },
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
                title = "Students",
                subtitle = "Every learner, with their class and family connected.",
            )
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isAdmin) {
                        OutlinedButton(
                            enabled = !busy,
                            onClick = {
                                busy = true
                                scope.launch {
                                    runCatching {
                                        val (bytes, _) = container.repo.exportStudentsCsvText()
                                        container.files.saveTextAndShare(bytes.toString(Charsets.UTF_8), "vidyalayaa-students.csv", "text/csv")
                                        notice = "Exported vidyalayaa-students.csv."
                                    }.onFailure { error = it.friendlyMessage() }
                                    busy = false
                                }
                            },
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export CSV")
                        }
                    }
                    if (canEdit) {
                        OutlinedButton(onClick = { showImportPhotos = true }) { Text("Import photo ZIP") }
                    }
                    if (canAdmit) {
                        OutlinedButton(onClick = { showImportCsv = true }) { Text("Import CSV / Excel") }
                    }
                }

                SurfaceCard {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Find a student (name, code or email)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (sessions.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        SelectField(
                            label = "Academic session",
                            value = sessionId,
                            options = listOf("") + sessions.keys,
                            labels = mapOf("" to "All sessions") + sessions,
                            onChange = { sessionId = it },
                        )
                    }
                }

                notice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }

                when {
                    loading -> InlineLoading()
                    error != null -> ErrorState(error!!, offline) { refresh++ }
                    grouped.isEmpty() && unassignedCount == 0 -> EmptyState(
                        if (search.isNotBlank()) "No students match your search" else "No classes yet",
                        "Class enrollments appear here once created in Academics.",
                    )
                    else -> {
                        grouped.entries.forEach { (key, sections) ->
                            val first = sections.first()
                            val isOpen = expandedKeys[key] == true
                            val totalCount = sections.sumOf { it.int("student_count") ?: 0 }
                            SurfaceCard(
                                onClick = { expandedKeys = expandedKeys + (key to !isOpen) },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Class ${first.nonBlank("grade") ?: ""}", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${first.nonBlank("session_name") ?: ""} · ${sections.size} section(s) · $totalCount students",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.muted,
                                        )
                                    }
                                    Icon(
                                        if (isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                    )
                                }
                            }
                            if (isOpen) {
                                sections.forEach { sec ->
                                    SectionRosterBlock(
                                        container = container,
                                        classroom = sec,
                                        search = search.trim(),
                                        canAdmit = canAdmit,
                                        onAddInSection = { admitPresetClass = sec.string("id") },
                                        onSelectStudent = { profileStudentId = it },
                                    )
                                }
                            }
                        }

                        if (sessionId.isBlank() && unassignedCount > 0) {
                            val uOpen = expandedKeys["unassigned"] == true
                            SurfaceCard(onClick = { expandedKeys = expandedKeys + ("unassigned" to !uOpen) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Not currently enrolled", style = MaterialTheme.typography.titleMedium)
                                        Text("$unassignedCount students · Scheduled or former enrollments", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                    }
                                    Icon(if (uOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
                                }
                            }
                            if (uOpen) {
                                SectionRosterBlock(
                                    container = container,
                                    classroom = null,
                                    search = search.trim(),
                                    canAdmit = false,
                                    onAddInSection = {},
                                    onSelectStudent = { profileStudentId = it },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    profileStudentId?.let { sid ->
        StudentProfileDialog(
            container = container,
            me = me,
            studentId = sid,
            onDismiss = { profileStudentId = null },
            onUpdated = { refresh++ },
        )
    }

    admitPresetClass?.let { preset ->
        StudentAdmissionDialog(
            container = container,
            presetClassId = preset,
            onDismiss = { admitPresetClass = null },
            onAdmitted = { newSid ->
                admitPresetClass = null
                notice = "Student and family admitted."
                profileStudentId = newSid
                refresh++
            },
        )
    }

    if (showImportCsv) {
        RecordImportDialog(
            container = container,
            resource = "students",
            onDismiss = { showImportCsv = false },
            onImported = { msg -> showImportCsv = false; notice = msg; refresh++ },
        )
    }

    if (showImportPhotos) {
        PhotoImportDialog(
            container = container,
            kind = "student",
            onDismiss = { showImportPhotos = false },
            onDone = { msg -> showImportPhotos = false; notice = msg; refresh++ },
        )
    }
}

@Composable
private fun SectionRosterBlock(
    container: AppContainer,
    classroom: JsonObject?,
    search: String,
    canAdmit: Boolean,
    onAddInSection: () -> Unit,
    onSelectStudent: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    var students by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var total by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(classroom, search, page) {
        loading = true
        runCatching {
            val q = buildMap {
                if (classroom != null) put("class_id", classroom.string("id").orEmpty())
                else put("unassigned", "1")
                if (search.isNotBlank()) put("search", search)
                put("page", page.toString())
            }
            container.repo.directoryStudents(q)
        }.onSuccess { res ->
            students = res.objects("data")
            total = res.int("total") ?: students.size
        }
        loading = false
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceMuted,
        border = BorderStroke(1.dp, palette.line),
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (classroom != null) "Section ${classroom.nonBlank("section") ?: ""} · $total students"
                    else "Unassigned · $total students",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                if (canAdmit) {
                    TextButton(onClick = onAddInSection) { Text("+ Add") }
                }
            }
            if (loading) {
                InlineLoading()
            } else if (students.isEmpty()) {
                Text("No students in this group.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
            } else {
                students.forEach { st ->
                    val sid = st.string("id").orEmpty()
                    val fullName = listOfNotNull(st.nonBlank("first_name"), st.nonBlank("last_name")).joinToString(" ").ifBlank { "Student" }
                    SurfaceCard(onClick = { if (sid.isNotBlank()) onSelectStudent(sid) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PersonAvatar(
                                container = container,
                                kind = "student",
                                personId = sid,
                                name = fullName,
                                revision = st.nonBlank("profile_photo_id"),
                                size = 40.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(fullName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    listOfNotNull(
                                        st.nonBlank("student_code"),
                                        st.nonBlank("roll_number")?.let { "Roll #$it" },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted,
                                )
                            }
                            StatusBadge(st.nonBlank("status") ?: "ACTIVE", positive = st.nonBlank("status") == "ACTIVE")
                        }
                    }
                }
                if (total > 25) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(enabled = page > 1, onClick = { page-- }) { Text("Previous") }
                        Text("Page $page", style = MaterialTheme.typography.labelSmall)
                        TextButton(enabled = page * 25 < total, onClick = { page++ }) { Text("Next") }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentProfileDialog(
    container: AppContainer,
    me: Me,
    studentId: String,
    onDismiss: () -> Unit,
    onUpdated: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val canManageProfile = me.school?.role == "school_admin" && me.can("students.write")
    val canManageCards = me.can("cards.manage")
    val canManageAttendance = me.can("attendance.manual_write")

    var data by remember { mutableStateOf<JsonObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf("overview") } // overview | attendance | academics | fees | card
    var refresh by remember { mutableIntStateOf(0) }
    var showPhotoEditor by remember { mutableStateOf(false) }
    var showEditContact by remember { mutableStateOf(false) }
    var showIssueCard by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(studentId, refresh) {
        loading = true
        error = null
        try {
            data = container.api.get("/students/$studentId/overview").jsonObject
        } catch (e: Throwable) {
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val student = data?.obj("student")
    val enrollment = data?.obj("enrollment")
    val card = data?.obj("card")
    val parents = data?.objects("parents").orEmpty()
    val attendance = data?.obj("attendance")
    val marks = data?.objects("marks").orEmpty()
    val fees = data?.obj("fees")
    val fullName = listOfNotNull(student?.nonBlank("first_name"), student?.nonBlank("last_name")).joinToString(" ").ifBlank { "Student Profile" }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text(fullName) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    loading -> InlineLoading()
                    error != null -> ErrorState(error!!, false) { refresh++ }
                    student == null -> EmptyState("Student profile unavailable")
                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PersonAvatar(
                                container = container,
                                kind = "student",
                                personId = studentId,
                                name = fullName,
                                revision = student.nonBlank("profile_photo_id"),
                                size = 56.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(student.nonBlank("student_code").orEmpty(), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    enrollment?.let { "Class ${it.nonBlank("grade") ?: ""}-${it.nonBlank("section") ?: ""} · Roll #${it.nonBlank("roll_number") ?: "—"}" }
                                        ?: "No active enrollment",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted,
                                )
                            }
                            StatusBadge(student.nonBlank("status") ?: "ACTIVE", positive = student.nonBlank("status") == "ACTIVE")
                        }
                        if (canManageProfile) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { showPhotoEditor = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Photo")
                                }
                                OutlinedButton(onClick = { showEditContact = true }, modifier = Modifier.weight(1f)) { Text("Contact") }
                            }
                        }
                        notice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }

                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("overview" to "Overview", "attendance" to "Attendance", "academics" to "Marks", "fees" to "Fees", "card" to "NFC Card").forEach { (k, lbl) ->
                                FilterChip(
                                    selected = tab == k,
                                    onClick = { tab = k },
                                    label = { Text(lbl) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                                )
                            }
                        }

                        when (tab) {
                            "attendance" -> {
                                val sum = attendance?.obj("summary")
                                val todayRow = attendance?.obj("today")
                                InfoRow("30-Day Attendance", "${sum?.double("percentage")?.toInt() ?: 0}% (${sum?.int("present") ?: 0}/${sum?.int("total") ?: 0})")
                                InfoRow("Today", todayRow?.nonBlank("attendance_status") ?: "Not marked")
                                if (canManageAttendance) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("PRESENT", "ABSENT", "LATE").forEach { st ->
                                            OutlinedButton(
                                                enabled = !busy,
                                                onClick = {
                                                    busy = true
                                                    scope.launch {
                                                        runCatching {
                                                            container.repo.manualAttendance(
                                                                buildJsonObject {
                                                                    put("student_id", studentId)
                                                                    put("date", todayIso())
                                                                    put("status", st)
                                                                    put("reason", "Profile quick mark")
                                                                },
                                                                classTeacherQuery = me.role.equals("teacher", ignoreCase = true),
                                                            )
                                                        }.onSuccess { notice = "Marked $st today."; refresh++ }
                                                            .onFailure { notice = it.friendlyMessage() }
                                                        busy = false
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                            ) { Text(st.pretty()) }
                                        }
                                    }
                                }
                            }
                            "academics" -> {
                                if (marks.isEmpty()) Text("No recorded marks.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                marks.forEach { m ->
                                    InfoRow("${m.nonBlank("subject_name") ?: ""} (${m.nonBlank("exam_name") ?: ""})", "${m.double("score") ?: 0.0} / ${m.double("max_score") ?: 0.0}")
                                }
                            }
                            "fees" -> {
                                val fSum = fees?.obj("summary")
                                InfoRow("Total Due", formatMoney(fSum?.double("total_due") ?: 0.0))
                                InfoRow("Paid", formatMoney(fSum?.double("total_paid") ?: 0.0))
                                InfoRow("Balance", formatMoney(fSum?.double("balance") ?: 0.0))
                                fees?.objects("records")?.forEach { r ->
                                    InfoRow(r.nonBlank("fee_type") ?: "Fee", "${formatMoney(r.double("amount_paid") ?: 0.0)} / ${formatMoney(r.double("amount_due") ?: 0.0)}")
                                }
                            }
                            "card" -> {
                                if (card == null) {
                                    Text("No NFC card assigned.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                } else {
                                    InfoRow("Card Serial / UID", card.nonBlank("card_serial") ?: card.nonBlank("card_uid") ?: "—")
                                    InfoRow("Status", card.nonBlank("status")?.pretty() ?: "—")
                                    InfoRow("Issued", formatDate(card.nonBlank("issued_at")))
                                    card.nonBlank("blocked_reason")?.let { InfoRow("Block reason", it) }
                                }
                                if (canManageCards) {
                                    OutlinedButton(onClick = { showIssueCard = true }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Filled.Radio, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (card != null) "Replace NFC card" else "Issue NFC card")
                                    }
                                }
                            }
                            else -> {
                                InfoRow("DOB", formatDate(student.nonBlank("date_of_birth")))
                                InfoRow("Gender", student.nonBlank("gender")?.pretty() ?: "—")
                                InfoRow("Email", student.nonBlank("email") ?: "—")
                                student.obj("contact")?.let { c ->
                                    InfoRow("Phone", c.nonBlank("contact_phone") ?: "—")
                                    InfoRow("Address", c.nonBlank("address") ?: "—")
                                }
                                HorizontalDivider(color = palette.line)
                                Text("Guardians (${parents.size})", style = MaterialTheme.typography.titleSmall)
                                parents.forEach { p ->
                                    Text(
                                        "${p.nonBlank("full_name") ?: "Guardian"} (${p.nonBlank("relationship")?.pretty() ?: ""}) · ${p.nonBlank("phone") ?: p.nonBlank("email") ?: ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )

    if (showPhotoEditor && student != null) {
        PhotoEditorDialog(
            container = container,
            kind = "student",
            personId = studentId,
            personName = fullName,
            hasPhoto = !student.nonBlank("profile_photo_id").isNullOrBlank(),
            currentPhotoId = student.nonBlank("profile_photo_id"),
            onDismiss = { showPhotoEditor = false },
            onSaved = { showPhotoEditor = false; refresh++; onUpdated() },
        )
    }

    if (showEditContact && student != null) {
        val contact = student.obj("contact")
        var phone by remember { mutableStateOf(contact?.nonBlank("contact_phone").orEmpty()) }
        var addr by remember { mutableStateOf(contact?.nonBlank("address").orEmpty()) }
        var saving by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!saving) showEditContact = false },
            containerColor = palette.surface,
            title = { Text("Edit contact details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledField("Contact number", phone, { phone = it })
                    LabeledField("Address", addr, { addr = it }, singleLine = false)
                }
            },
            confirmButton = {
                Button(
                    enabled = !saving,
                    onClick = {
                        saving = true
                        scope.launch {
                            runCatching {
                                container.api.patch(
                                    "/profiles/student/$studentId",
                                    buildJsonObject {
                                        if (phone.isNotBlank()) put("contact_phone", phone.trim())
                                        if (addr.isNotBlank()) put("address", addr.trim())
                                    },
                                )
                            }.onSuccess { showEditContact = false; refresh++; onUpdated() }
                            saving = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditContact = false }) { Text("Cancel") } },
        )
    }

    if (showIssueCard) {
        var uid by remember { mutableStateOf("") }
        var serial by remember { mutableStateOf("") }
        var cardBusy by remember { mutableStateOf(false) }
        var cardError by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(Unit) {
            NfcBus.lastTap.collect { tap ->
                val scanned = tap?.cardUid
                if (!scanned.isNullOrBlank()) {
                    uid = scanned
                    NfcBus.consume()
                }
            }
        }
        AlertDialog(
            onDismissRequest = { if (!cardBusy) showIssueCard = false },
            containerColor = palette.surface,
            title = { Text("Issue NFC card") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tap an NFC card to this phone or enter the hex card UID.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    LabeledField("Card UID (hex)", uid, { uid = it })
                    LabeledField("Card serial (optional)", serial, { serial = it })
                    cardError?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    enabled = !cardBusy && uid.isNotBlank(),
                    onClick = {
                        cardBusy = true
                        scope.launch {
                            runCatching {
                                container.repo.issueCard(
                                    buildJsonObject {
                                        put("student_id", studentId)
                                        put("card_uid", uid.trim())
                                        if (serial.isNotBlank()) put("card_serial", serial.trim())
                                    },
                                )
                            }.onSuccess { showIssueCard = false; notice = "NFC card issued."; refresh++; onUpdated() }
                                .onFailure { cardError = it.friendlyMessage() }
                            cardBusy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text(if (cardBusy) "Issuing…" else "Issue card") }
            },
            dismissButton = { TextButton(onClick = { showIssueCard = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun StudentAdmissionDialog(
    container: AppContainer,
    presetClassId: String,
    onDismiss: () -> Unit,
    onAdmitted: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var parents by remember { mutableStateOf<List<JsonObject>>(emptyList()) }

    var studentCode by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("NOT_SPECIFIED") }
    var classId by remember { mutableStateOf(presetClassId) }
    var rollNumber by remember { mutableStateOf("") }
    var startsOn by remember { mutableStateOf(todayIso()) }

    var guardianMode by remember { mutableStateOf("new") }
    var existingParentId by remember { mutableStateOf("") }
    var gName by remember { mutableStateOf("") }
    var gEmail by remember { mutableStateOf("") }
    var gPhone by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf("GUARDIAN") }
    var pickDateFor by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching {
            classes = container.repo.enrollmentClasses().objects("data")
            if (classId.isBlank()) classId = classes.firstOrNull()?.string("id").orEmpty()
            parents = container.repo.directoryParents().objects("data")
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Add student & family") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Student details", style = MaterialTheme.typography.titleSmall)
                LabeledField("Student code *", studentCode, { studentCode = it })
                LabeledField("First name *", firstName, { firstName = it })
                LabeledField("Last name", lastName, { lastName = it })
                LabeledField("Email (optional)", email, { email = it })
                OutlinedButton(onClick = { pickDateFor = "dob" }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (dob.isBlank()) "Date of birth (optional)" else "DOB: ${formatDate(dob)}")
                }
                SelectField("Gender", gender, listOf("NOT_SPECIFIED", "MALE", "FEMALE", "OTHER"), onChange = { gender = it })
                HorizontalDivider(color = palette.line)
                Text("Class & section", style = MaterialTheme.typography.titleSmall)
                SelectField(
                    label = "Class & section",
                    value = classId,
                    options = classes.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                    labels = classes.associate {
                        (it.string("id") ?: "") to "Class ${it.nonBlank("grade") ?: ""} · ${it.nonBlank("section") ?: ""} · ${it.nonBlank("session_name") ?: ""}"
                    },
                    onChange = { classId = it },
                )
                LabeledField("Roll number (optional)", rollNumber, { rollNumber = it })
                OutlinedButton(onClick = { pickDateFor = "starts" }, modifier = Modifier.fillMaxWidth()) {
                    Text("Enrollment starts: ${formatDate(startsOn)}")
                }
                HorizontalDivider(color = palette.line)
                Text("Parent / guardian", style = MaterialTheme.typography.titleSmall)
                SelectField(
                    label = "Parent details",
                    value = guardianMode,
                    options = listOf("new", "existing"),
                    labels = mapOf("new" to "Add new parent", "existing" to "Use existing parent"),
                    onChange = { guardianMode = it },
                )
                if (guardianMode == "existing") {
                    SelectField(
                        label = "Existing parent",
                        value = existingParentId,
                        options = listOf("") + parents.mapNotNull { it.string("id") },
                        labels = mapOf("" to "Select parent") + parents.associate {
                            (it.string("id") ?: "") to "${it.nonBlank("full_name") ?: ""} (${it.nonBlank("email") ?: it.nonBlank("phone") ?: ""})"
                        },
                        onChange = { existingParentId = it },
                    )
                } else {
                    LabeledField("Parent full name *", gName, { gName = it })
                    LabeledField("Parent email (optional)", gEmail, { gEmail = it })
                    LabeledField("Parent phone (optional)", gPhone, { gPhone = it })
                }
                SelectField("Relationship", relationship, listOf("MOTHER", "FATHER", "GUARDIAN", "OTHER"), onChange = { relationship = it })
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    if (studentCode.isBlank() || firstName.isBlank() || classId.isBlank()) {
                        error = "Student code, first name and class are required."
                        return@Button
                    }
                    if (guardianMode == "new" && gName.isBlank() || guardianMode == "existing" && existingParentId.isBlank()) {
                        error = "Provide parent details."
                        return@Button
                    }
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            val body = buildJsonObject {
                                put("student", buildJsonObject {
                                    put("student_code", studentCode.trim())
                                    put("first_name", firstName.trim())
                                    if (lastName.isNotBlank()) put("last_name", lastName.trim()) else put("last_name", JsonNull)
                                    if (email.isNotBlank()) put("email", email.trim()) else put("email", JsonNull)
                                    if (dob.isNotBlank()) put("date_of_birth", dob) else put("date_of_birth", JsonNull)
                                    put("gender", gender)
                                    put("status", "ACTIVE")
                                })
                                put("enrollment", buildJsonObject {
                                    put("class_id", classId)
                                    if (rollNumber.isNotBlank()) put("roll_number", rollNumber.trim()) else put("roll_number", JsonNull)
                                    put("starts_on", startsOn)
                                    put("ends_on", JsonNull)
                                })
                                put("guardians", buildJsonArray {
                                    add(buildJsonObject {
                                        if (guardianMode == "existing") {
                                            put("parent_id", existingParentId)
                                        } else {
                                            put("parent", buildJsonObject {
                                                put("full_name", gName.trim())
                                                if (gEmail.isNotBlank()) put("email", gEmail.trim()) else put("email", JsonNull)
                                                if (gPhone.isNotBlank()) put("phone", gPhone.trim()) else put("phone", JsonNull)
                                            })
                                        }
                                        put("relationship", relationship)
                                        put("is_primary_contact", true)
                                        put("can_receive_alerts", true)
                                    })
                                })
                            }
                            container.repo.admitStudent(body)
                        }.onSuccess { res ->
                            val sid = res.obj("student")?.string("id") ?: ""
                            onAdmitted(sid)
                        }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save student & family") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )

    pickDateFor?.let { target ->
        ShowDatePickerDialog(if (target == "dob") dob.ifBlank { todayIso() } else startsOn, { pickDateFor = null }) {
            if (target == "dob") dob = it else startsOn = it
            pickDateFor = null
        }
    }
}

@Composable
fun RecordImportDialog(
    container: AppContainer,
    resource: String,
    onDismiss: () -> Unit,
    onImported: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var csvText by remember { mutableStateOf("") }
    var validated by remember { mutableStateOf(false) }
    var validatedCount by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busy = true
                error = null
                runCatching {
                    val (bytes, name, _) = container.files.readUri(uri, 2L * 1024L * 1024L)
                    if (name.endsWith(".xlsx", ignoreCase = true) && resource in listOf("students", "teachers")) {
                        val kind = if (resource == "students") "student" else "staff"
                        val res = container.repo.uploadWorkbook(kind, bytes, name)
                        csvText = res.string("csv") ?: error("Could not extract rows from workbook.")
                    } else {
                        csvText = bytes.toString(Charsets.UTF_8)
                    }
                    validated = false
                }.onFailure { error = it.friendlyMessage() }
                busy = false
            }
        }
    }

    fun parseCsvObjects(): List<JsonObject> {
        val lines = csvText.trim().lines().filter { it.isNotBlank() }
        if (lines.size < 2) error("Paste or upload CSV rows with a header row first.")
        val headers = lines.first().split(",").map { it.trim().trim('"') }
        return lines.drop(1).map { line ->
            val vals = line.split(",").map { it.trim().trim('"') }
            buildJsonObject {
                headers.forEachIndexed { idx, h ->
                    val v = vals.getOrElse(idx) { "" }
                    put(h, v)
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Import ${resource.pretty()}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Upload a CSV or Excel (.xlsx) workbook, or paste CSV text. Validate before importing.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Choose .csv / .xlsx file")
                }
                OutlinedTextField(
                    value = csvText,
                    onValueChange = { csvText = it; validated = false },
                    label = { Text("CSV rows (header: ${STUDENT_CSV_HEADERS.take(5).joinToString(",")}…)") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (validated) {
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.accentSoft, modifier = Modifier.fillMaxWidth()) {
                        Text("$validatedCount record(s) validated. Ready to import.", modifier = Modifier.padding(10.dp), color = palette.accentInk, style = MaterialTheme.typography.bodySmall)
                    }
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && csvText.isNotBlank(),
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            val rows = parseCsvObjects()
                            val res = container.repo.bulkImportCsv(
                                resource,
                                buildJsonObject {
                                    put("rows", buildJsonArray { rows.forEach { add(it) } })
                                    put("validate_only", !validated)
                                },
                            )
                            if (!validated) {
                                validated = true
                                validatedCount = res.int("validated") ?: rows.size
                            } else {
                                val imported = res.int("imported") ?: rows.size
                                onImported("$imported record(s) imported.")
                            }
                        }.onFailure { error = it.friendlyMessage(); validated = false }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Working…" else if (validated) "Import records" else "Validate") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun PhotoImportDialog(
    container: AppContainer,
    kind: String,
    onDismiss: () -> Unit,
    onDone: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var archive by remember { mutableStateOf<Pair<ByteArray, String>?>(null) }
    var preview by remember { mutableStateOf<JsonObject?>(null) }
    var assignments by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val (bytes, name, _) = container.files.readUri(uri, 20L * 1024L * 1024L)
                    archive = bytes to name
                    preview = null
                    error = null
                }.onFailure { error = it.friendlyMessage() }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Import profile photos (ZIP)") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Name each image by student code, select the ZIP archive, and preview matches.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                OutlinedButton(
                    onClick = { zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed")) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(archive?.second ?: "Choose .zip archive")
                }
                preview?.let { pv ->
                    val photos = pv.objects("photos")
                    val cands = pv.objects("candidates").associateBy { it.string("id").orEmpty() }
                    Text("${photos.size} image(s) detected, ${assignments.size} matched.", style = MaterialTheme.typography.titleSmall)
                    photos.take(20).forEach { ph ->
                        val idx = ph.int("index") ?: 0
                        val pid = assignments[idx]
                        val personName = cands[pid]?.nonBlank("name") ?: "Unmatched"
                        InfoRow(ph.nonBlank("filename") ?: "#$idx", personName)
                    }
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && archive != null,
                onClick = {
                    val (bytes, fname) = archive ?: return@Button
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            if (preview == null) {
                                val pv = container.repo.previewPhotoImport(kind, bytes, fname)
                                val map = pv.objects("photos").mapNotNull { ph ->
                                    val idx = ph.int("index") ?: return@mapNotNull null
                                    val mid = ph.string("matched") ?: return@mapNotNull null
                                    idx to mid
                                }.toMap()
                                assignments = map
                                preview = pv
                            } else {
                                val cands = preview!!.objects("candidates").associateBy { it.string("id").orEmpty() }
                                val manifest = buildJsonObject {
                                    put("archive_hash", preview!!.string("archive_hash").orEmpty())
                                    put("assignments", buildJsonArray {
                                        assignments.forEach { (idx, pid) ->
                                            val cand = cands[pid]
                                            add(buildJsonObject {
                                                put("index", idx)
                                                put("person_id", pid)
                                                put("expected_photo_id", cand?.string("photo_id")?.let { JsonPrimitive(it) } ?: JsonNull)
                                                put("replace", !cand?.string("photo_id").isNullOrBlank())
                                            })
                                        }
                                    })
                                }.toString()
                                val res = container.repo.commitPhotoImport(kind, bytes, fname, manifest)
                                val saved = res.int("saved") ?: res.int("imported") ?: assignments.size
                                onDone("$saved profile photo(s) imported.")
                            }
                        }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Processing…" else if (preview == null) "Preview matches" else "Import photos") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}
