package com.vidyalayaa.app.ui.student

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Task
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.vidyalayaa.app.data.model.strings
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InfoRow
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.ProgressRow
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.theme.Lime
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatNumber
import com.vidyalayaa.app.util.initials
import com.vidyalayaa.app.util.pretty
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonObject

@Composable
fun StudentLearningScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var academics by remember { mutableStateOf<JsonObject?>(null) }
    var results by remember { mutableStateOf<JsonObject?>(null) }
    var profile by remember { mutableStateOf<JsonObject?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var refresh by remember { mutableStateOf(0) }
    var tab by remember { mutableStateOf("learning") }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            coroutineScope {
                val a = async { container.repo.studentAcademics() }
                val r = async { runCatching { container.repo.studentResults() }.getOrNull() }
                val p = async { runCatching { container.repo.studentProfile() }.getOrNull() }
                academics = a.await()
                results = r.await()
                profile = p.await()
            }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val student = profile?.obj("student")
    val school = profile?.obj("school")
    val classroom = academics?.objects("classes")?.firstOrNull()
    val enrollments = profile?.objects("enrollments").orEmpty()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading(
            "My learning",
            listOfNotNull(
                student?.nonBlank("first_name"),
                student?.nonBlank("last_name"),
            ).joinToString(" ").ifBlank { "Your classes and progress" },
        )
        if (loading) {
            InlineLoading()
            return@Column
        }
        if (error != null) {
            ErrorState(error!!, offline) { refresh++ }
            return@Column
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(50.dp).background(Lime, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            listOfNotNull(student?.nonBlank("first_name"), student?.nonBlank("last_name"))
                                .joinToString(" ").ifBlank { me.fullName }.initials(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            listOfNotNull(student?.nonBlank("first_name"), student?.nonBlank("last_name"))
                                .joinToString(" ").ifBlank { me.fullName },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            listOfNotNull(
                                student?.nonBlank("student_code"),
                                school?.nonBlank("name"),
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    StatusBadge(student?.nonBlank("status") ?: "ACTIVE", true)
                }
                val current = enrollments.firstOrNull { it["is_current"]?.toString() == "true" }
                    ?: enrollments.firstOrNull()
                if (current != null) {
                    Spacer(Modifier.height(8.dp))
                    InfoRow(
                        "Class",
                        listOfNotNull(current.nonBlank("grade"), current.nonBlank("section"))
                            .joinToString(" ").ifBlank { "—" },
                    )
                    InfoRow("Roll number", current.nonBlank("roll_number") ?: "—")
                    InfoRow("Session", current.nonBlank("session_name") ?: "—")
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(tab == "learning", { tab = "learning" }, { Text("Learning") })
                    FilterChip(tab == "results", { tab = "results" }, { Text("Results") })
                    FilterChip(tab == "profile", { tab = "profile" }, { Text("Profile") })
                }
            }

            when (tab) {
                "results" -> StudentResults(results, nav)
                "profile" -> StudentProfile(profile, enrollments)
                else -> {
                    SectionTitle("Current class")
                    if (classroom == null) {
                        EmptyState("No active class", "Your school has not enrolled you in a class yet.")
                    } else {
                        SurfaceCard {
                            Text(
                                classroom.nonBlank("session_name") ?: "Current session",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                "Class teacher " + (classroom.nonBlank("class_teacher") ?: "—"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val subjects = classroom.objects("subjects")
                        SectionTitle("Subjects")
                        if (subjects.isEmpty()) {
                            EmptyState("No subjects published")
                        } else {
                            SurfaceCard {
                                subjects.forEach { subject ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                subject.nonBlank("name") ?: "Subject",
                                                style = MaterialTheme.typography.bodyLarge,
                                            )
                                            val teachers = subject.strings("teachers")
                                            if (teachers.isNotEmpty()) {
                                                Text(
                                                    teachers.joinToString(", "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Text(
                                            subject.nonBlank("code") ?: "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        val summary = results?.obj("summary")
                        if (summary != null) {
                            SectionTitle("Latest results")
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatTile(
                                    "Average",
                                    summary.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—",
                                    accent = Lime,
                                    modifier = Modifier.weight(1f),
                                )
                                StatTile(
                                    "Exams",
                                    summary.int("examinations")?.toString() ?: "—",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    SectionTitle("Quick links")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickLink("Homework", Icons.Filled.Task, Modifier.weight(1f)) {
                            nav.navigate("homework")
                        }
                        QuickLink("Timetable", Icons.Filled.CalendarMonth, Modifier.weight(1f)) {
                            nav.navigate("timetable")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickLink("Materials", Icons.Filled.Person, Modifier.weight(1f)) {
                            nav.navigate("materials")
                        }
                        QuickLink("Alerts", Icons.Filled.Notifications, Modifier.weight(1f)) {
                            nav.navigate("notifications")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentResults(results: JsonObject?, nav: NavHostController) {
    val rows = results?.objects("data").orEmpty()
    val summary = results?.obj("summary")
    val subjects = results?.objects("subject_chart").orEmpty()
    if (summary != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                "Average",
                summary.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—",
                accent = Lime,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                "Examinations",
                summary.int("examinations")?.toString() ?: "—",
                modifier = Modifier.weight(1f),
            )
        }
    }
    if (subjects.isNotEmpty()) {
        SectionTitle("By subject")
        SurfaceCard {
            subjects.forEach { point ->
                ProgressRow(
                    point.nonBlank("name") ?: "Subject",
                    point.double("percentage") ?: 0.0,
                    100.0,
                    point.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—",
                )
            }
        }
    }
    SectionTitle("Published marks")
    if (rows.isEmpty()) EmptyState("No results published yet")
    rows.forEach { row ->
        SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.nonBlank("subject") ?: "Subject", style = MaterialTheme.typography.titleMedium)
                    Text(
                        row.nonBlank("examination") ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        formatDate(row.nonBlank("result_date") ?: row.nonBlank("exam_date")),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    row.nonBlank("remarks")?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
                }
                Text(
                    "${formatNumber(row.double("score") ?: 0.0)} / ${formatNumber(row.double("max_score") ?: 0.0)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
    TextButton(onClick = { nav.navigate("timetable") }) { Text("Open timetable") }
}

@Composable
private fun StudentProfile(profile: JsonObject?, enrollments: List<JsonObject>) {
    val student = profile?.obj("student")
    val school = profile?.obj("school")
    val guardians = profile?.objects("guardians").orEmpty()
    SurfaceCard {
        Text("Student record", style = MaterialTheme.typography.titleMedium)
        InfoRow("Student code", student?.nonBlank("student_code") ?: "—")
        InfoRow("Date of birth", formatDate(student?.nonBlank("date_of_birth")))
        InfoRow("Gender", (student?.nonBlank("gender") ?: "—").pretty())
        InfoRow("Email", student?.nonBlank("email") ?: "—")
        InfoRow("Status", (student?.nonBlank("status") ?: "—").pretty())
        InfoRow("School", school?.nonBlank("name") ?: "—")
        InfoRow("School code", school?.nonBlank("school_code") ?: "—")
    }
    SectionTitle("Enrollment history")
    if (enrollments.isEmpty()) EmptyState("No enrollments")
    enrollments.forEach { item ->
        SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        listOfNotNull(item.nonBlank("grade"), item.nonBlank("section")).joinToString(" "),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        item.nonBlank("session_name") ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        formatDate(item.nonBlank("starts_on")) +
                            (item.nonBlank("ends_on")?.let { " – " + formatDate(it) } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                StatusBadge(item.nonBlank("status") ?: "—", item.nonBlank("status") == "ACTIVE")
            }
        }
    }
    SectionTitle("Guardians")
    if (guardians.isEmpty()) EmptyState("No guardians linked")
    guardians.forEach { guardian ->
        SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
            Text(guardian.nonBlank("full_name") ?: "Guardian", style = MaterialTheme.typography.titleMedium)
            Text(
                listOfNotNull(
                    guardian.nonBlank("relationship")?.pretty(),
                    guardian.nonBlank("email"),
                    guardian.nonBlank("phone"),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (guardian["is_primary_contact"]?.toString() == "true") {
                StatusBadge("Primary contact", true)
            }
        }
    }
}

@Composable
private fun QuickLink(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(28.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
