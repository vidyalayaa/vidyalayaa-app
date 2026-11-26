package com.vidyalayaa.app.ui.results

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.material3.AssistChip
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.array
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.double
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.files.FileStore
import com.vidyalayaa.app.ui.academics.BulkMarksDialog
import com.vidyalayaa.app.ui.academics.RollMarksDialog
import com.vidyalayaa.app.ui.components.BarChart
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InfoRow
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.LoadState
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.PersonAvatar
import com.vidyalayaa.app.ui.components.ProgressRow
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatNumber
import com.vidyalayaa.app.util.initials
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

private val AI_WEEKDAYS = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday",
)

private val AI_QUICK_QUESTIONS = listOf(
    "Why did my marks decrease?",
    "Which subject needs more attention?",
    "Am I improving academically?",
    "What should I study before my next examination?",
)

private fun resultStatusLabel(status: String?): String = when (status) {
    "NO_MARKS" -> "No marks recorded"
    "INCOMPLETE" -> "Incomplete"
    "RECORDED" -> "Recorded"
    "PASSED" -> "Passed"
    "FAILED" -> "Failed"
    else -> status ?: "—"
}

private fun positionLabel(position: JsonObject?): String {
    if (position == null) return "—"
    val rank = position.int("rank") ?: return "—"
    val tied = position.bool("tied") == true
    return if (tied) "$rank (tie)" else rank.toString()
}

private fun fmtNum(value: Double?, suffix: String = ""): String =
    if (value == null) "—" else "${formatNumber(value)}$suffix"

private suspend fun fetchAllPages(container: AppContainer, path: String): List<JsonObject> {
    val rows = mutableListOf<JsonObject>()
    var page = 1
    while (true) {
        val obj = container.api.get(path, mapOf("page_size" to "100", "page" to page.toString())).jsonObject
        val data = obj.objects("data")
        rows.addAll(data)
        val total = obj.int("total") ?: data.size
        if (data.isEmpty() || rows.size >= total) return rows
        page++
    }
}

private fun expandSubjectTokens(text: String, subjects: List<JsonObject>): String =
    Regex("\\[S(\\d+)]").replace(text) { m ->
        val idx = (m.groupValues[1].toIntOrNull() ?: 0) - 1
        subjects.getOrNull(idx)?.nonBlank("name") ?: m.value
    }

@Composable
fun ResultsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val palette = MaterialTheme.brand
    val role = me.school?.role ?: me.role
    if (role == "student" || role == "parent") {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            PageHeading("My results", "Review published examination results and plan your next steps.")
            Column(Modifier.padding(horizontal = 20.dp)) {
                AcademicStudentView(container = container, me = me)
            }
        }
        return
    }

    val canManageExams = me.can("assessments.write")
    val canRecordMarks = me.can("marks.write")
    val canConfigurePolicy = role == "school_admin" && me.can("school.manage")

    var view by remember { mutableStateOf("results") }
    var showPolicyDialog by remember { mutableStateOf(false) }

    var sessions by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loadingMeta by remember { mutableStateOf(true) }
    var metaError by remember { mutableStateOf<String?>(null) }
    var metaOffline by remember { mutableStateOf(false) }
    var refreshMeta by remember { mutableIntStateOf(0) }

    var sessionId by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var classId by remember { mutableStateOf("") }
    var examId by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }

    var exams by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var examsLoading by remember { mutableStateOf(false) }
    var examsError by remember { mutableStateOf<String?>(null) }
    var students by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var marksRows by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var marksLoading by remember { mutableStateOf(false) }
    var marksRefresh by remember { mutableIntStateOf(0) }

    var rollDialogExam by remember { mutableStateOf<JsonObject?>(null) }
    var bulkDialogExam by remember { mutableStateOf<JsonObject?>(null) }

    LaunchedEffect(refreshMeta) {
        loadingMeta = true
        metaError = null
        try {
            coroutineScope {
                val c = async { fetchAllPages(container, "/resources/classes") }
                val s = async { fetchAllPages(container, "/resources/academic_sessions") }
                classes = c.await()
                sessions = s.await()
            }
        } catch (e: Throwable) {
            metaOffline = e.isOffline()
            metaError = e.friendlyMessage()
        } finally {
            loadingMeta = false
        }
    }

    LaunchedEffect(classId, view) {
        if (view != "results" || classId.isBlank()) {
            exams = emptyList()
            return@LaunchedEffect
        }
        examsLoading = true
        examsError = null
        try {
            exams = fetchAllPages(container, "/resources/exams?class_id=$classId")
        } catch (e: Throwable) {
            examsError = e.friendlyMessage()
        } finally {
            examsLoading = false
        }
    }

    LaunchedEffect(examId, marksRefresh) {
        if (examId.isBlank()) {
            students = emptyList()
            marksRows = emptyList()
            return@LaunchedEffect
        }
        marksLoading = true
        runCatching {
            coroutineScope {
                val s = async {
                    container.api.get("/results/exams/$examId/students", mapOf("page_size" to "200"))
                        .jsonObject.objects("data")
                }
                val m = async {
                    container.api.get("/resources/marks", mapOf("exam_id" to examId, "page_size" to "200"))
                        .jsonObject.objects("data")
                }
                students = s.await()
                marksRows = m.await()
            }
        }
        marksLoading = false
    }

    val filteredClasses = classes.filter { sessionId.isBlank() || it.string("academic_session_id") == sessionId }
    val grades = filteredClasses.mapNotNull { it.nonBlank("grade") }.distinct().sortedWith { a, b ->
        val an = a.toIntOrNull()
        val bn = b.toIntOrNull()
        if (an != null && bn != null) an.compareTo(bn) else a.compareTo(b)
    }
    val classroom = classes.firstOrNull { it.string("id") == classId }
    val selectedExam = exams.firstOrNull { it.string("id") == examId }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        PageHeading(
            title = "Results",
            subtitle = "Review student marks and compare performance across your school.",
            action = {
                if (canConfigurePolicy) {
                    IconButton(onClick = { showPolicyDialog = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Grading policy")
                    }
                }
            },
        )
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = view == "results",
                    onClick = { view = "results" },
                    label = { Text("Student results") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent,
                        selectedLabelColor = palette.onAccent,
                    ),
                )
                FilterChip(
                    selected = view == "analytics",
                    onClick = { view = "analytics" },
                    label = { Text("Academic analytics") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent,
                        selectedLabelColor = palette.onAccent,
                    ),
                )
                OutlinedButton(onClick = { nav.navigate("intelligence") }) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Academic intelligence")
                }
                OutlinedButton(onClick = { nav.navigate("resource/exams") }) {
                    Text(if (canManageExams) "Manage examinations" else "View examinations")
                }
            }

            when {
                loadingMeta -> InlineLoading()
                metaError != null -> ErrorState(metaError!!, metaOffline) { refreshMeta++ }
                view == "analytics" -> AcademicAnalyticsSection(
                    container = container,
                    sessions = sessions,
                    classes = classes,
                    onOpenResult = { targetClassId, targetExamId, targetStudentId ->
                        val found = classes.firstOrNull { it.string("id") == targetClassId }
                        sessionId = found?.string("academic_session_id").orEmpty()
                        grade = found?.nonBlank("grade").orEmpty()
                        classId = targetClassId
                        examId = targetExamId
                        studentId = targetStudentId.orEmpty()
                        view = "results"
                    },
                )
                else -> {
                    SurfaceCard {
                        Text("Filter student results", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        val sessionChoices = listOf("" to "All academic sessions") +
                            sessions.map { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Session") }
                        SelectField(
                            label = "Academic session",
                            value = sessionId,
                            options = sessionChoices.map { it.first },
                            labels = sessionChoices.toMap(),
                            onChange = {
                                sessionId = it
                                grade = ""
                                classId = ""
                                examId = ""
                                studentId = ""
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                        val gradeChoices = listOf("" to "All classes") + grades.map { it to "Class $it" }
                        SelectField(
                            label = "Class",
                            value = grade,
                            options = gradeChoices.map { it.first },
                            labels = gradeChoices.toMap(),
                            onChange = {
                                grade = it
                                classId = ""
                                examId = ""
                                studentId = ""
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                        val sectionList = filteredClasses.filter { grade.isBlank() || it.nonBlank("grade") == grade }
                        val sectionChoices = listOf("" to "Select a class and section") + sectionList.map {
                            (it.string("id") ?: "") to listOfNotNull(
                                it.nonBlank("grade")?.let { g -> "Class $g" },
                                it.nonBlank("section")?.let { s -> "Section $s" },
                                it.nonBlank("academic_session_label"),
                            ).joinToString(" · ")
                        }
                        SelectField(
                            label = "Class and section",
                            value = classId,
                            options = sectionChoices.map { it.first },
                            labels = sectionChoices.toMap(),
                            onChange = {
                                classId = it
                                examId = ""
                                studentId = ""
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                        val examChoices = listOf(
                            "" to if (classroom == null) "Choose a section first" else "Select an examination",
                        ) + exams.map {
                            val kind = if (it.nonBlank("assessment_kind") == "SUBJECT_TEST") "Subject test" else "Official"
                            (it.string("id") ?: "") to "${it.nonBlank("name") ?: "Exam"} · $kind · ${it.nonBlank("status") ?: ""}"
                        }
                        SelectField(
                            label = "Examination",
                            value = examId,
                            options = examChoices.map { it.first },
                            labels = examChoices.toMap(),
                            onChange = {
                                examId = it
                                studentId = ""
                            },
                        )
                        if (selectedExam != null) {
                            Spacer(Modifier.height(8.dp))
                            val studentChoices = listOf("" to "Select a student report card") + students.map {
                                val sid = it.string("id") ?: it.string("student_id") ?: ""
                                val label = it.nonBlank("name")
                                    ?: listOfNotNull(it.nonBlank("student_code"), it.nonBlank("full_name")).joinToString(" · ")
                                sid to label.ifBlank { "Student" }
                            }
                            SelectField(
                                label = "Student",
                                value = studentId,
                                options = studentChoices.map { it.first },
                                labels = studentChoices.toMap(),
                                onChange = { studentId = it },
                            )
                        }
                    }

                    when {
                        examsLoading -> InlineLoading()
                        examsError != null -> ErrorState(examsError!!, false) { marksRefresh++ }
                        classroom == null -> EmptyState(
                            "Select a class and section",
                            "Each section has its own examinations and roster.",
                        )
                        selectedExam == null -> EmptyState(
                            if (exams.isEmpty()) "No examinations for this class" else "Select an examination",
                            if (canManageExams) "Choose an examination or create one in Manage examinations."
                            else "Examinations appear here after the school creates them.",
                        )
                        else -> {
                            val classLabel = listOfNotNull(
                                classroom.nonBlank("grade")?.let { "Class $it" },
                                classroom.nonBlank("section")?.let { "Section $it" },
                                classroom.nonBlank("academic_session_label"),
                            ).joinToString(" · ")

                            SurfaceCard {
                                Text(
                                    "$classLabel · ${selectedExam.nonBlank("name") ?: "Exam"}",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    "Maximum per subject ${selectedExam.nonBlank("max_score") ?: "—"} · ${selectedExam.nonBlank("status") ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted,
                                )
                                if (canRecordMarks && selectedExam.nonBlank("status") != "OPEN") {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "This examination is read-only. Open it in Manage examinations before adding or changing marks.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.warningInk,
                                    )
                                } else if (canRecordMarks) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { rollDialogExam = selectedExam },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.accent,
                                                contentColor = palette.onAccent,
                                            ),
                                            modifier = Modifier.weight(1f),
                                        ) { Text("Marks by roll") }
                                        OutlinedButton(
                                            onClick = { bulkDialogExam = selectedExam },
                                            modifier = Modifier.weight(1f),
                                        ) { Text("Bulk upload") }
                                    }
                                }
                            }

                            if (studentId.isNotBlank()) {
                                ResultReportCard(
                                    container = container,
                                    examId = examId,
                                    studentId = studentId,
                                    scoped = role == "teacher",
                                )
                            }

                            SectionTitle("Recorded marks (${marksRows.size})")
                            if (marksLoading) {
                                InlineLoading()
                            } else if (marksRows.isEmpty()) {
                                EmptyState("No marks recorded yet", "Record marks using Marks by roll or Bulk upload.")
                            } else {
                                SurfaceCard {
                                    marksRows.take(100).forEachIndexed { idx, row ->
                                        if (idx > 0) HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    val sid = row.string("student_id")
                                                    if (!sid.isNullOrBlank()) studentId = sid
                                                },
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    row.nonBlank("student_name") ?: row.nonBlank("student_label") ?: "Student",
                                                    style = MaterialTheme.typography.titleSmall,
                                                )
                                                Text(
                                                    listOfNotNull(
                                                        row.nonBlank("subject_name") ?: row.nonBlank("subject_label"),
                                                        row.nonBlank("remarks"),
                                                    ).joinToString(" · "),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.muted,
                                                )
                                            }
                                            StatusBadge(
                                                "${fmtNum(row.double("score"))} / ${fmtNum(row.double("max_score") ?: selectedExam.double("max_score"))}",
                                                positive = true,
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
    }

    if (showPolicyDialog) {
        ResultPolicyDialog(
            container = container,
            onDismiss = { showPolicyDialog = false },
            onSaved = { showPolicyDialog = false; marksRefresh++ },
        )
    }
    rollDialogExam?.let { examObj ->
        RollMarksDialog(
            container = container,
            exam = examObj,
            onDismiss = { rollDialogExam = null },
            onDone = { rollDialogExam = null; marksRefresh++ },
        )
    }
    bulkDialogExam?.let { examObj ->
        BulkMarksDialog(
            container = container,
            exam = examObj,
            onDismiss = { bulkDialogExam = null },
            onDone = { bulkDialogExam = null; marksRefresh++ },
        )
    }
}

@Composable
private fun AcademicAnalyticsSection(
    container: AppContainer,
    sessions: List<JsonObject>,
    classes: List<JsonObject>,
    onOpenResult: (classId: String, examId: String, studentId: String?) -> Unit,
) {
    val palette = MaterialTheme.brand
    var sessionId by remember {
        mutableStateOf(
            sessions.firstOrNull { it["is_current"]?.toString() == "true" }?.string("id")
                ?: sessions.firstOrNull()?.string("id").orEmpty(),
        )
    }
    var grade by remember { mutableStateOf("") }
    var classId by remember { mutableStateOf("") }
    var cohortId by remember { mutableStateOf("") }

    var exams by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var examsLoading by remember { mutableStateOf(false) }
    var analytics by remember { mutableStateOf<JsonObject?>(null) }
    var analyticsLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(sessionId, refresh) {
        if (sessionId.isBlank()) return@LaunchedEffect
        examsLoading = true
        error = null
        try {
            exams = container.api.get("/results/examinations", mapOf("session_id" to sessionId))
                .jsonObject.objects("data")
        } catch (e: Throwable) {
            error = e.friendlyMessage()
        } finally {
            examsLoading = false
        }
    }

    val sections = classes.filter { it.string("academic_session_id") == sessionId }
    val grades = sections.mapNotNull { it.nonBlank("grade") }.distinct().sorted()
    val cohortMap = linkedMapOf<String, JsonObject>()
    exams.forEach { exam ->
        val matchesGrade = grade.isBlank() || exam.nonBlank("grade") == grade
        val matchesClass = classId.isBlank() || exam.string("class_id") == classId
        if (!matchesGrade || !matchesClass) return@forEach
        val cid = exam.string("cohort_id") ?: exam.string("id") ?: return@forEach
        if (!cohortMap.containsKey(cid) || exam.nonBlank("status") == "PUBLISHED") {
            cohortMap[cid] = exam
        }
    }
    val cohortChoices = cohortMap.values.toList()
    val selectedCohort = cohortMap[cohortId]
        ?: cohortChoices.firstOrNull { it.nonBlank("status") == "PUBLISHED" }
        ?: cohortChoices.firstOrNull()
    val resolvedCohortId = selectedCohort?.string("cohort_id") ?: selectedCohort?.string("id").orEmpty()

    LaunchedEffect(sessionId, resolvedCohortId, grade, classId, refresh) {
        if (sessionId.isBlank() || resolvedCohortId.isBlank()) {
            analytics = null
            return@LaunchedEffect
        }
        analyticsLoading = true
        error = null
        try {
            val q = buildMap {
                put("session_id", sessionId)
                put("cohort_id", resolvedCohortId)
                if (grade.isNotBlank()) put("grade", grade)
                if (classId.isNotBlank()) put("class_id", classId)
            }
            analytics = container.api.get("/results/analytics", q).jsonObject
        } catch (e: Throwable) {
            error = e.friendlyMessage()
        } finally {
            analyticsLoading = false
        }
    }

    SurfaceCard {
        Text("Academic analytics filters", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        SelectField(
            label = "Academic session",
            value = sessionId,
            options = sessions.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
            labels = sessions.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Session") },
            onChange = {
                sessionId = it
                grade = ""
                classId = ""
                cohortId = ""
            },
        )
        Spacer(Modifier.height(8.dp))
        SelectField(
            label = "Examination",
            value = resolvedCohortId,
            options = cohortChoices.mapNotNull { it.string("cohort_id") ?: it.string("id") }.ifEmpty { listOf("") },
            labels = cohortChoices.associate {
                val cid = it.string("cohort_id") ?: it.string("id") ?: ""
                val lbl = listOfNotNull(
                    it.nonBlank("name"),
                    it.nonBlank("exam_type")?.lowercase(),
                    it.nonBlank("subject_name") ?: "Official",
                ).joinToString(" · ")
                cid to lbl
            },
            onChange = { cohortId = it },
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                val gradeOptions = listOf("") + grades
                SelectField(
                    label = "Class",
                    value = grade,
                    options = gradeOptions,
                    labels = gradeOptions.associateWith { if (it.isBlank()) "All classes" else "Class $it" },
                    onChange = { grade = it; classId = "" },
                )
            }
            Box(Modifier.weight(1f)) {
                val secList = sections.filter { grade.isBlank() || it.nonBlank("grade") == grade }
                val secOptions = listOf("") + secList.mapNotNull { it.string("id") }
                SelectField(
                    label = "Section",
                    value = classId,
                    options = secOptions,
                    labels = mapOf("" to "All sections") + secList.associate {
                        (it.string("id") ?: "") to "Class ${it.nonBlank("grade") ?: ""} · ${it.nonBlank("section") ?: ""}"
                    },
                    onChange = { classId = it },
                )
            }
        }
    }

    when {
        examsLoading || analyticsLoading -> InlineLoading()
        error != null -> ErrorState(error!!, false) { refresh++ }
        analytics == null -> EmptyState(
            "No examinations in this selection",
            "Choose another session, class or section to view its performance.",
        )
        else -> {
            val data = analytics!!
            val classRows = data.objects("classes")
            val subjectRows = data.objects("subjects")
            val distribution = data.objects("distribution")
            val examComparison = data.objects("exam_comparison")
            val sessionTrend = data.objects("session_trend")
            val schoolToppers = data.objects("school_toppers")
            val passThreshold = data.double("pass_percentage")

            val bestClasses = classRows.filter { it.double("average_marks") != null }
                .sortedByDescending { it.double("average_marks") ?: 0.0 }
            val topMarks = bestClasses.firstOrNull()?.double("average_marks")
            val bestNames = bestClasses.filter { it.double("average_marks") == topMarks }
                .joinToString(", ") { "Class ${it.nonBlank("grade") ?: ""} · ${it.nonBlank("section") ?: ""}" }
                .ifBlank { "—" }

            val highPct = subjectRows.firstOrNull()?.double("percentage")
            val lowPct = subjectRows.lastOrNull()?.double("percentage")
            val highSubjects = subjectRows.filter { it.double("percentage") == highPct }
                .mapNotNull { it.nonBlank("name") }.joinToString(", ").ifBlank { "—" }
            val lowSubjects = subjectRows.filter { it.double("percentage") == lowPct }
                .mapNotNull { it.nonBlank("name") }.joinToString(", ").ifBlank { "—" }

            Text(
                "Sections with matching exam names and types in the same session are compared together. Averages use recorded marks.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
            )
            StatTile("Top performing class", bestNames, fmtNum(topMarks, " avg marks"), accent = palette.accentSoft)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Highest subject", highSubjects, fmtNum(highPct, "%"), modifier = Modifier.weight(1f), accent = palette.successSoft)
                StatTile("Lowest subject", lowSubjects, fmtNum(lowPct, "%"), modifier = Modifier.weight(1f), accent = palette.warningSoft)
            }

            SectionTitle("Class-wise statistics")
            Text(
                if (passThreshold == null) "Set an approved grading policy to calculate passed and failed counts."
                else "Pass threshold is ${formatNumber(passThreshold)}%. Incomplete results are classified separately.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
            )
            SurfaceCard {
                classRows.forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp))
                    val cLabel = "Class ${row.nonBlank("grade") ?: ""} · Section ${row.nonBlank("section") ?: ""}"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                grade = row.nonBlank("grade").orEmpty()
                                classId = row.string("class_id").orEmpty()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(cLabel, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Appeared ${row.int("appeared") ?: 0}/${row.int("total") ?: 0} · Pass ${row.int("passed")?.toString() ?: "—"} · Fail ${row.int("failed")?.toString() ?: "—"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                            )
                            Text(
                                "Avg ${fmtNum(row.double("average_marks"))} marks · High ${fmtNum(row.double("highest_marks"))} · Low ${fmtNum(row.double("lowest_marks"))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                            )
                        }
                        StatusBadge(fmtNum(row.double("average_percentage"), "%"), positive = true)
                    }
                }
            }

            if (classRows.isNotEmpty()) {
                SurfaceCard {
                    Text("Class performance comparison", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    classRows.forEach { row ->
                        val pct = row.double("average_percentage") ?: 0.0
                        ProgressRow(
                            "Class ${row.nonBlank("grade") ?: ""} · ${row.nonBlank("section") ?: ""}",
                            pct,
                            100.0,
                            fmtNum(row.double("average_percentage"), "%"),
                        )
                    }
                }
            }

            if (distribution.isNotEmpty()) {
                SurfaceCard {
                    Text("Performance distribution", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    BarChart(
                        values = distribution.map { (it.double("count") ?: 0.0).toFloat() },
                        labels = distribution.map { it.nonBlank("name") ?: "" },
                    )
                }
            }

            if (subjectRows.isNotEmpty()) {
                SurfaceCard {
                    Text("Subject-wise analysis", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    subjectRows.forEach { subj ->
                        val pct = subj.double("percentage") ?: 0.0
                        ProgressRow(subj.nonBlank("name") ?: "Subject", pct, 100.0, fmtNum(subj.double("percentage"), "%"))
                    }
                }
            }

            if (examComparison.isNotEmpty()) {
                SurfaceCard {
                    Text("Exam comparison", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    examComparison.forEach { item ->
                        val pct = item.double("percentage") ?: 0.0
                        ProgressRow(item.nonBlank("name") ?: "Exam", pct, 100.0, fmtNum(item.double("percentage"), "%"))
                    }
                }
            }

            if (sessionTrend.isNotEmpty()) {
                SurfaceCard {
                    Text("Academic session trends", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    sessionTrend.forEach { item ->
                        val pct = item.double("percentage") ?: 0.0
                        ProgressRow(item.nonBlank("name") ?: "Session", pct, 100.0, fmtNum(item.double("percentage"), "%"))
                    }
                }
            }

            SectionTitle("Overall school toppers")
            TopperListCard(
                students = schoolToppers,
                rankField = "school_position",
                onOpenResult = onOpenResult,
            )

            SectionTitle("Top 3 students by class and section")
            classRows.forEach { item ->
                val toppers = item.objects("toppers")
                SurfaceCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Class ${item.nonBlank("grade") ?: ""} · Section ${item.nonBlank("section") ?: ""}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                onOpenResult(item.string("class_id").orEmpty(), item.string("exam_id").orEmpty(), null)
                            },
                        ) { Text("View section") }
                    }
                    TopperListBody(
                        students = toppers,
                        rankField = "class_position",
                        onOpenResult = onOpenResult,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopperListCard(
    students: List<JsonObject>,
    rankField: String,
    onOpenResult: (classId: String, examId: String, studentId: String?) -> Unit,
) {
    SurfaceCard {
        TopperListBody(students, rankField, onOpenResult)
    }
}

@Composable
private fun TopperListBody(
    students: List<JsonObject>,
    rankField: String,
    onOpenResult: (classId: String, examId: String, studentId: String?) -> Unit,
) {
    val palette = MaterialTheme.brand
    if (students.isEmpty()) {
        Text("No qualifying published results in this selection.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
        return
    }
    students.forEachIndexed { idx, s ->
        if (idx > 0) HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onOpenResult(s.string("class_id").orEmpty(), s.string("exam_id").orEmpty(), s.string("student_id"))
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    (s.nonBlank("name") ?: "S").initials(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.accentInk,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(s.nonBlank("name") ?: "Student", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${s.nonBlank("student_code") ?: ""} · ${fmtNum(s.double("obtained"))}/${fmtNum(s.double("maximum"))} · ${fmtNum(s.double("percentage"), "%")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
            }
            StatusBadge("Rank ${positionLabel(s.obj(rankField))}", positive = true)
        }
    }
}

@Composable
fun ResultPolicyDialog(
    container: AppContainer,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var passPct by remember { mutableStateOf("") }
    var bands by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            val policy = container.repo.resultsPolicy()
            passPct = policy.double("pass_percentage")?.toString() ?: ""
            bands = policy.objects("grades").map {
                (it.nonBlank("label") ?: "") to (it.double("minimum")?.toString() ?: "0")
            }
            state = LoadState.Ready(policy)
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Grading policy") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Use your school's approved overall pass percentage and grade bands. Leave blank to omit pass/fail status.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
                when (val s = state) {
                    LoadState.Loading -> InlineLoading()
                    is LoadState.Failed -> Text(s.message, color = palette.dangerInk)
                    is LoadState.Ready -> {
                        LabeledField("Overall pass percentage (0–100)", passPct, { passPct = it })
                        Text("Grade bands (start lowest at 0%)", style = MaterialTheme.typography.titleSmall)
                        bands.forEachIndexed { idx, (label, minStr) ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = label,
                                    onValueChange = { nv ->
                                        bands = bands.mapIndexed { i, p -> if (i == idx) p.copy(first = nv.take(20)) else p }
                                    },
                                    label = { Text("Grade ${idx + 1}") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = minStr,
                                    onValueChange = { nv ->
                                        bands = bands.mapIndexed { i, p -> if (i == idx) p.copy(second = nv) else p }
                                    },
                                    label = { Text("Min %") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { bands = bands.filterIndexed { i, _ -> i != idx } }) {
                                    Text("×")
                                }
                            }
                        }
                        if (bands.size < 12) {
                            OutlinedButton(
                                onClick = { bands = bands + ("" to "") },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Add grade band") }
                        }
                        error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = state is LoadState.Ready && !busy,
                onClick = {
                    val passVal = passPct.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    if (passPct.isNotBlank() && (passVal == null || passVal < 0.0 || passVal > 100.0)) {
                        error = "Pass percentage must be between 0 and 100."
                        return@Button
                    }
                    val parsedBands = bands.map { (l, m) ->
                        val mv = m.trim().toDoubleOrNull()
                        if (l.isBlank() || mv == null || mv < 0.0 || mv > 100.0) {
                            error = "Each grade band needs a label and minimum % between 0 and 100."
                            return@Button
                        }
                        l.trim() to mv
                    }
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            container.repo.updateResultsPolicy(
                                buildJsonObject {
                                    if (passVal == null) put("pass_percentage", JsonNull) else put("pass_percentage", passVal)
                                    put(
                                        "grades",
                                        buildJsonArray {
                                            parsedBands.forEach { (l, m) ->
                                                add(buildJsonObject {
                                                    put("label", l)
                                                    put("minimum", m)
                                                })
                                            }
                                        },
                                    )
                                },
                            )
                            onSaved()
                        } catch (e: Throwable) {
                            error = e.friendlyMessage()
                        } finally {
                            busy = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save grading policy") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun ResultStudentScreen(
    container: AppContainer,
    me: Me,
    examId: String,
    studentId: String,
    nav: NavHostController,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("Student result", "Detailed scorecard & CSV export", onBack = { nav.popBackStack() })
        Column(Modifier.padding(horizontal = 20.dp)) {
            ResultReportCard(
                container = container,
                examId = examId,
                studentId = studentId,
                scoped = me.school?.role == "teacher",
            )
        }
    }
}

@Composable
fun ResultReportCard(
    container: AppContainer,
    examId: String,
    studentId: String,
    scoped: Boolean = false,
) {
    var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(examId, studentId, refresh) {
        state = LoadState.Loading
        try {
            state = LoadState.Ready(container.api.get("/results/exams/$examId/students/$studentId").jsonObject)
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    when (val current = state) {
        LoadState.Loading -> InlineLoading()
        is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
        is LoadState.Ready -> ResultReportContent(container, current.value, scoped)
    }
}

@Composable
fun ResultReportContent(
    container: AppContainer,
    result: JsonObject,
    scoped: Boolean = false,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val exam = result.obj("exam")
    val student = result.obj("student")
    val subjects = result.objects("subjects")
    val schoolName = result.nonBlank("school_name") ?: "School"
    val status = result.nonBlank("status") ?: "RECORDED"
    val grade = result.nonBlank("grade") ?: "—"
    val recordedMaximum = result.double("recorded_maximum")
    var notice by remember { mutableStateOf<String?>(null) }

    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "$schoolName · ${exam?.nonBlank("session_name") ?: ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.muted,
                )
                Text(
                    student?.nonBlank("name") ?: "Student",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    listOfNotNull(
                        student?.nonBlank("student_code"),
                        exam?.nonBlank("grade")?.let { "Class $it" },
                        exam?.nonBlank("section")?.let { "Section $it" },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
            }
            StatusBadge(exam?.nonBlank("status") ?: "", positive = exam?.nonBlank("status") == "PUBLISHED")
        }
        Spacer(Modifier.height(6.dp))
        Text(exam?.nonBlank("name") ?: "Examination", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val rows = listOf(
                            listOf("School", schoolName),
                            listOf("Session", exam?.nonBlank("session_name").orEmpty()),
                            listOf("Exam", exam?.nonBlank("name").orEmpty()),
                            listOf("Student", student?.nonBlank("name").orEmpty()),
                            listOf("Student code", student?.nonBlank("student_code").orEmpty()),
                            listOf("Obtained", student?.double("obtained")?.toString().orEmpty()),
                            listOf("Maximum", student?.double("maximum")?.toString().orEmpty()),
                            listOf("Percentage", student?.double("percentage")?.toString().orEmpty()),
                            listOf("Grade", grade),
                            listOf("Result", resultStatusLabel(status)),
                            listOf("Class rank", positionLabel(student?.obj("class_position"))),
                            listOf("School position", positionLabel(student?.obj("school_position"))),
                            listOf("Subject", "Obtained", "Maximum", "Percentage", "Grade"),
                        ) + subjects.map { s ->
                            listOf(
                                s.nonBlank("name").orEmpty(),
                                s.double("score")?.toString() ?: "Not recorded",
                                s.double("maximum")?.toString().orEmpty(),
                                s.double("percentage")?.toString().orEmpty(),
                                s.nonBlank("grade") ?: "—",
                            )
                        }
                        val csv = FileStore.toCsv(rows.first(), rows.drop(1))
                        container.files.saveTextAndShare(csv, "examination-result.csv", "text/csv")
                        notice = "Result CSV saved and ready to share."
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Download CSV")
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val summaryText = buildString {
                            appendLine("$schoolName — Examination Report Card")
                            appendLine("Session: ${exam?.nonBlank("session_name") ?: "—"}")
                            appendLine("Exam: ${exam?.nonBlank("name") ?: "—"} (${exam?.nonBlank("status") ?: "—"})")
                            appendLine("Student: ${student?.nonBlank("name") ?: "—"} (${student?.nonBlank("student_code") ?: "—"})")
                            appendLine("Total: ${fmtNum(student?.double("obtained"))} / ${fmtNum(student?.double("maximum"))} (${fmtNum(student?.double("percentage"), "%")})")
                            appendLine("Grade: $grade · Status: ${resultStatusLabel(status)}")
                            appendLine("Class rank: ${positionLabel(student?.obj("class_position"))} · School rank: ${positionLabel(student?.obj("school_position"))}")
                            appendLine()
                            appendLine("Subject-wise marks:")
                            subjects.forEach { s ->
                                appendLine("- ${s.nonBlank("name") ?: "Subject"}: ${fmtNum(s.double("score"))}/${fmtNum(s.double("maximum"))} (${fmtNum(s.double("percentage"), "%")}, Grade ${s.nonBlank("grade") ?: "—"})")
                            }
                        }
                        container.files.saveTextAndShare(summaryText, "report-card.txt", "text/plain")
                        notice = "Report card exported."
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("Share card") }
        }
        notice?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = palette.accentInk)
        }
        Spacer(Modifier.height(10.dp))
        InfoRow("Total marks", "${fmtNum(student?.double("obtained"))} / ${fmtNum(student?.double("maximum"))}")
        InfoRow("Percentage", fmtNum(student?.double("percentage"), "%"))
        InfoRow("Grade", grade)
        InfoRow("Result status", resultStatusLabel(status))
        InfoRow("Class rank", positionLabel(student?.obj("class_position")))
        InfoRow("School position", positionLabel(student?.obj("school_position")))

        if (status == "INCOMPLETE" && recordedMaximum != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                "The percentage uses ${formatNumber(recordedMaximum)} available marks from recorded subjects.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.warningInk,
            )
        }

        SectionTitle("Subject-wise marks")
        if (subjects.isEmpty()) {
            Text("No subjects with recorded marks", style = MaterialTheme.typography.bodySmall, color = palette.muted)
        } else {
            subjects.forEachIndexed { idx, subj ->
                if (idx > 0) HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(subj.nonBlank("name") ?: "Subject", style = MaterialTheme.typography.titleSmall)
                        val scoreText = subj.double("score")?.let {
                            "${formatNumber(it)} / ${fmtNum(subj.double("maximum"))} (${fmtNum(subj.double("percentage"), "%")})"
                        } ?: "Not recorded"
                        Text(scoreText, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        subj.nonBlank("remarks")?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = palette.muted)
                        }
                    }
                    StatusBadge("Grade ${subj.nonBlank("grade") ?: "—"}", positive = true)
                }
            }
            if (subjects.any { it.double("score") != null }) {
                Spacer(Modifier.height(12.dp))
                Text("Subject performance", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                subjects.forEach { subj ->
                    ProgressRow(
                        subj.nonBlank("name") ?: "Subject",
                        subj.double("percentage") ?: 0.0,
                        100.0,
                        fmtNum(subj.double("percentage"), "%"),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (scoped) "This view includes the marks available to your teaching assignment."
            else "Ranks use complete published results and include ties. Grades and pass status use the school's configured policy.",
            style = MaterialTheme.typography.labelSmall,
            color = palette.muted,
        )
    }
}

@Composable
fun IntelligenceScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val role = me.school?.role ?: me.role
    val teacher = role == "teacher"
    val permitted = teacher || role == "school_admin" || role == "principal"

    if (!permitted) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            PageHeading("Academic Intelligence", "Results, AI analysis and weekly study plans", onBack = { nav.popBackStack() })
            Column(Modifier.padding(horizontal = 20.dp)) {
                AcademicStudentView(container = container, me = me)
            }
        }
        return
    }

    var options by remember { mutableStateOf<JsonObject?>(null) }
    var optionsError by remember { mutableStateOf<String?>(null) }
    var optionsLoading by remember { mutableStateOf(true) }
    var shareWithFamilies by remember { mutableStateOf<Boolean?>(null) }
    var sharingBusy by remember { mutableStateOf(false) }

    var sessionId by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var classId by remember { mutableStateOf("") }
    var examId by remember { mutableStateOf("") }
    var subjectId by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }

    var cohort by remember { mutableStateOf<JsonObject?>(null) }
    var cohortLoading by remember { mutableStateOf(false) }
    var cohortError by remember { mutableStateOf<String?>(null) }
    var detailStudentExam by remember { mutableStateOf<Pair<String, String>?>(null) }

    var insights by remember { mutableStateOf<JsonObject?>(null) }
    var insightsBusy by remember { mutableStateOf(false) }
    var insightsError by remember { mutableStateOf<String?>(null) }
    var perfGroup by remember { mutableStateOf("all") }
    var page by remember { mutableIntStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(refresh) {
        optionsLoading = true
        optionsError = null
        try {
            options = container.api.get("/academic-intelligence/selection").jsonObject
            if (role == "school_admin" && me.can("school.manage")) {
                shareWithFamilies = runCatching { container.repo.aiSharing().bool("share_class_averages") }.getOrNull()
            }
        } catch (e: Throwable) {
            optionsError = e.friendlyMessage()
        } finally {
            optionsLoading = false
        }
    }

    val activeFilters = buildMap {
        if (sessionId.isNotBlank()) put("session_id", sessionId)
        if (examId.isNotBlank()) put("exam_id", examId)
        if (grade.isNotBlank()) put("grade", grade)
        if (classId.isNotBlank()) put("class_id", classId)
        if (subjectId.isNotBlank()) put("subject_id", subjectId)
        if (studentId.isNotBlank()) put("student_id", studentId)
    }

    LaunchedEffect(activeFilters, options, refresh) {
        if (options?.objects("exams").isNullOrEmpty()) return@LaunchedEffect
        cohortLoading = true
        cohortError = null
        insights = null
        try {
            cohort = container.repo.aiCohort(activeFilters)
        } catch (e: Throwable) {
            cohortError = e.friendlyMessage()
        } finally {
            cohortLoading = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        PageHeading(
            title = if (teacher) "Academic Performance & AI Analysis" else "AI Academic Intelligence",
            subtitle = if (teacher) "Review published performance for your teaching assignments."
            else "Review published performance across your school.",
            onBack = { nav.popBackStack() },
        )
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (role == "school_admin" && me.can("school.manage") && shareWithFamilies != null) {
                SurfaceCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Share class averages with families", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Lets students and parents see anonymized class benchmarks alongside AI reports.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                            )
                        }
                        Switch(
                            checked = shareWithFamilies == true,
                            enabled = !sharingBusy,
                            onCheckedChange = { checked ->
                                sharingBusy = true
                                scope.launch {
                                    runCatching { container.repo.updateAiSharing(checked) }
                                        .onSuccess { shareWithFamilies = checked }
                                    sharingBusy = false
                                }
                            },
                        )
                    }
                }
            }

            when {
                optionsLoading -> InlineLoading()
                optionsError != null -> ErrorState(optionsError!!, false) { refresh++ }
                options?.objects("exams").isNullOrEmpty() -> EmptyState(
                    "No published examination results",
                    "Publish an examination to unlock cohort trends and AI analysis.",
                )
                else -> {
                    val exams = options!!.objects("exams")
                    val sessionExams = exams.filter { sessionId.isBlank() || it.string("session_id") == sessionId }
                    val sessionMap = exams.associate {
                        (it.string("session_id") ?: "") to (it.nonBlank("session_name") ?: "Session")
                    }
                    val gradeList = sessionExams.mapNotNull { it.nonBlank("grade") }.distinct().sorted()
                    val classMap = sessionExams.filter { grade.isBlank() || it.nonBlank("grade") == grade }
                        .associate {
                            (it.string("class_id") ?: "") to "Class ${it.nonBlank("grade") ?: ""} · ${it.nonBlank("section") ?: ""} · ${it.nonBlank("session_name") ?: ""}"
                        }
                    val examChoices = sessionExams.filter {
                        (grade.isBlank() || it.nonBlank("grade") == grade) &&
                            (classId.isBlank() || it.string("class_id") == classId)
                    }.associateBy { it.string("cohort_id") ?: it.string("id") ?: "" }.values.toList()
                    val subjects = options!!.objects("subjects")
                    val students = options!!.objects("students")

                    SurfaceCard {
                        Text("Cohort filters", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        SelectField(
                            label = "Academic session",
                            value = sessionId,
                            options = listOf("") + sessionMap.keys,
                            labels = mapOf("" to "All") + sessionMap,
                            onChange = { sessionId = it; grade = ""; classId = ""; examId = ""; detailStudentExam = null },
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) {
                                SelectField(
                                    label = "Class",
                                    value = grade,
                                    options = listOf("") + gradeList,
                                    labels = (listOf("") + gradeList).associateWith { if (it.isBlank()) "All" else "Class $it" },
                                    onChange = { grade = it; classId = ""; examId = ""; detailStudentExam = null },
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                SelectField(
                                    label = "Section",
                                    value = classId,
                                    options = listOf("") + classMap.keys,
                                    labels = mapOf("" to "All") + classMap,
                                    onChange = { classId = it; examId = ""; detailStudentExam = null },
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        SelectField(
                            label = "Examination",
                            value = examId,
                            options = listOf("") + examChoices.mapNotNull { it.string("id") },
                            labels = mapOf("" to "All") + examChoices.associate {
                                (it.string("id") ?: "") to "${it.nonBlank("name") ?: "Exam"} · ${it.nonBlank("session_name") ?: ""}"
                            },
                            onChange = { examId = it; detailStudentExam = null },
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) {
                                SelectField(
                                    label = "Subject",
                                    value = subjectId,
                                    options = listOf("") + subjects.mapNotNull { it.string("id") },
                                    labels = mapOf("" to "All") + subjects.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Subject") },
                                    onChange = { subjectId = it; detailStudentExam = null },
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                SelectField(
                                    label = "Student",
                                    value = studentId,
                                    options = listOf("") + students.mapNotNull { it.string("id") },
                                    labels = mapOf("" to "All") + students.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Student") },
                                    onChange = { studentId = it; detailStudentExam = null },
                                )
                            }
                        }
                    }

                    if (detailStudentExam != null) {
                        val (detSid, detEid) = detailStudentExam!!
                        OutlinedButton(onClick = { detailStudentExam = null }) {
                            Text("Back to cohort overview")
                        }
                        AcademicStudentView(
                            container = container,
                            me = me,
                            studentId = detSid,
                            initialExamId = detEid,
                            staff = true,
                        )
                    } else if (cohortLoading) {
                        InlineLoading()
                    } else if (cohortError != null) {
                        ErrorState(cohortError!!, false) { refresh++ }
                    } else if (cohort == null || (cohort!!.int("appeared") ?: 0) == 0) {
                        EmptyState("No published marks match these filters")
                    } else {
                        val c = cohort!!
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Average", fmtNum(c.double("average"), "%"), modifier = Modifier.weight(1f), accent = palette.accentSoft)
                            StatTile("Appeared", (c.int("appeared") ?: 0).toString(), modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Passed", c.int("passed")?.toString() ?: "—", modifier = Modifier.weight(1f), accent = palette.successSoft)
                            StatTile("Failed", c.int("failed")?.toString() ?: "—", modifier = Modifier.weight(1f), accent = palette.warningSoft)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Highest", fmtNum(c.double("highest"), "%"), modifier = Modifier.weight(1f))
                            StatTile("Lowest", fmtNum(c.double("lowest"), "%"), modifier = Modifier.weight(1f))
                        }

                        val cClasses = c.objects("classes")
                        val cSubjects = c.objects("subjects")
                        val cExams = c.objects("exams")
                        val cDist = c.objects("distribution")
                        val standings = c.objects("standings")
                        val classLabels = cClasses.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Class") }

                        if (cClasses.isNotEmpty()) {
                            SurfaceCard {
                                Text("Class averages", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                cClasses.forEach { pt ->
                                    ProgressRow(
                                        pt.nonBlank("name") ?: "Class",
                                        pt.double("percentage") ?: 0.0,
                                        100.0,
                                        fmtNum(pt.double("percentage"), "%"),
                                    )
                                }
                            }
                        }
                        if (cSubjects.isNotEmpty()) {
                            SurfaceCard {
                                Text("Subject averages", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                cSubjects.forEach { pt ->
                                    ProgressRow(
                                        pt.nonBlank("name") ?: "Subject",
                                        pt.double("percentage") ?: 0.0,
                                        100.0,
                                        fmtNum(pt.double("percentage"), "%"),
                                    )
                                }
                            }
                        }
                        if (cExams.isNotEmpty()) {
                            SurfaceCard {
                                Text("Examination comparison", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                cExams.forEach { pt ->
                                    ProgressRow(
                                        pt.nonBlank("name") ?: "Exam",
                                        pt.double("percentage") ?: 0.0,
                                        100.0,
                                        fmtNum(pt.double("percentage"), "%"),
                                    )
                                }
                            }
                        }
                        if (cDist.isNotEmpty()) {
                            SurfaceCard {
                                Text("Performance distribution", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                BarChart(
                                    values = cDist.map { (it.int("count") ?: 0).toFloat() },
                                    labels = cDist.map { it.nonBlank("name") ?: "" },
                                )
                            }
                        }

                        // AI Cohort Insights card
                        SurfaceCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = palette.accentInk)
                                Spacer(Modifier.width(8.dp))
                                Text("AI-generated academic insights", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            insightsError?.let { ErrorState(it, false) }
                            if (insights != null) {
                                Text(insights!!.nonBlank("summary").orEmpty(), style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(6.dp))
                                insights!!.array("insights")?.forEach { elem ->
                                    Text("• ${elem.toString().trim('"')}", style = MaterialTheme.typography.bodySmall)
                                }
                            } else {
                                OutlinedButton(
                                    enabled = !insightsBusy,
                                    onClick = {
                                        insightsBusy = true
                                        insightsError = null
                                        scope.launch {
                                            try {
                                                insights = container.repo.aiCohortInsights(
                                                    buildJsonObject { activeFilters.forEach { (k, v) -> put(k, v) } },
                                                )
                                            } catch (e: Throwable) {
                                                insightsError = e.friendlyMessage()
                                            } finally {
                                                insightsBusy = false
                                            }
                                        }
                                    },
                                ) { Text(if (insightsBusy) "Generating insights…" else "Generate insights") }
                            }
                        }

                        val filteredStandings = standings.filter { r ->
                            val chg = r.double("change")
                            val pct = r.double("percentage") ?: 0.0
                            when (perfGroup) {
                                "decline" -> chg != null && chg < 0.0
                                "support" -> r.nonBlank("status") == "FAILED" || (chg != null && chg <= -10.0)
                                "high" -> pct >= 80.0 && chg != null && (pct - chg) >= 80.0
                                "class" -> (r.int("class_rank") ?: 999) <= 3
                                "school" -> (r.int("school_rank") ?: 999) <= 3
                                else -> true
                            }
                        }
                        val totalPages = ((filteredStandings.size + 24) / 25).coerceAtLeast(1)
                        val curPage = page.coerceIn(0, totalPages - 1)
                        val groupLabels = mapOf(
                            "all" to "All published results",
                            "decline" to "Declining scores",
                            "support" to "May need support",
                            "high" to "Consistently high scores",
                            "class" to "Top three class positions",
                            "school" to "Top three school positions",
                        )

                        SurfaceCard {
                            Text("Student performance", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            SelectField(
                                label = "Performance group",
                                value = perfGroup,
                                options = groupLabels.keys.toList(),
                                labels = groupLabels,
                                onChange = { perfGroup = it; page = 0 },
                            )
                            Spacer(Modifier.height(8.dp))
                            if (filteredStandings.isEmpty()) {
                                Text("No results in this group.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            } else {
                                val slice = filteredStandings.drop(curPage * 25).take(25)
                                slice.forEachIndexed { idx, row ->
                                    if (idx > 0) HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val sid = row.string("student_id") ?: return@clickable
                                                val eid = row.string("exam_id") ?: return@clickable
                                                detailStudentExam = sid to eid
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(row.nonBlank("name") ?: "Student", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                listOfNotNull(
                                                    classLabels[row.string("class_id") ?: ""],
                                                    row.double("change")?.let { "${if (it >= 0) "+" else ""}${formatNumber(it)} pp" },
                                                    row.int("class_rank")?.let { "Class #$it" },
                                                    row.int("school_rank")?.let { "School #$it" },
                                                ).joinToString(" · "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.muted,
                                            )
                                        }
                                        StatusBadge(fmtNum(row.double("percentage"), "%"), positive = row.nonBlank("status") != "FAILED")
                                    }
                                }
                                if (totalPages > 1) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedButton(enabled = curPage > 0, onClick = { page = curPage - 1 }) { Text("Previous") }
                                        Text("Page ${curPage + 1} of $totalPages", style = MaterialTheme.typography.bodySmall)
                                        OutlinedButton(enabled = curPage + 1 < totalPages, onClick = { page = curPage + 1 }) { Text("Next") }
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
fun AcademicStudentView(
    container: AppContainer,
    me: Me,
    studentId: String? = null,
    initialExamId: String? = null,
    staff: Boolean = false,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val role = me.school?.role ?: me.role
    var view by remember { mutableStateOf("results") }
    var sessionId by remember { mutableStateOf("") }
    var examId by remember(initialExamId) { mutableStateOf(initialExamId.orEmpty()) }
    var selection by remember { mutableStateOf<JsonObject?>(null) }
    var selLoading by remember { mutableStateOf(true) }
    var selError by remember { mutableStateOf<String?>(null) }
    var performance by remember { mutableStateOf<JsonObject?>(null) }
    var perfLoading by remember { mutableStateOf(false) }
    var perfError by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(studentId, refresh) {
        selLoading = true
        selError = null
        try {
            val q = if (!studentId.isNullOrBlank()) mapOf("student_id" to studentId) else emptyMap()
            selection = container.api.get("/academic-intelligence/selection", q).jsonObject
        } catch (e: Throwable) {
            selError = e.friendlyMessage()
        } finally {
            selLoading = false
        }
    }

    val allExams = selection?.objects("exams").orEmpty()
    val sessionMap = allExams.associate { (it.string("session_id") ?: "") to (it.nonBlank("session_name") ?: "Session") }
    val exams = allExams.filter { sessionId.isBlank() || it.string("session_id") == sessionId }
    val selectedExam = exams.firstOrNull { it.string("id") == examId } ?: exams.firstOrNull()
    val resolvedExamId = selectedExam?.string("id").orEmpty()

    LaunchedEffect(studentId, resolvedExamId, refresh) {
        if (resolvedExamId.isBlank()) {
            performance = null
            return@LaunchedEffect
        }
        perfLoading = true
        perfError = null
        try {
            val q = buildMap {
                if (!studentId.isNullOrBlank()) put("student_id", studentId)
                put("exam_id", resolvedExamId)
            }
            performance = container.api.get("/academic-intelligence/performance", q).jsonObject
        } catch (e: Throwable) {
            perfError = e.friendlyMessage()
        } finally {
            perfLoading = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (selLoading) {
            InlineLoading()
        } else if (selError != null) {
            ErrorState(selError!!, false) { refresh++ }
        } else if (allExams.isEmpty()) {
            EmptyState(
                "No published results in this selection",
                "Your School Admin must publish the examination before marks appear here.",
            )
            OutlinedButton(onClick = { refresh++ }) { Text("Refresh results") }
        } else {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = view == "results",
                    onClick = { view = "results" },
                    label = { Text(if (staff || !studentId.isNullOrBlank()) "Examination results" else "My Results") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                )
                FilterChip(
                    selected = view == "analysis",
                    onClick = { view = "analysis" },
                    label = { Text("AI Performance Analysis") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                )
                if (role != "teacher") {
                    FilterChip(
                        selected = view == "plan",
                        onClick = { view = "plan" },
                        label = { Text(if (!studentId.isNullOrBlank()) "AI Study Plan" else "My AI Study Plan") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                    )
                }
                IconButton(onClick = { refresh++ }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh results")
                }
            }

            SurfaceCard {
                SelectField(
                    label = "Academic session",
                    value = sessionId,
                    options = listOf("") + sessionMap.keys,
                    labels = mapOf("" to "All academic sessions") + sessionMap,
                    onChange = { sessionId = it; examId = "" },
                )
                Spacer(Modifier.height(8.dp))
                SelectField(
                    label = "Examination",
                    value = resolvedExamId,
                    options = exams.mapNotNull { it.string("id") },
                    labels = exams.associate { (it.string("id") ?: "") to "${it.nonBlank("name") ?: "Exam"} · ${it.nonBlank("session_name") ?: ""}" },
                    onChange = { examId = it },
                )
            }

            if (perfLoading) {
                InlineLoading()
            } else if (perfError != null) {
                ErrorState(perfError!!, false) { refresh++ }
            } else if (performance != null && selectedExam != null) {
                val perf = performance!!
                val profile = perf.obj("profile")
                val report = perf.obj("report")
                if (staff && profile != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PersonAvatar(
                            container = container,
                            kind = "student",
                            personId = profile.string("id"),
                            name = profile.nonBlank("name") ?: "Student",
                            size = 44.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(profile.nonBlank("name") ?: "Student", style = MaterialTheme.typography.titleMedium)
                    }
                }
                when (view) {
                    "results" -> if (report != null) {
                        ResultReportContent(container, report, scoped = role == "teacher")
                    }
                    else -> {
                        val subjects = perf.objects("subjects")
                        val trend = perf.objects("trend")
                        if (view == "analysis") {
                            CalculatedPerformanceCard(subjects, trend)
                        }
                        val baseQuery = buildMap {
                            if (!studentId.isNullOrBlank()) put("student_id", studentId)
                            put("exam_id", resolvedExamId)
                        }
                        AcademicGuidanceCard(container, me, baseQuery, subjects, view)
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatedPerformanceCard(subjects: List<JsonObject>, trend: List<JsonObject>) {
    val palette = MaterialTheme.brand
    val sorted = subjects.sortedByDescending { it.double("percentage") ?: 0.0 }
    SurfaceCard {
        Text("Calculated performance", style = MaterialTheme.typography.titleMedium)
        if (sorted.size > 1 && sorted.first().double("percentage") != sorted.last().double("percentage")) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Highest score in ${sorted.first().nonBlank("name") ?: ""}. Lowest score in ${sorted.last().nonBlank("name") ?: ""}.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.accentInk,
            )
        }
        Spacer(Modifier.height(8.dp))
        sorted.forEachIndexed { idx, row ->
            if (idx > 0) HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.nonBlank("name") ?: "Subject", style = MaterialTheme.typography.titleSmall)
                    val details = listOfNotNull(
                        row.double("previous")?.let { "Prev ${formatNumber(it)}%" },
                        row.double("change")?.let { "Chg ${if (it >= 0) "+" else ""}${formatNumber(it)} pp" },
                        row.double("consistency")?.let { "Range ${formatNumber(it)} pp" },
                        row.double("class_average")?.let { "Class avg ${formatNumber(it)}%" },
                    ).joinToString(" · ")
                    Text(details.ifBlank { "No prior comparison" }, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                }
                StatusBadge(fmtNum(row.double("percentage"), "%"), positive = true)
            }
        }
        if (trend.size > 1) {
            Spacer(Modifier.height(10.dp))
            Text("Comparable examination results", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            trend.forEach { t ->
                ProgressRow(
                    "${t.nonBlank("name") ?: "Exam"} · ${formatDate(t.nonBlank("date"))}",
                    t.double("percentage") ?: 0.0,
                    100.0,
                    fmtNum(t.double("percentage"), "%"),
                )
            }
        } else {
            Spacer(Modifier.height(8.dp))
            Text("There aren't enough comparable exams to show a trend.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
        }
    }
}

@Composable
private fun AcademicGuidanceCard(
    container: AppContainer,
    me: Me,
    query: Map<String, String>,
    subjects: List<JsonObject>,
    view: String,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val role = me.school?.role ?: me.role
    var guidance by remember(query) { mutableStateOf<JsonObject?>(null) }
    var guidanceBusy by remember { mutableStateOf(false) }
    var guidanceError by remember { mutableStateOf<String?>(null) }
    var completed by remember { mutableStateOf<List<Int>>(emptyList()) }
    var progressBusy by remember { mutableStateOf(false) }
    var progressError by remember { mutableStateOf<String?>(null) }

    fun generateGuidance() {
        guidanceBusy = true
        guidanceError = null
        scope.launch {
            try {
                val res = container.api.post(
                    "/academic-intelligence/guidance",
                    buildJsonObject { query.forEach { (k, v) -> put(k, v) } },
                ).jsonObject
                guidance = res
                completed = res.array("completed")?.mapNotNull { it.toString().toIntOrNull() }.orEmpty()
            } catch (e: Throwable) {
                guidanceError = e.friendlyMessage()
            } finally {
                guidanceBusy = false
            }
        }
    }

    val advice = guidance?.obj("advice")
    val planId = guidance?.string("plan_id")

    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = palette.accentInk)
            Spacer(Modifier.width(8.dp))
            Text(
                if (view == "analysis") "AI-generated recommendations" else "Weekly AI study plan",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.height(8.dp))
        guidanceError?.let { ErrorState(it, false) { generateGuidance() } }
        if (advice == null && guidanceError == null) {
            Button(
                enabled = !guidanceBusy,
                onClick = { generateGuidance() },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (guidanceBusy) "Generating guidance…" else "Generate AI guidance") }
        } else if (advice != null && view == "analysis") {
            Text(expandSubjectTokens(advice.nonBlank("summary").orEmpty(), subjects), style = MaterialTheme.typography.bodyMedium)
            val strengths = advice.array("strengths")?.map { expandSubjectTokens(it.toString().trim('"'), subjects) }.orEmpty()
            val priorities = advice.array("priorities")?.map { expandSubjectTokens(it.toString().trim('"'), subjects) }.orEmpty()
            if (strengths.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Strengths", style = MaterialTheme.typography.titleSmall)
                strengths.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            }
            if (priorities.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Study priorities", style = MaterialTheme.typography.titleSmall)
                priorities.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            }
            advice.obj("goals")?.let { goals ->
                Spacer(Modifier.height(8.dp))
                Text("Next examination goal: ${expandSubjectTokens(goals.nonBlank("short_term").orEmpty(), subjects)}", style = MaterialTheme.typography.bodySmall)
                Text("Long-term goal: ${expandSubjectTokens(goals.nonBlank("long_term").orEmpty(), subjects)}", style = MaterialTheme.typography.bodySmall)
            }
        } else if (advice != null && view == "plan") {
            val tasks = advice.objects("tasks")
            advice.obj("goals")?.let { goals ->
                Text("Next examination goal: ${expandSubjectTokens(goals.nonBlank("short_term").orEmpty(), subjects)}", style = MaterialTheme.typography.bodySmall)
                Text("Long-term goal: ${expandSubjectTokens(goals.nonBlank("long_term").orEmpty(), subjects)}", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))
            Text("${completed.size} of ${tasks.size} activities complete", style = MaterialTheme.typography.titleSmall)
            val ratio = if (tasks.isEmpty()) 0f else (completed.size.toFloat() / tasks.size.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = palette.accentInk,
                trackColor = palette.surfaceMuted,
            )
            val timeSummary = subjects.mapIndexedNotNull { idx, subj ->
                val mins = tasks.filter { (it.int("subject") ?: 0) == idx + 1 }.sumOf { it.int("minutes") ?: 0 }
                if (mins > 0) "${subj.nonBlank("name") ?: "Subject"} $mins min" else null
            }.joinToString(" · ")
            if (timeSummary.isNotBlank()) {
                Text("Weekly time by subject: $timeSummary", style = MaterialTheme.typography.labelSmall, color = palette.muted)
            }
            progressError?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(8.dp))
            AI_WEEKDAYS.forEachIndexed { dayIdx, dayName ->
                val dayTasks = tasks.mapIndexedNotNull { idx, t ->
                    if ((t.int("day") ?: 0) == dayIdx + 1) idx to t else null
                }
                if (dayTasks.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceMuted,
                        border = BorderStroke(1.dp, palette.line),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(dayName, style = MaterialTheme.typography.titleSmall)
                            dayTasks.forEach { (taskIdx, task) ->
                                val isChecked = completed.contains(taskIdx)
                                val subjName = subjects.getOrNull((task.int("subject") ?: 1) - 1)?.nonBlank("name") ?: "Subject"
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = isChecked,
                                        enabled = role == "student" && !progressBusy && !planId.isNullOrBlank(),
                                        onCheckedChange = { checked ->
                                            val pid = planId ?: return@Checkbox
                                            progressBusy = true
                                            progressError = null
                                            scope.launch {
                                                try {
                                                    container.repo.aiProgress(
                                                        buildJsonObject {
                                                            put("plan_id", pid)
                                                            put("task", taskIdx)
                                                            put("completed", checked)
                                                        },
                                                    )
                                                    completed = if (checked) (completed + taskIdx).distinct() else completed.filter { it != taskIdx }
                                                } catch (e: Throwable) {
                                                    progressError = e.friendlyMessage()
                                                } finally {
                                                    progressBusy = false
                                                }
                                            }
                                        },
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text("$subjName · ${task.int("minutes") ?: 0} min", style = MaterialTheme.typography.labelLarge)
                                        Text(expandSubjectTokens(task.nonBlank("activity").orEmpty(), subjects), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (view == "analysis" && (role == "parent" || role == "student")) {
        AcademicAssistantCard(container, query, subjects)
    }
}

@Composable
private fun AcademicAssistantCard(
    container: AppContainer,
    query: Map<String, String>,
    subjects: List<JsonObject>,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var question by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var conversation by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    fun submitQuestion(qText: String) {
        val trimmed = qText.trim()
        if (trimmed.length < 3 || busy) return
        busy = true
        error = null
        scope.launch {
            try {
                val res = container.repo.aiAssistant(
                    emptyMap(),
                    buildJsonObject {
                        query.forEach { (k, v) -> put(k, v) }
                        put("question", trimmed)
                    },
                )
                val ans = res.nonBlank("answer") ?: "No response."
                conversation = (conversation.takeLast(7) + (trimmed to ans))
                question = ""
            } catch (e: Throwable) {
                error = e.friendlyMessage()
            } finally {
                busy = false
            }
        }
    }

    SurfaceCard {
        Text("AI Academic Assistant", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AI_QUICK_QUESTIONS.forEach { preset ->
                AssistChip(
                    onClick = { question = preset },
                    label = { Text(preset, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = question,
                onValueChange = { if (it.length <= 500) question = it },
                label = { Text("Ask about this examination") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                enabled = !busy && question.trim().length >= 3,
                onClick = { submitQuestion(question) },
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask", tint = palette.accentInk)
            }
        }
        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall)
        }
        conversation.forEach { (q, a) ->
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.surfaceMuted,
                border = BorderStroke(1.dp, palette.line),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text(q, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(expandSubjectTokens(a, subjects), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
