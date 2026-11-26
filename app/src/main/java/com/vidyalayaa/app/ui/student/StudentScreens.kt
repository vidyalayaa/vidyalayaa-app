package com.vidyalayaa.app.ui.student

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
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Task
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.data.model.strings
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InfoRow
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.PersonAvatar
import com.vidyalayaa.app.ui.components.ProgressRow
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.homework.MaterialsScreen
import com.vidyalayaa.app.ui.results.AcademicStudentView
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatNumber
import com.vidyalayaa.app.util.pretty
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonObject

@Composable
fun StudentLearningScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
    initialTab: String = "learning",
) {
    val palette = MaterialTheme.brand
    var academics by remember { mutableStateOf<JsonObject?>(null) }
    var results by remember { mutableStateOf<JsonObject?>(null) }
    var profile by remember { mutableStateOf<JsonObject?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var refresh by remember { mutableIntStateOf(0) }
    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    var selectedMaterial by remember { mutableStateOf<Pair<String, String>?>(null) }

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

    if (selectedMaterial != null) {
        val (cid, sid) = selectedMaterial!!
        MaterialsScreen(
            container = container,
            me = me,
            nav = nav,
            presetClassId = cid,
            presetSubjectId = sid,
        )
        return
    }

    val student = profile?.obj("student")
    val school = profile?.obj("school")
    val classroom = academics?.objects("classes")?.firstOrNull()
    val enrollments = profile?.objects("enrollments").orEmpty()
    val fullName = listOfNotNull(student?.nonBlank("first_name"), student?.nonBlank("last_name"))
        .joinToString(" ").ifBlank { me.fullName }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("My learning", fullName)
        if (loading) {
            InlineLoading()
            return@Column
        }
        if (error != null) {
            ErrorState(error!!, offline) { refresh++ }
            return@Column
        }

        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PersonAvatar(
                        container = container,
                        kind = "student",
                        personId = student?.string("id") ?: me.id,
                        name = fullName,
                        revision = student?.nonBlank("profile_photo_id"),
                        size = 52.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(fullName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            listOfNotNull(student?.nonBlank("student_code"), school?.nonBlank("name")).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                        )
                    }
                    StatusBadge(student?.nonBlank("status") ?: "ACTIVE", positive = true)
                }
                val current = enrollments.firstOrNull { it["is_current"]?.toString() == "true" } ?: enrollments.firstOrNull()
                if (current != null) {
                    Spacer(Modifier.height(8.dp))
                    InfoRow(
                        "Class",
                        listOfNotNull(current.nonBlank("grade"), current.nonBlank("section")).joinToString(" ").ifBlank { "—" },
                    )
                    InfoRow("Roll number", current.nonBlank("roll_number") ?: "—")
                    InfoRow("Session", current.nonBlank("session_name") ?: "—")
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = tab == "learning",
                        onClick = { tab = "learning" },
                        label = { Text("Learning") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                    )
                    FilterChip(
                        selected = tab == "results",
                        onClick = { tab = "results" },
                        label = { Text("Results & AI") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                    )
                    FilterChip(
                        selected = tab == "profile",
                        onClick = { tab = "profile" },
                        label = { Text("Profile") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                    )
                }
            }

            when (tab) {
                "results" -> StudentResultsTab(container, me, results)
                "profile" -> StudentProfileSection(profile, enrollments)
                else -> {
                    SectionTitle("Current class")
                    if (classroom == null) {
                        EmptyState("No active class", "Your school has not enrolled you in a class yet.")
                    } else {
                        val cid = classroom.string("class_id") ?: classroom.string("id").orEmpty()
                        SurfaceCard {
                            Text(classroom.nonBlank("session_name") ?: "Current session", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Class teacher: ${classroom.nonBlank("class_teacher") ?: "—"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                            )
                        }
                        val subjects = classroom.objects("subjects")
                        SectionTitle("Subjects (${subjects.size})")
                        if (subjects.isEmpty()) {
                            EmptyState("No subjects published")
                        } else {
                            subjects.forEach { subject ->
                                val sid = subject.string("id").orEmpty()
                                SurfaceCard(
                                    onClick = if (cid.isNotBlank() && sid.isNotBlank()) ({ selectedMaterial = cid to sid }) else null,
                                ) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(subject.nonBlank("name") ?: "Subject", style = MaterialTheme.typography.titleMedium)
                                            val teachers = subject.strings("teachers")
                                            if (teachers.isNotEmpty()) {
                                                Text("Teacher: ${teachers.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                            }
                                            subject.nonBlank("code")?.let {
                                                Text("Subject code · $it", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                                            }
                                        }
                                        Text("Materials ›", color = palette.accentInk, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }

                        val summary = results?.obj("summary")
                        if (summary != null) {
                            SectionTitle("Latest results")
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatTile("Average", summary.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—", accent = palette.accentSoft, modifier = Modifier.weight(1f))
                                StatTile("Exams", summary.int("examinations")?.toString() ?: "—", modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    SectionTitle("Quick links")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickLink("Homework", Icons.Filled.Task, Modifier.weight(1f)) { nav.navigate("homework") }
                        QuickLink("Timetable", Icons.Filled.CalendarMonth, Modifier.weight(1f)) { nav.navigate("timetable") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickLink("Materials", Icons.Filled.Book, Modifier.weight(1f)) { nav.navigate("materials") }
                        QuickLink("Alerts", Icons.Filled.Notifications, Modifier.weight(1f)) { nav.navigate("notifications") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentResultsTab(container: AppContainer, me: Me, results: JsonObject?) {
    val palette = MaterialTheme.brand
    var browseAll by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(!browseAll, { browseAll = false }, { Text("Report cards & AI plan") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent))
        FilterChip(browseAll, { browseAll = true }, { Text("All marks history") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent))
    }

    if (!browseAll) {
        AcademicStudentView(container = container, me = me)
    } else {
        val rows = results?.objects("data").orEmpty()
        val summary = results?.obj("summary")
        val subjects = results?.objects("subject_chart").orEmpty()
        if (summary != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Average", summary.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—", accent = palette.accentSoft, modifier = Modifier.weight(1f))
                StatTile("Examinations", summary.int("examinations")?.toString() ?: "—", modifier = Modifier.weight(1f))
            }
        }
        if (subjects.isNotEmpty()) {
            SectionTitle("By subject")
            SurfaceCard {
                subjects.forEach { pt ->
                    ProgressRow(pt.nonBlank("name") ?: "Subject", pt.double("percentage") ?: 0.0, 100.0, pt.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—")
                }
            }
        }
        SectionTitle("Published marks")
        if (rows.isEmpty()) EmptyState("No results published yet")
        rows.forEach { row ->
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(row.nonBlank("subject") ?: "Subject", style = MaterialTheme.typography.titleSmall)
                        Text("${row.nonBlank("examination") ?: ""} · ${formatDate(row.nonBlank("result_date") ?: row.nonBlank("exam_date"))}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        row.nonBlank("remarks")?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
                    }
                    Text("${formatNumber(row.double("score") ?: 0.0)} / ${formatNumber(row.double("max_score") ?: 0.0)}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StudentProfileSection(profile: JsonObject?, enrollments: List<JsonObject>) {
    val palette = MaterialTheme.brand
    val student = profile?.obj("student")
    val school = profile?.obj("school")
    val contact = profile?.obj("contact") ?: student?.obj("contact")
    val guardians = profile?.objects("guardians").orEmpty()
    SurfaceCard {
        Text("Student record", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        InfoRow("Student code", student?.nonBlank("student_code") ?: "—")
        InfoRow("Date of birth", formatDate(student?.nonBlank("date_of_birth")))
        InfoRow("Gender", (student?.nonBlank("gender") ?: "—").pretty())
        InfoRow("Email", student?.nonBlank("email") ?: "—")
        InfoRow("Phone", contact?.nonBlank("contact_phone") ?: "—")
        InfoRow("Address", contact?.nonBlank("address") ?: "—")
        InfoRow("Status", (student?.nonBlank("status") ?: "—").pretty())
        InfoRow("School", school?.nonBlank("name") ?: "—")
        InfoRow("School code", school?.nonBlank("school_code") ?: "—")
    }
    SectionTitle("Enrollment history")
    if (enrollments.isEmpty()) EmptyState("No enrollments")
    enrollments.forEach { item ->
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Class ${item.nonBlank("grade") ?: ""} · Section ${item.nonBlank("section") ?: ""}", style = MaterialTheme.typography.titleSmall)
                    Text(item.nonBlank("session_name").orEmpty(), style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    Text(
                        formatDate(item.nonBlank("starts_on")) + (item.nonBlank("ends_on")?.let { " – " + formatDate(it) } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                StatusBadge(item.nonBlank("status") ?: "—", positive = item.nonBlank("status") == "ACTIVE")
            }
        }
    }
    SectionTitle("Guardians")
    if (guardians.isEmpty()) EmptyState("No guardians linked")
    guardians.forEach { guardian ->
        SurfaceCard {
            Text(guardian.nonBlank("full_name") ?: "Guardian", style = MaterialTheme.typography.titleSmall)
            Text(
                listOfNotNull(guardian.nonBlank("relationship")?.pretty(), guardian.nonBlank("email"), guardian.nonBlank("phone")).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
            )
            if (guardian["is_primary_contact"]?.toString() == "true") {
                Spacer(Modifier.height(4.dp))
                StatusBadge("Primary contact", positive = true)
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
    val palette = MaterialTheme.brand
    Surface(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.line),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.accentSoft,
                modifier = Modifier.size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.accentInk)
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}
