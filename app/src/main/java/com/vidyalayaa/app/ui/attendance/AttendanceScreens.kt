package com.vidyalayaa.app.ui.attendance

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.nfc.NfcBus
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.LoadState
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.theme.Lime
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.todayIso
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun Me.allows(permission: String): Boolean =
    school?.permissions?.contains(permission) == true

@Composable
fun AttendanceScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedClass by remember { mutableStateOf<String?>(null) }
    var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        runCatching { container.repo.attendanceOptions() }.getOrNull()?.let { options ->
            classes = options.objects("classes")
        }
    }
    LaunchedEffect(month, selectedClass, refresh) {
        state = LoadState.Loading
        try {
            val from = month.atDay(1).toString()
            val to = month.atEndOfMonth().toString()
            state = LoadState.Ready(
                container.repo.attendanceCalendar(
                    buildMap {
                        put("from", from)
                        put("to", to)
                        selectedClass?.let { put("class_id", it) }
                    },
                ),
            )
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading(
            "Attendance",
            "Daily registers, movement and trends",
            action = {
                TextButton(onClick = { nav.navigate("attendance-calendar") }) { Text("Calendar") }
            },
        )
        if (classes.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedClass == null,
                    onClick = { selectedClass = null },
                    label = { Text("All classes") },
                )
                classes.take(3).forEach { classroom ->
                    FilterChip(
                        selected = selectedClass == classroom.string("id"),
                        onClick = { selectedClass = classroom.string("id") },
                        label = {
                            Text(
                                listOfNotNull(classroom.nonBlank("grade"), classroom.nonBlank("section")).joinToString(" "),
                            )
                        },
                    )
                }
            }
        }
        MonthNavigator(month) { month = it }
        when (val current = state) {
            LoadState.Loading -> InlineLoading()
            is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
            is LoadState.Ready -> {
                val days = current.value.objects("days")
                val workingDays = days.count { (it.int("working") ?: 0) > 0 }
                val present = days.sumOf { it.int("present") ?: 0 }
                val absent = days.sumOf { it.int("absent") ?: 0 }
                val late = days.sumOf { it.int("late") ?: 0 }
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("School days", workingDays.toString(), modifier = Modifier.weight(1f))
                    StatTile("Present", present.toString(), accent = Lime, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Absent", absent.toString(), modifier = Modifier.weight(1f))
                    StatTile("Late", late.toString(), modifier = Modifier.weight(1f))
                }
                Column(Modifier.padding(horizontal = 20.dp)) {
                    SectionTitle("Month view")
                    MonthGrid(month, days) { date ->
                        nav.navigate("attendance-calendar")
                    }
                    SectionTitle("Mark a class register")
                    if (classes.isEmpty()) {
                        EmptyState("No classes available", "Create classes under Academics first.")
                    } else {
                        classes.forEach { classroom ->
                            SurfaceCard(
                                modifier = Modifier.padding(bottom = 6.dp),
                                onClick = {
                                    val id = classroom.string("id") ?: return@SurfaceCard
                                    nav.navigate("attendance/class/$id")
                                },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            listOfNotNull(
                                                classroom.nonBlank("grade"),
                                                classroom.nonBlank("section"),
                                            ).joinToString(" "),
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            classroom.nonBlank("academic_session_id").orEmpty(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text("Open ›")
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
private fun MonthNavigator(month: YearMonth, onChange: (YearMonth) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onChange(month.minusMonths(1)) }) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
        }
        Text(
            month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onChange(month.plusMonths(1)) }) {
            Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
        }
    }
}

@Composable
private fun MonthGrid(month: YearMonth, days: List<JsonObject>, onDay: (String) -> Unit) {
    val byDate = days.associateBy { it.nonBlank("date") }
    val first = month.atDay(1)
    val offset = (first.dayOfWeek.value + 6) % 7
    val cells = offset + month.lengthOfMonth()
    val rows = (cells + 6) / 7
    SurfaceCard {
        Row(Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                Text(
                    it,
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        repeat(rows) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val index = row * 7 + col - offset
                    if (index in 0 until month.lengthOfMonth()) {
                        val date = month.atDay(index + 1)
                        val entry = byDate[date.toString()]
                        val working = (entry?.int("working") ?: 0) > 0
                        val present = entry?.int("present") ?: 0
                        val holiday = (entry?.int("holidays") ?: 0) > 0
                        val bg = when {
                            holiday -> MaterialTheme.colorScheme.surfaceVariant
                            working && present > 0 -> Lime.copy(alpha = 0.45f)
                            working -> MaterialTheme.colorScheme.errorContainer
                            else -> Color.Transparent
                        }
                        Box(
                            Modifier.weight(1f).padding(2.dp).height(36.dp)
                                .background(bg, RoundedCornerShape(8.dp))
                                .clickable { onDay(date.toString()) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                (index + 1).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (date == LocalDate.now()) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    } else {
                        Spacer(Modifier.weight(1f).height(36.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AttendanceCalendarScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var refresh by remember { mutableStateOf(0) }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var dayRecords by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(month, refresh) {
        state = LoadState.Loading
        try {
            state = LoadState.Ready(
                container.repo.attendanceCalendar(
                    mapOf(
                        "from" to month.atDay(1).toString(),
                        "to" to month.atEndOfMonth().toString(),
                    ),
                ),
            )
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("Attendance calendar", "Holidays, working days and daily totals", onBack = { nav.popBackStack() })
        when (val current = state) {
            LoadState.Loading -> InlineLoading()
            is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
            is LoadState.Ready -> {
                MonthNavigator(month) { month = it }
                Column(Modifier.padding(horizontal = 20.dp)) {
                    MonthGrid(month, current.value.objects("days")) { date ->
                        selectedDate = date
                        scope.launch {
                            dayRecords = runCatching {
                                container.repo.attendanceDay(mapOf("date" to date))
                                    .objects("data")
                            }.getOrDefault(emptyList())
                        }
                    }
                    SectionTitle("Days")
                    current.value.objects("days").forEach { day ->
                        val working = (day.int("working") ?: 0) > 0
                        SurfaceCard(
                            modifier = Modifier.padding(bottom = 6.dp),
                            onClick = {
                                selectedDate = day.nonBlank("date")
                                scope.launch {
                                    dayRecords = runCatching {
                                        container.repo.attendanceDay(mapOf("date" to selectedDate.orEmpty()))
                                            .objects("data")
                                    }.getOrDefault(emptyList())
                                }
                            },
                        ) {
                            Row {
                                Column(Modifier.weight(1f)) {
                                    Text(formatDate(day.nonBlank("date")), style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (!working) "No school" else
                                            "${day.int("present") ?: 0} present · ${day.int("absent") ?: 0} absent · ${day.int("late") ?: 0} late",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusBadge(if (working) "WORKING" else "HOLIDAY", working)
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedDate != null) {
        AlertDialog(
            onDismissRequest = { selectedDate = null },
            title = { Text(formatDate(selectedDate)) },
            text = {
                if (dayRecords.isEmpty()) {
                    Text("No attendance records for this day.")
                } else {
                    Column(Modifier.height(280.dp).verticalScroll(rememberScrollState())) {
                        dayRecords.forEach { row ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    listOfNotNull(row.nonBlank("first_name"), row.nonBlank("last_name")).joinToString(" "),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                StatusBadge(row.nonBlank("attendance_status") ?: "—", row.nonBlank("attendance_status") == "PRESENT")
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedDate = null }) { Text("Close") } },
        )
    }
}

private val markStatuses = listOf("PRESENT", "ABSENT", "LATE", "HALF_DAY", "EXCUSED")

@Composable
fun AttendanceClassScreen(
    container: AppContainer,
    me: Me,
    classId: String,
    nav: NavHostController,
) {
    var date by remember { mutableStateOf(todayIso()) }
    var roster by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var existing by remember { mutableStateOf<Map<String, JsonObject>>(emptyMap()) }
    var drafts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    var reason by remember { mutableStateOf("Manual class register") }
    var refresh by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val nfcTap by NfcBus.lastTap.collectAsStateWithLifecycle()

    LaunchedEffect(nfcTap) {
        val tap = nfcTap ?: return@LaunchedEffect
        val cardUid = tap.cardUid
        scope.launch {
            try {
                var matched = roster.find { it.string("card_uid")?.equals(cardUid, ignoreCase = true) == true }
                if (matched == null) {
                    val cards = container.repo.lookup("nfc_cards", cardUid)
                    val card = cards.firstOrNull { it.string("card_uid")?.equals(cardUid, ignoreCase = true) == true }
                    val studentId = card?.string("student_id")
                    if (studentId != null) {
                        matched = roster.find { it.string("id") == studentId }
                    }
                }
                if (matched != null) {
                    val studentId = matched.string("id").orEmpty()
                    val name = listOfNotNull(matched.nonBlank("first_name"), matched.nonBlank("last_name")).joinToString(" ")
                    drafts = drafts + (studentId to "PRESENT")
                    savedMessage = "NFC Tap: Marked $name PRESENT (Card: $cardUid)"
                } else {
                    savedMessage = "Scanned Card $cardUid: Not assigned to any student in this class."
                }
            } catch (_: Throwable) {
                savedMessage = "Card $cardUid scanned."
            }
        }
    }

    LaunchedEffect(classId, date, refresh) {
        loading = true
        error = null
        savedMessage = null
        try {
            roster = container.repo.attendanceStudents(classId)
            existing = container.repo.attendanceDay(mapOf("class_id" to classId, "date" to date))
                .objects("data").associateBy { it.string("student_id").orEmpty() }
            drafts = existing.mapValues { it.value.nonBlank("attendance_status") ?: "" }
                .ifEmpty { roster.associate { it.string("id").orEmpty() to "" } }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        PageHeading("Class register", "Attendance for $date", onBack = { nav.popBackStack() })
        if (loading) {
            InlineLoading()
            return@Column
        }
        if (error != null) {
            ErrorState(error!!, offline) { refresh++ }
            return@Column
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = {
                    val parsed = runCatching { LocalDate.parse(date) }.getOrNull() ?: return@TextButton
                    date = parsed.minusDays(1).toString()
                }) { Text("−1d") }
                TextButton(onClick = {
                    val parsed = runCatching { LocalDate.parse(date) }.getOrNull() ?: return@TextButton
                    date = parsed.plusDays(1).toString()
                }) { Text("+1d") }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "📱 NFC Ready: Tap student smart card on back of device to mark Present",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(4.dp))
            if (roster.isEmpty()) {
                EmptyState("No students in this class", "Enroll students under Academics first.")
            } else {
                LazyColumn(Modifier.weight(1f)) {
                    items(roster) { student ->
                        val id = student.string("id").orEmpty()
                        val name = listOfNotNull(student.nonBlank("first_name"), student.nonBlank("last_name")).joinToString(" ")
                        val draft = drafts[id].orEmpty()
                        SurfaceCard(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        student.nonBlank("student_code").orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (draft.isNotBlank()) StatusBadge(draft, draft == "PRESENT")
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                markStatuses.forEach { status ->
                                    FilterChip(
                                        selected = draft == status,
                                        onClick = { drafts = drafts + (id to status) },
                                        label = { Text(status.pretty(), style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for manual entry") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                savedMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val marked = roster.mapNotNull { student ->
                            val id = student.string("id").orEmpty()
                            val status = drafts[id].orEmpty()
                            if (id.isBlank() || status.isBlank()) null else Triple(id, status, existing[id])
                        }
                        if (marked.isEmpty()) {
                            error = "Choose a status for at least one student."
                            return@Button
                        }
                        if (reason.trim().length < 5) {
                            error = "Give a reason of at least five characters."
                            return@Button
                        }
                        saving = true
                        error = null
                        scope.launch {
                            try {
                                val body = buildJsonObject {
                                    put("class_id", classId)
                                    put("date", date)
                                    put("reason", reason.trim())
                                    put("records", buildJsonArray {
                                        marked.forEach { (studentId, status, record) ->
                                            add(buildJsonObject {
                                                put("student_id", studentId)
                                                put("status", status)
                                                record?.int("version")?.let { put("expected_version", it) }
                                            })
                                        }
                                    })
                                }
                                container.api.post("/attendance/bulk", body)
                                savedMessage = "Saved ${marked.size} students."
                                refresh++
                            } catch (e: Throwable) {
                                error = e.friendlyMessage()
                            } finally {
                                saving = false
                            }
                        }
                    },
                    enabled = !saving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) { Text(if (saving) "Saving…" else "Save register") }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
