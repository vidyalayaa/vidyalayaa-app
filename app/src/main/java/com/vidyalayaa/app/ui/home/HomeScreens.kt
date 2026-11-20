package com.vidyalayaa.app.ui.home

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Grading
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Task
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.vidyalayaa.app.ui.components.BarChart
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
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
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.relativeTime
import com.vidyalayaa.app.util.roleLabel
import com.vidyalayaa.app.util.text
import com.vidyalayaa.app.util.todayIso
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

private fun Me.perm(permission: String): Boolean =
    school?.permissions?.contains(permission) == true

@Composable
fun HomeScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var dashboard by remember { mutableStateOf<JsonObject?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            dashboard = container.repo.dashboard()
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = if (me.perm("students.read")) e.friendlyMessage() else null
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        val hour = java.time.LocalTime.now().hour
        val greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(
                "$greeting, ${me.fullName.split(' ').firstOrNull().orEmpty()}",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                me.school?.schoolName.orEmpty() + " · " + formatDate(todayIso()) +
                    " · " + (me.role ?: "").roleLabel(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (loading) {
            InlineLoading()
        } else if (dashboard == null) {
            if (error != null) ErrorState(error!!, offline) { refresh++ }
        } else {
            val data = dashboard!!
            val stats = data.obj("stats")
            Row(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile("Students", stats?.int("students")?.toString() ?: "—", modifier = Modifier.weight(1f))
                StatTile(
                    "Present", stats?.int("present")?.toString() ?: "—",
                    accent = Lime, modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile("Late", stats?.int("late")?.toString() ?: "—", modifier = Modifier.weight(1f))
                StatTile("Absent", stats?.int("absent")?.toString() ?: "—", modifier = Modifier.weight(1f))
            }

            Column(Modifier.padding(horizontal = 20.dp)) {
                val trend = data.objects("trend").takeLast(7)
                if (trend.isNotEmpty()) {
                    SectionTitle("Attendance this week")
                    SurfaceCard {
                        BarChart(
                            values = trend.map {
                                (it.int("present") ?: it.int("present_days") ?: 0).toFloat()
                            },
                            labels = trend.map { it.text("date").takeLast(5) },
                            highlightLast = true,
                        )
                    }
                }

                SectionTitle("Quick actions")
                val actions = buildList {
                    if (me.perm("attendance.read") && me.role != "teacher")
                        add(Triple("Attendance", Icons.Filled.CheckCircle, "attendance"))
                    if (me.role == "teacher")
                        add(Triple("My classes", Icons.Filled.CheckCircle, "attendance"))
                    if (me.perm("assignments.write"))
                        add(Triple("Homework", Icons.Filled.Task, "resource/assignments"))
                    if (me.perm("fees.write"))
                        add(Triple("Fees", Icons.Filled.Payments, "fees"))
                    if (me.perm("marks.read"))
                        add(Triple("Results", Icons.Filled.Grading, "resource/marks"))
                    if (me.perm("calendar.read"))
                        add(Triple("Calendar", Icons.Filled.CalendarMonth, "calendar"))
                    if (me.perm("marks.read"))
                        add(Triple("Insights", Icons.Filled.Assessment, "intelligence"))
                }
                if (actions.isEmpty()) {
                    SurfaceCard {
                        Text(
                            "Your account has view-only access. Use the menu to open the sections shared with you.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        actions.chunked(2).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { (label, icon, route) ->
                                    QuickAction(label, icon, Modifier.weight(1f)) { nav.navigate(route) }
                                }
                                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                val notices = data.objects("notices")
                if (notices.isNotEmpty()) {
                    SectionTitle("Notice board")
                    notices.take(4).forEach { notice ->
                        SurfaceCard(modifier = Modifier.padding(bottom = 8.dp)) {
                            Text(
                                notice.nonBlank("title") ?: "Announcement",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                notice.nonBlank("body").orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                relativeTime(notice.nonBlank("published_at") ?: notice.nonBlank("created_at")),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                val recent = data.objects("recent")
                if (recent.isNotEmpty()) {
                    SectionTitle("Recent attendance")
                    SurfaceCard {
                        recent.take(8).forEach { row ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        row.nonBlank("student_name") ?: row.nonBlank("name")
                                            ?: row.nonBlank("full_name") ?: "Student",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                    Text(
                                        row.nonBlank("class_label") ?: row.nonBlank("grade")?.let {
                                            it + " " + (row.nonBlank("section") ?: "")
                                        } ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                val status = row.nonBlank("attendance_status") ?: row.nonBlank("status") ?: "—"
                                StatusBadge(
                                    status,
                                    positive = status == "PRESENT",
                                )
                            }
                        }
                        TextButton(onClick = { nav.navigate("attendance") }) { Text("View attendance") }
                    }
                }

                val health = data.obj("deviceHealth") ?: data.obj("device_health")
                if (health != null) {
                    SectionTitle("Device health")
                    SurfaceCard {
                        Row {
                            StatTile(
                                "Online",
                                (health.int("online") ?: health.int("online_devices") ?: 0).toString(),
                                accent = Lime, modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            StatTile(
                                "Total",
                                (health.int("total") ?: health.int("total_devices") ?: 0).toString(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (health.bool("stale") == true || health.nonBlank("last_seen") != null) {
                            Text(
                                "Last sync " + relativeTime(health.nonBlank("last_seen") ?: health.nonBlank("lastSeen")),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (me.perm("devices.read")) {
                            TextButton(onClick = { nav.navigate("devices") }) { Text("Open devices") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(30.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ParentHomeScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var children by remember { mutableStateOf<List<JsonObject>?>(null) }
    var summaries by remember { mutableStateOf<Map<String, JsonObject>>(emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        error = null
        try {
            val kids = container.repo.parentChildren()
            children = kids
            val values = mutableMapOf<String, JsonObject>()
            coroutineScope {
                kids.take(6).map { child ->
                    val id = child.string("id").orEmpty()
                    async {
                        val attendance = runCatching {
                            container.repo.parentSection(
                                id, "attendance",
                                mapOf("from" to com.vidyalayaa.app.util.isoDaysAgo(30), "to" to todayIso()),
                            )
                        }.getOrNull()
                        val fees = runCatching { container.repo.parentSection(id, "fees") }.getOrNull()
                        id to (attendance?.let { JsonObject(it + ("fees" to (fees ?: JsonObject(emptyMap())))) }
                            ?: JsonObject(emptyMap()))
                    }
                }.map { it.await() }.forEach { (id, value) ->
                    if (id.isNotBlank()) values[id] = value
                }
            }
            summaries = values
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("My children", "Attendance, results, fees and school updates")
        if (children == null && error == null) InlineLoading()
        if (error != null) ErrorState(error!!, offline) { refresh++ }
        val list = children.orEmpty()
        if (children != null && list.isEmpty()) {
            EmptyState(
                "No children linked yet",
                "Ask your school to connect your parent account to your child's record.",
            )
        }
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            list.forEach { child ->
                val id = child.string("id").orEmpty()
                val enrollment = child.obj("enrollment")
                val name = listOfNotNull(child.nonBlank("first_name"), child.nonBlank("last_name"))
                    .joinToString(" ")
                val summary = summaries[id]?.obj("summary")
                val fees = summaries[id]?.obj("fees")
                SurfaceCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).background(Lime, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                name.initials(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                            Text(
                                listOfNotNull(
                                    enrollment?.nonBlank("grade"),
                                    enrollment?.nonBlank("section"),
                                ).joinToString(" ").ifBlank { "No active class" } +
                                    (enrollment?.nonBlank("roll_number")?.let { " · Roll $it" } ?: ""),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusBadge(child.nonBlank("status") ?: "ACTIVE", true)
                    }
                    val percentage = summary?.double("attendance_percentage")
                    if (percentage != null) {
                        Spacer(Modifier.height(10.dp))
                        ProgressRow(
                            "Attendance · last 30 days",
                            percentage,
                            100.0,
                            "${formatNumber(percentage)}%",
                        )
                    }
                    val outstanding = fees?.double("outstanding")
                        ?: fees?.double("balance")
                        ?: fees?.double("total_due")
                    if (outstanding != null && outstanding > 0) {
                        Text(
                            "Fees due " + com.vidyalayaa.app.util.formatMoney(outstanding),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChildChip("Profile") { nav.navigate("parent-section/$id/profile") }
                        ChildChip("Attendance") { nav.navigate("parent-section/$id/attendance") }
                        ChildChip("Results") { nav.navigate("parent-section/$id/results") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChildChip("Fees") { nav.navigate("parent-section/$id/fees") }
                        ChildChip("Homework") { nav.navigate("parent-section/$id/homework") }
                        ChildChip("Timetable") { nav.navigate("parent-section/$id/timetable") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChildChip("Calendar") { nav.navigate("parent-section/$id/calendar") }
                        ChildChip("Reports") { nav.navigate("parent-section/$id/reports") }
                        ChildChip("Announcements") { nav.navigate("parent-section/$id/announcements") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChildChip(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
    ) { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
}

private fun String.initials(): String =
    split(' ', '.', '_', '-').filter { it.isNotBlank() }.take(2)
        .map { it.first().uppercaseChar() }.joinToString("").ifBlank { "V" }

@Composable
fun StudentHomeScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var academics by remember { mutableStateOf<JsonObject?>(null) }
    var results by remember { mutableStateOf<JsonObject?>(null) }
    var timetable by remember { mutableStateOf<JsonObject?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        error = null
        try {
            coroutineScope {
                val a = async { container.repo.studentAcademics() }
                val r = async { runCatching { container.repo.studentResults() }.getOrNull() }
                val t = async { runCatching { container.repo.timetableMine() }.getOrNull() }
                academics = a.await()
                results = r.await()
                timetable = t.await()
            }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        }
    }

    val classroom = academics?.objects("classes")?.firstOrNull()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading(
            "My learning",
            listOfNotNull(classroom?.nonBlank("grade"), classroom?.nonBlank("section"))
                .joinToString(" ").ifBlank { "Your classes and progress" },
        )
        if (academics == null && error == null) InlineLoading()
        if (error != null) ErrorState(error!!, offline) { refresh++ }
        if (classroom != null) {
            Column(Modifier.padding(horizontal = 20.dp)) {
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
                    classroom.nonBlank("roll_number")?.let {
                        Text("Roll number $it", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                val subjects = classroom.objects("subjects")
                if (subjects.isNotEmpty()) {
                    SectionTitle("Subjects")
                    SurfaceCard {
                        subjects.forEach { subject ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                Text(subject.nonBlank("name") ?: "Subject", modifier = Modifier.weight(1f))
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
                    SectionTitle("Results")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            "Average",
                            summary.double("percentage")?.let { "${formatNumber(it)}%" } ?: "—",
                            accent = Lime, modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            "Exams",
                            summary.int("examinations")?.toString() ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    TextButton(onClick = { nav.navigate("student") }) { Text("View all results") }
                }
                val entries = timetable?.objects("entries").orEmpty().ifEmpty { timetable?.objects("data").orEmpty() }
                if (entries.isNotEmpty()) {
                    SectionTitle("My timetable")
                    SurfaceCard {
                        entries.take(6).forEach { entry ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(entry.nonBlank("subject_label") ?: entry.nonBlank("subject_name") ?: entry.nonBlank("subject") ?: "Subject")
                                    Text(
                                        com.vidyalayaa.app.util.weekdayName((entry.int("weekday") ?: 1) - 1),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    com.vidyalayaa.app.util.formatTime(entry.nonBlank("starts_at")) +
                                        " – " + com.vidyalayaa.app.util.formatTime(entry.nonBlank("ends_at")),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                        TextButton(onClick = { nav.navigate("timetable") }) { Text("Open timetable") }
                    }
                }
                SectionTitle("Quick links")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickAction("Homework", Icons.Filled.Task, Modifier.weight(1f)) { nav.navigate("homework") }
                    QuickAction("Materials", Icons.Filled.Book, Modifier.weight(1f)) { nav.navigate("materials") }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickAction("Notifications", Icons.Filled.Notifications, Modifier.weight(1f)) { nav.navigate("notifications") }
                    QuickAction("Profile", Icons.Filled.Assessment, Modifier.weight(1f)) { nav.navigate("profile") }
                }
            }
        }
    }
}
