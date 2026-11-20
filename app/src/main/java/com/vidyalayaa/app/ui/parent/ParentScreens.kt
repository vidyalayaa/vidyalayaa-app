package com.vidyalayaa.app.ui.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.array
import com.vidyalayaa.app.data.model.double
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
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
import com.vidyalayaa.app.util.formatDateTime
import com.vidyalayaa.app.util.formatMoney
import com.vidyalayaa.app.util.formatNumber
import com.vidyalayaa.app.util.formatTime
import com.vidyalayaa.app.util.isoDaysAgo
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.todayIso
import com.vidyalayaa.app.util.weekdayName
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

private val parentTabs = listOf(
    "profile" to "Profile",
    "attendance" to "Attendance",
    "results" to "Results",
    "fees" to "Fees",
    "payments" to "Payments",
    "homework" to "Homework",
    "timetable" to "Timetable",
    "calendar" to "Calendar",
    "academics" to "Academics",
    "announcements" to "Notices",
    "notifications" to "Alerts",
    "corrections" to "Corrections",
    "reports" to "Reports",
)

@Composable
fun ParentSectionScreen(
    container: AppContainer,
    me: Me,
    childId: String,
    section: String,
    nav: NavHostController,
) {
    var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(childId, section, refresh) {
        state = LoadState.Loading
        try {
            val value = when (section) {
                "profile" -> container.repo.parentProfile(childId)
                "attendance" -> container.repo.parentSection(
                    childId, "attendance",
                    mapOf("from" to isoDaysAgo(30), "to" to todayIso()),
                )
                "results" -> container.repo.parentSection(
                    childId, "results",
                    mapOf("from" to isoDaysAgo(180), "to" to todayIso()),
                )
                "calendar" -> container.repo.parentSection(
                    childId, "calendar/events",
                    mapOf("from" to isoDaysAgo(7), "to" to com.vidyalayaa.app.util.isoDaysAhead(45)),
                )
                "timetable" -> run {
                    val classes = container.repo.parentSection(childId, "timetable/classes")
                    val first = classes.objects("data").firstOrNull()
                    if (first == null) JsonObject(emptyMap()) else {
                        val classId = first.string("id").orEmpty()
                        container.repo.parentSection(childId, "timetable/classes/$classId/entries")
                    }
                }
                else -> container.repo.parentSection(childId, section)
            }
            state = LoadState.Ready(value)
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    Column(Modifier.fillMaxSize()) {
        PageHeading(
            (parentTabs.firstOrNull { it.first == section }?.second ?: section.pretty()),
            "Family workspace",
            onBack = { nav.popBackStack() },
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            parentTabs.forEach { (key, label) ->
                FilterChip(
                    selected = key == section,
                    onClick = { if (key != section) nav.navigate("parent-section/$childId/$key") { launchSingleTop = true } },
                    label = { Text(label) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        when (val current = state) {
            LoadState.Loading -> InlineLoading()
            is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
            is LoadState.Ready -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp).padding(bottom = 32.dp),
            ) {
                when (section) {
                    "profile" -> ProfileSection(current.value)
                    "attendance" -> AttendanceSection(current.value)
                    "results" -> ResultsSection(current.value)
                    "fees" -> FeesSection(current.value)
                    "calendar" -> CalendarSection(current.value)
                    "timetable" -> TimetableSection(current.value)
                    else -> RecordsSection(section, current.value)
                }
            }
        }
    }
}

@Composable
private fun ProfileSection(value: JsonObject) {
    val student = value.obj("student") ?: value
    val parent = value.obj("parent")
    SurfaceCard {
        Text(
            listOfNotNull(student.nonBlank("first_name"), student.nonBlank("last_name"))
                .joinToString(" ").ifBlank { "Student" },
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            listOfNotNull(student.nonBlank("grade"), student.nonBlank("section"))
                .joinToString(" ").ifBlank { "No active class" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        InfoRow("Student code", student.nonBlank("student_code") ?: "—")
        InfoRow("Date of birth", formatDate(student.nonBlank("date_of_birth")))
        InfoRow("Gender", (student.nonBlank("gender") ?: "—").pretty())
        InfoRow("Status", (student.nonBlank("status") ?: "—").pretty())
        InfoRow("Session", student.nonBlank("session_name") ?: "—")
        InfoRow("Roll number", student.nonBlank("roll_number") ?: "—")
        InfoRow("Class teacher", student.nonBlank("class_teacher") ?: "—")
    }
    if (parent != null) {
        Spacer(Modifier.height(12.dp))
        SurfaceCard {
            Text("Your contact details", style = MaterialTheme.typography.titleMedium)
            InfoRow("Name", parent.nonBlank("full_name") ?: "—")
            InfoRow("Email", parent.nonBlank("email") ?: "—")
            InfoRow("Phone", parent.nonBlank("phone") ?: "—")
        }
    }
}

@Composable
private fun AttendanceSection(value: JsonObject) {
    val summary = value.obj("summary")
    val rows = value.objects("data")
    if (summary != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                "Attendance",
                summary.double("attendance_percentage")?.let { "${formatNumber(it)}%" } ?: "—",
                accent = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                "Present",
                summary.int("present_days")?.toString() ?: "—",
                hint = "${summary.int("school_days") ?: 0} school days",
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Absent", summary.int("absent_days")?.toString() ?: "—", modifier = Modifier.weight(1f))
            StatTile("Late", summary.int("late_days")?.toString() ?: "—", modifier = Modifier.weight(1f))
        }
    }
    SectionTitle("Daily records")
    if (rows.isEmpty()) EmptyState("No attendance in this period")
    rows.forEach { row ->
        SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(formatDate(row.nonBlank("attendance_date")), style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOfNotNull(
                            row.nonBlank("first_arrival_at")?.let { "In " + formatTime(it) },
                            row.nonBlank("last_departure_at")?.let { "Out " + formatTime(it) },
                        ).joinToString(" · ").ifBlank { row.nonBlank("day_note") ?: "" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusBadge(
                    row.nonBlank("attendance_status") ?: "—",
                    positive = row.nonBlank("attendance_status") == "PRESENT",
                )
            }
        }
    }
}

@Composable
private fun ResultsSection(value: JsonObject) {
    val rows = value.objects("data")
    val summary = value.obj("summary")
    val subjectChart = value.objects("subject_chart")
    if (summary != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                "Overall",
                summary.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—",
                modifier = Modifier.weight(1f),
            )
            StatTile(
                "Examinations",
                summary.int("examinations")?.toString() ?: "—",
                modifier = Modifier.weight(1f),
            )
        }
    }
    if (subjectChart.isNotEmpty()) {
        SectionTitle("By subject")
        SurfaceCard {
            subjectChart.forEach { point ->
                ProgressRow(
                    point.nonBlank("name") ?: "Subject",
                    point.double("percentage") ?: 0.0,
                    100.0,
                    point.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—",
                )
            }
        }
    }
    SectionTitle("Marks")
    if (rows.isEmpty()) EmptyState("No published results yet")
    rows.forEach { row ->
        SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(
                        row.nonBlank("subject") ?: "Subject",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        row.nonBlank("examination") ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    row.nonBlank("remarks")?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                    Text(
                        "${formatNumber(row.double("score") ?: 0.0)} / ${formatNumber(row.double("max_score") ?: 0.0)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        formatDate(row.nonBlank("exam_date")),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeesSection(value: JsonObject) {
    val rows = value.objects("data")
    val totalDue = rows.sumOf { it.double("amount_due") ?: 0.0 }
    val totalPaid = rows.sumOf { it.double("amount_paid") ?: 0.0 }
    val balance = rows.sumOf { it.double("balance") ?: 0.0 }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile("Billed", formatMoney(totalDue), modifier = Modifier.weight(1f))
        StatTile("Paid", formatMoney(totalPaid), accent = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    SurfaceCard {
        Text("Balance", style = MaterialTheme.typography.labelLarge)
        Text(
            formatMoney(balance),
            style = MaterialTheme.typography.headlineMedium,
            color = if (balance > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
    SectionTitle("Fee records")
    if (rows.isEmpty()) EmptyState("No fee records")
    rows.forEach { row ->
        SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(row.nonBlank("fee_type") ?: "Fee", style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOfNotNull(
                            row.nonBlank("installment_label"),
                            row.nonBlank("academic_year"),
                            row.nonBlank("due_on")?.let { "Due " + formatDate(it) },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Paid ${formatMoney(row.double("amount_paid") ?: 0.0, row.nonBlank("currency"))} of ${formatMoney(row.double("amount_due") ?: 0.0, row.nonBlank("currency"))}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                StatusBadge(
                    row.nonBlank("status") ?: "—",
                    positive = row.nonBlank("status") == "PAID",
                )
            }
        }
    }
}

@Composable
private fun CalendarSection(value: JsonObject) {
    val rows = value.objects("data")
    if (rows.isEmpty()) EmptyState("No calendar events in this period")
    rows.forEach { row ->
        SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(row.nonBlank("label") ?: row.nonBlank("title") ?: "Event", style = MaterialTheme.typography.titleMedium)
                    Text(
                        formatDate(row.nonBlank("on_date")) +
                            (row.nonBlank("ends_on")?.takeIf { it != row.nonBlank("on_date") }?.let { " – " + formatDate(it) } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    row.nonBlank("description")?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
                StatusBadge(row.nonBlank("kind") ?: "EVENT")
            }
        }
    }
}

@Composable
private fun TimetableSection(value: JsonObject) {
    val rows = value.objects("data")
    if (rows.isEmpty()) EmptyState("No timetable published")
    rows.groupBy { it.int("weekday") ?: 1 }.toSortedMap().forEach { (day, entries) ->
        SectionTitle(weekdayName(day - 1))
        SurfaceCard {
            entries.forEach { entry ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            entry.nonBlank("subject_label") ?: entry.nonBlank("subject_name") ?: "Subject",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            listOfNotNull(entry.nonBlank("teacher_label"), entry.nonBlank("room")?.let { "Room $it" })
                                .joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "${formatTime(entry.nonBlank("starts_at"))} – ${formatTime(entry.nonBlank("ends_at"))}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordsSection(section: String, value: JsonObject) {
    val rows = value.objects("data")
    if (rows.isEmpty()) {
        EmptyState("Nothing here yet")
        return
    }
    rows.forEach { row ->
        SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
            when (section) {
                "payments" -> {
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text(row.nonBlank("receipt_no") ?: "Payment", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Paid " + formatMoney(row.double("amount") ?: 0.0, row.nonBlank("currency")) +
                                    " · " + formatDate(row.nonBlank("payment_date")),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                (row.nonBlank("payment_method") ?: "").pretty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusBadge(row.nonBlank("status") ?: "PAID", row.nonBlank("status") != "REVERSED")
                    }
                }
                "homework" -> {
                    Text(row.nonBlank("title") ?: "Homework", style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOfNotNull(row.nonBlank("subject"), row.nonBlank("kind")?.pretty(), row.nonBlank("due_at")?.let { "Due " + formatDateTime(it) })
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    row.nonBlank("body")?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
                "announcements" -> {
                    Text(row.nonBlank("title") ?: "Announcement", style = MaterialTheme.typography.titleMedium)
                    Text(formatDateTime(row.nonBlank("published_at")), style = MaterialTheme.typography.labelSmall)
                    Text(row.nonBlank("body").orEmpty(), style = MaterialTheme.typography.bodyMedium)
                }
                "notifications" -> {
                    Text(row.nonBlank("title") ?: row.nonBlank("kind")?.pretty() ?: "Update", style = MaterialTheme.typography.titleMedium)
                    Text(row.nonBlank("body").orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    Text(formatDateTime(row.nonBlank("created_at")), style = MaterialTheme.typography.labelSmall)
                }
                "corrections" -> {
                    Text("Correction · " + formatDate(row.nonBlank("attendance_date")), style = MaterialTheme.typography.titleMedium)
                    Text(row.nonBlank("reason").orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Requested " + (row.nonBlank("requested_status") ?: "").pretty(),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    StatusBadge(row.nonBlank("status") ?: "PENDING")
                }
                "reports" -> {
                    Text((row.nonBlank("kind") ?: "Report").pretty(), style = MaterialTheme.typography.titleMedium)
                    Text(
                        (row.nonBlank("status") ?: "").pretty() + " · " + row.nonBlank("format").orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(formatDateTime(row.nonBlank("created_at")), style = MaterialTheme.typography.labelSmall)
                }
                "academics" -> {
                    Text(row.nonBlank("subject") ?: "Subject", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Teacher " + (row.nonBlank("teacher") ?: "—"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> {
                    Text(
                        row.nonBlank("title") ?: row.nonBlank("name") ?: row.nonBlank("label") ?: "Record",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    row.entries.take(5).forEach { (key, entry) ->
                        if (key == "id" || entry is JsonObject || entry is JsonArray) return@forEach
                        val text = runCatching { entry.jsonPrimitive.content }.getOrNull().orEmpty()
                        if (text.isNotBlank() && text != "null") InfoRow(key.pretty(), text)
                    }
                }
            }
        }
    }
}
