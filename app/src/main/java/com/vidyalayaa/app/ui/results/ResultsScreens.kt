package com.vidyalayaa.app.ui.results

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.double
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.data.model.strings
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InfoRow
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LoadState
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.ProgressRow
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatNumber
import com.vidyalayaa.app.util.pretty
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Composable
fun ResultsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var sessions by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var sessionId by remember { mutableStateOf<String?>(null) }
    var exams by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedExam by remember { mutableStateOf<String?>(null) }
    var roster by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var rosterLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            sessions = container.repo.lookup("academic_sessions")
            if (sessionId == null) {
                sessionId = sessions.firstOrNull {
                    it["is_current"]?.toString() == "true"
                }?.string("id") ?: sessions.firstOrNull()?.string("id")
            }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(sessionId) {
        val id = sessionId ?: return@LaunchedEffect
        loading = true
        error = null
        try {
            exams = container.repo.examinations(mapOf("session_id" to id)).objects("data")
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(selectedExam) {
        val exam = selectedExam ?: return@LaunchedEffect
        rosterLoading = true
        try {
            roster = container.repo.examStudents(exam).objects("data")
        } catch (e: Throwable) {
            error = e.friendlyMessage()
        } finally {
            rosterLoading = false
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("Results", "Official examinations and published marks")
        if (loading) {
            InlineLoading()
        } else if (error != null) {
            ErrorState(error!!, offline) { refresh++ }
        } else {
            Column(Modifier.padding(horizontal = 20.dp)) {
                if (sessions.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sessions.take(4).forEach { session ->
                            FilterChip(
                                selected = session.string("id") == sessionId,
                                onClick = {
                                    val id = session.string("id") ?: return@FilterChip
                                    sessionId = id
                                    selectedExam = null
                                    roster = emptyList()
                                },
                                label = { Text(session.nonBlank("name") ?: "Session") },
                            )
                        }
                    }
                }
                SectionTitle("Examinations")
                if (exams.isEmpty()) {
                    EmptyState("No published exams", "Results appear after marks are published.")
                }
                exams.forEach { exam ->
                    val id = exam.string("id").orEmpty()
                    SurfaceCard(
                        modifier = Modifier.padding(bottom = 6.dp),
                        onClick = { selectedExam = if (selectedExam == id) null else id },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    exam.nonBlank("name") ?: "Examination",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    listOfNotNull(
                                        exam.nonBlank("grade")?.let {
                                            it + " " + (exam.nonBlank("section") ?: "")
                                        },
                                        exam.nonBlank("exam_type")?.pretty(),
                                        exam.nonBlank("subject_name"),
                                        exam.nonBlank("starts_on")?.let { formatDate(it) },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusBadge(exam.nonBlank("status") ?: "PUBLISHED", true)
                        }
                        if (selectedExam == id) {
                            Spacer(Modifier.height(8.dp))
                            if (rosterLoading) InlineLoading()
                            else if (roster.isEmpty()) {
                                Text("No marks recorded.", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                roster.forEach { row ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                row.nonBlank("student_name") ?: row.nonBlank("name")
                                                    ?: listOfNotNull(row.nonBlank("first_name"), row.nonBlank("last_name")).joinToString(" "),
                                                style = MaterialTheme.typography.bodyLarge,
                                                maxLines = 1,
                                            )
                                            Text(
                                                row.nonBlank("student_code").orEmpty(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                row.double("percentage")?.let { "${formatNumber(it)}%" }
                                                    ?: row.double("score")?.let { formatNumber(it) } ?: "—",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            row.nonBlank("grade_letter")?.let {
                                                Text(it, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        TextButton(onClick = {
                                            val studentId = row.nonBlank("student_id")
                                                ?: row.nonBlank("id") ?: return@TextButton
                                            nav.navigate("result-student/$id/$studentId")
                                        }) { Text("View") }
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
fun ResultStudentScreen(
    container: AppContainer,
    examId: String,
    studentId: String,
    nav: NavHostController,
) {
    var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var refresh by remember { mutableStateOf(0) }
    LaunchedEffect(examId, studentId, refresh) {
        state = LoadState.Loading
        try {
            state = LoadState.Ready(container.repo.examStudent(examId, studentId))
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("Report card", "Published examination result", onBack = { nav.popBackStack() })
        when (val current = state) {
            LoadState.Loading -> InlineLoading()
            is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
            is LoadState.Ready -> {
                val value = current.value
                val exam = value.obj("exam")
                val student = value.obj("student")
                Column(Modifier.padding(horizontal = 20.dp)) {
                    SurfaceCard {
                        Text(
                            student?.nonBlank("name") ?: "Student",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            exam?.nonBlank("name") ?: "Examination",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile(
                                "Percentage",
                                student?.double("percentage")?.let { "${formatNumber(it)}%" }
                                    ?: value.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                "Grade",
                                value.nonBlank("grade") ?: student?.nonBlank("grade") ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        InfoRow("School", value.nonBlank("school_name") ?: "—")
                        InfoRow("Status", (value.nonBlank("status") ?: "—").pretty())
                        InfoRow("Maximum", value.nonBlank("recorded_maximum") ?: "—")
                        student?.nonBlank("rank")?.let { InfoRow("Rank", it) }
                    }
                    SectionTitle("Subjects")
                    val subjects = value.objects("subjects")
                    if (subjects.isEmpty()) EmptyState("No subject marks")
                    subjects.forEach { subject ->
                        SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(subject.nonBlank("name") ?: "Subject", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${formatNumber(subject.double("score") ?: 0.0)} / ${formatNumber(subject.double("max") ?: subject.double("max_score") ?: 0.0)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    subject.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.width(8.dp))
                                StatusBadge(subject.nonBlank("grade") ?: "—")
                            }
                            subject.nonBlank("remarks")?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IntelligenceScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var selection by remember { mutableStateOf<JsonObject?>(null) }
    var studentId by remember { mutableStateOf<String?>(null) }
    var examId by remember { mutableStateOf<String?>(null) }
    var performance by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var plan by remember { mutableStateOf<JsonObject?>(null) }
    var planBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        runCatching { container.repo.intelligenceSelection() }.getOrNull()?.let { value ->
            selection = value
            val students = value.objects("students")
            studentId = students.firstOrNull()?.string("id")
        }
    }

    LaunchedEffect(studentId, examId, refresh) {
        val id = studentId ?: return@LaunchedEffect
        performance = LoadState.Loading
        try {
            performance = LoadState.Ready(
                container.repo.intelligence(
                    buildMap {
                        put("student_id", id)
                        examId?.let { put("exam_id", it) }
                    },
                ),
            )
        } catch (e: Throwable) {
            performance = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("Academic intelligence", "Evidence-based performance and study plans")
        val exams = selection?.objects("exams").orEmpty()
        val students = selection?.objects("students").orEmpty()
        if (students.size > 1) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .horizontalScrollCompat(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                students.take(12).forEach { student ->
                    FilterChip(
                        selected = student.string("id") == studentId,
                        onClick = {
                            studentId = student.string("id")
                            plan = null
                        },
                        label = { Text(student.nonBlank("name") ?: "Student") },
                    )
                }
            }
        }
        if (exams.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).horizontalScrollCompat(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = examId == null,
                    onClick = { examId = null },
                    label = { Text("Latest") },
                )
                exams.take(8).forEach { exam ->
                    FilterChip(
                        selected = exam.string("id") == examId,
                        onClick = { examId = exam.string("id") },
                        label = { Text(exam.nonBlank("name") ?: "Exam") },
                    )
                }
            }
        }
        when (val current = performance) {
            LoadState.Loading -> InlineLoading()
            is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
            is LoadState.Ready -> {
                val value = current.value
                val profile = value.obj("profile")
                val report = value.obj("report")
                val student = report?.obj("student")
                Column(Modifier.padding(horizontal = 20.dp)) {
                    SurfaceCard {
                        Text(
                            profile?.nonBlank("name") ?: "Learner",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            report?.obj("exam")?.nonBlank("name") ?: "Latest published results",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile(
                                "Result",
                                (student?.double("percentage") ?: report?.double("percentage") ?: 0.0)
                                    .let { "${formatNumber(it)}%" },
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                "Status",
                                (report?.nonBlank("status") ?: student?.nonBlank("status") ?: "—").pretty(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    SectionTitle("Subject performance")
                    val subjects = value.objects("subjects")
                    if (subjects.isEmpty()) EmptyState("No published marks")
                    SurfaceCard {
                        subjects.forEach { subject ->
                            ProgressRow(
                                subject.nonBlank("name") ?: "Subject",
                                subject.double("percentage") ?: 0.0,
                                100.0,
                                subject.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—",
                            )
                            val trend = subject.double("trend") ?: subject.double("change")
                            if (trend != null && trend != 0.0) {
                                Text(
                                    (if (trend > 0) "+" else "") + formatNumber(trend) + " points",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (trend >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                    val history = report?.objects("history").orEmpty()
                    if (history.isNotEmpty()) {
                        SectionTitle("Trend")
                        SurfaceCard {
                            history.takeLast(8).forEach { point ->
                                InfoRow(
                                    point.nonBlank("name") ?: point.nonBlank("date") ?: "Exam",
                                    point.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—",
                                )
                            }
                        }
                    }
                    SectionTitle("Study plan")
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(
                        onClick = {
                            val id = studentId ?: return@Button
                            planBusy = true
                            error = null
                            scope.launch {
                                try {
                                    plan = container.repo.guidance(
                                        buildMap { put("student_id", id); examId?.let { put("exam_id", it) } },
                                        buildJsonObject {
                                            put("student_id", id)
                                            examId?.let { put("exam_id", it) }
                                        },
                                    )
                                } catch (e: Throwable) {
                                    error = e.friendlyMessage()
                                } finally {
                                    planBusy = false
                                }
                            }
                        },
                        enabled = !planBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (planBusy) CircularProgressIndicator(Modifier.height(18.dp), strokeWidth = 2.dp)
                        else Text(if (plan == null) "Generate study plan" else "Refresh study plan")
                    }
                    val planValue = plan
                    if (planValue != null) {
                        Spacer(Modifier.height(10.dp))
                        SurfaceCard {
                            Text(planValue.nonBlank("summary") ?: "Study plan", style = MaterialTheme.typography.titleMedium)
                            val strengths = planValue.strings("strengths")
                            if (strengths.isNotEmpty()) {
                                Text("Strengths", style = MaterialTheme.typography.labelLarge)
                                strengths.forEach { Text("• $it") }
                            }
                            val priorities = planValue.strings("priorities")
                            if (priorities.isNotEmpty()) {
                                Text("Priorities", style = MaterialTheme.typography.labelLarge)
                                priorities.forEach { Text("• $it") }
                            }
                            val tasks = planValue.objects("tasks")
                            if (tasks.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Weekly tasks", style = MaterialTheme.typography.labelLarge)
                                tasks.forEach { task ->
                                    Text(
                                        "Day ${task.int("day") ?: 1} · ${task.int("minutes") ?: 0} min · " +
                                            (task.nonBlank("activity") ?: ""),
                                        style = MaterialTheme.typography.bodyMedium,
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

@Composable
private fun Modifier.horizontalScrollCompat(): Modifier {
    val state = rememberScrollState()
    return this.then(Modifier.horizontalScroll(state))
}
