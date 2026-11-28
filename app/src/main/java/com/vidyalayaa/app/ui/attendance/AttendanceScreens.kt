package com.vidyalayaa.app.ui.attendance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.nfc.NfcBus
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.LoadState
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.PersonAvatar
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.ShowDatePickerDialog
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatDateTime
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.todayIso
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val markStatuses = listOf("PRESENT", "LATE", "HALF_DAY", "ABSENT", "EXCUSED")

@Composable
fun AttendanceTabs(active: String, me: Me, nav: NavHostController) {
    val brand = MaterialTheme.brand
    val tabs = buildList {
        add("daily" to ("Daily" to "attendance"))
        if (me.role != "student" && me.role != "parent") {
            add("history" to ("History" to "attendance/history"))
        }
        add("calendar" to ("Calendar" to "attendance-calendar"))
        if (me.can("cards.read") && me.featureOn("nfc_attendance")) {
            add("cards" to ("NFC Cards" to "resource/nfc_cards"))
        }
        if (me.can("devices.read") && me.featureOn("nfc_attendance")) {
            add("locations" to ("Locations" to "resource/device_locations"))
        }
        if (me.can("rules.read") && me.featureOn("nfc_attendance")) {
            add("rules" to ("Rules" to "resource/attendance_rule_versions"))
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tabs.forEach { (id, pair) ->
            val (label, route) = pair
            val selected = active == id
            Surface(
                color = if (selected) brand.accent else brand.surface,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, if (selected) brand.accentActive else brand.line),
                modifier = Modifier.clickable {
                    if (!selected) nav.navigate(route) { launchSingleTop = true }
                },
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) brand.onAccent else brand.ink,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
fun AttendanceScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var month by remember { mutableStateOf(YearMonth.now()) }
    var registerDate by remember { mutableStateOf(todayIso()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var teachingClassTeacherIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedClass by remember { mutableStateOf<String?>(null) }
    var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var dailyRows by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var refresh by remember { mutableIntStateOf(0) }

    var showManualDialog by remember { mutableStateOf(false) }
    var correctionTarget by remember { mutableStateOf<JsonObject?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        ShowDatePickerDialog(
            initialIso = registerDate,
            onDismiss = { showDatePicker = false },
            onSelected = { registerDate = it },
        )
    }

    LaunchedEffect(Unit) {
        runCatching { container.repo.attendanceOptions() }.getOrNull()?.let { options ->
            classes = options.objects("classes")
        }
        if (me.role == "teacher") {
            teachingClassTeacherIds = runCatching { container.repo.teachingClasses() }
                .getOrElse { emptyList() }
                .filter { it.bool("is_class_teacher") == true }
                .mapNotNull { it.nonBlank("id") }
                .toSet()
        }
    }

    LaunchedEffect(month, selectedClass, registerDate, refresh) {
        state = LoadState.Loading
        try {
            val from = month.atDay(1).toString()
            val to = month.atEndOfMonth().toString()
            val cal = container.repo.attendanceCalendar(
                buildMap {
                    put("from", from)
                    put("to", to)
                    selectedClass?.let { put("class_id", it) }
                },
            )
            dailyRows = runCatching {
                container.repo.dailyAttendance(
                    buildMap {
                        put("date", registerDate)
                        selectedClass?.let { put("class_id", it) }
                        put("page_size", "50")
                    },
                ).objects("data")
            }.getOrElse { emptyList() }
            state = LoadState.Ready(cal)
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    if (showManualDialog) {
        ManualAttendanceDialog(
            container = container,
            me = me,
            classes = classes,
            initialClassId = selectedClass,
            initialDate = registerDate,
            onDismiss = { showManualDialog = false },
            onSaved = { msg ->
                showManualDialog = false
                feedback = msg
                refresh++
            },
        )
    }

    correctionTarget?.let { row ->
        RequestCorrectionDialog(
            container = container,
            row = row,
            defaultDate = registerDate,
            onDismiss = { correctionTarget = null },
            onSubmitted = { msg ->
                correctionTarget = null
                feedback = msg
                refresh++
            },
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(brand.canvas)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        PageHeading(
            eyebrow = "ATTENDANCE",
            title = "Attendance",
            subtitle = "Daily registers, calendar trends, NFC cards, and corrections",
            action = {
                if (me.role != "student" && me.role != "parent") {
                    TextButton(onClick = { nav.navigate("corrections") }) { Text("Corrections") }
                }
            },
        )

        AttendanceTabs("daily", me, nav)

        feedback?.let {
            Surface(
                color = brand.successSoft,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            ) {
                Text(it, color = brand.successInk, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }

        if (classes.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedClass == null,
                    onClick = { selectedClass = null },
                    label = { Text("All classes") },
                )
                classes.forEach { classroom ->
                    val id = classroom.string("id").orEmpty()
                    FilterChip(
                        selected = selectedClass == id,
                        onClick = { selectedClass = id },
                        label = {
                            Text(listOfNotNull(classroom.nonBlank("grade"), classroom.nonBlank("section")).joinToString(" "))
                        },
                    )
                }
            }
        }

        if (me.can("attendance.manual_write") && me.role != "student" && me.role != "parent") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { showManualDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Mark single student")
                }
                val targetCls = selectedClass ?: classes.firstOrNull()?.string("id")
                val canManageCls = targetCls != null && (me.role != "teacher" || targetCls in teachingClassTeacherIds)
                Button(
                    onClick = { if (targetCls != null) nav.navigate("attendance/class/$targetCls") },
                    enabled = canManageCls,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Class Register")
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
                    StatTile("School days", workingDays.toString(), accent = brand.surfaceMuted, modifier = Modifier.weight(1f))
                    StatTile("Present", present.toString(), accent = brand.successSoft, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Late", late.toString(), accent = brand.warningSoft, modifier = Modifier.weight(1f))
                    StatTile("Absent", absent.toString(), accent = brand.dangerSoft, modifier = Modifier.weight(1f))
                }

                Column(Modifier.padding(horizontal = 20.dp)) {
                    SectionTitle("Month view")
                    MonthGrid(month, days) { _ -> nav.navigate("attendance-calendar") }

                    if (me.role != "student" && me.role != "parent") {
                        SectionTitle("Mark a class register")
                        if (classes.isEmpty()) {
                            EmptyState("No classes available", "Create classes under Academics first.")
                        } else {
                            classes.forEach { classroom ->
                                val id = classroom.string("id").orEmpty()
                                val teacherLocked = me.role == "teacher" && id !in teachingClassTeacherIds
                                SurfaceCard(
                                    modifier = Modifier.padding(bottom = 8.dp),
                                    onClick = { if (!teacherLocked && id.isNotBlank()) nav.navigate("attendance/class/$id") },
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                listOfNotNull(classroom.nonBlank("grade"), classroom.nonBlank("section")).joinToString(" "),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = brand.ink,
                                            )
                                            Text(
                                                if (teacherLocked) "Subject teacher (view-only)" else "Class register ready",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = brand.muted,
                                            )
                                        }
                                        Text(
                                            if (teacherLocked) "Locked" else "Open ›",
                                            color = if (teacherLocked) brand.muted else brand.accentInk,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SectionTitle("Daily register ($registerDate)")
                        OutlinedButton(onClick = { showDatePicker = true }, shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick date", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (dailyRows.isEmpty()) {
                        EmptyState("No daily records", "No student attendance recorded for $registerDate yet.")
                    } else {
                        dailyRows.forEach { row ->
                            val fullName = listOfNotNull(row.nonBlank("first_name"), row.nonBlank("last_name")).joinToString(" ")
                                .ifBlank { row.nonBlank("student_code") ?: "Student" }
                            val stId = row.string("student_id") ?: row.string("id")
                            SurfaceCard(modifier = Modifier.padding(bottom = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PersonAvatar(container, "student", stId, fullName, row.nonBlank("profile_photo_id") ?: row.nonBlank("photo_revision"), size = 36.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text(fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = brand.ink)
                                        val meta = listOfNotNull(
                                            row.nonBlank("student_code"),
                                            row.nonBlank("movement_status")?.pretty(),
                                            if (row.bool("needs_review") == true) "Needs review" else null,
                                        ).joinToString(" · ")
                                        if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        StatusBadge(row.nonBlank("attendance_status") ?: "NOT_RECORDED")
                                        if (me.can("attendance.correct_request")) {
                                            Text(
                                                "Request correction",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = brand.accentInk,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.clickable { correctionTarget = row },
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
}

@Composable
private fun MonthNavigator(month: YearMonth, onChange: (YearMonth) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onChange(month.minusMonths(1)) }) { Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month") }
        Text(
            month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.brand.ink,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onChange(month.plusMonths(1)) }) { Icon(Icons.Filled.ChevronRight, contentDescription = "Next month") }
    }
}

@Composable
private fun MonthGrid(month: YearMonth, days: List<JsonObject>, onDay: (String) -> Unit) {
    val brand = MaterialTheme.brand
    val byDate = days.associateBy { it.nonBlank("date") }
    val first = month.atDay(1)
    val offset = (first.dayOfWeek.value + 6) % 7
    val cells = offset + month.lengthOfMonth()
    val rows = (cells + 6) / 7
    SurfaceCard {
        Row(Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = brand.muted)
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
                        val absent = entry?.int("absent") ?: 0
                        val late = entry?.int("late") ?: 0
                        val holiday = (entry?.int("holidays") ?: 0) > 0
                        val bg = when {
                            holiday -> brand.surfaceMuted
                            working && present > 0 && absent == 0 && late == 0 -> brand.successSoft
                            working && present > 0 -> brand.warningSoft
                            working -> brand.dangerSoft
                            else -> Color.Transparent
                        }
                        val fg = when {
                            holiday -> brand.muted
                            working && present > 0 && absent == 0 && late == 0 -> brand.successInk
                            working && present > 0 -> brand.warningInk
                            working -> brand.dangerInk
                            else -> brand.ink
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .padding(2.dp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .clickable { onDay(date.toString()) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                (index + 1).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceCalendarScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val brand = MaterialTheme.brand
    var preset by remember { mutableStateOf("THIS_MONTH") }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var statusFilter by remember { mutableStateOf<String?>(null) }
    var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var refresh by remember { mutableIntStateOf(0) }
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var dayRecords by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var correctionTarget by remember { mutableStateOf<JsonObject?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val range = remember(preset, month) {
        val today = LocalDate.now()
        when (preset) {
            "LAST_MONTH" -> {
                val lm = YearMonth.now().minusMonths(1)
                lm.atDay(1).toString() to lm.atEndOfMonth().toString()
            }
            "3_MONTHS" -> today.minusMonths(3).toString() to today.toString()
            "6_MONTHS" -> today.minusMonths(6).toString() to today.toString()
            else -> month.atDay(1).toString() to month.atEndOfMonth().toString()
        }
    }

    LaunchedEffect(range, statusFilter, refresh) {
        state = LoadState.Loading
        try {
            state = LoadState.Ready(
                container.repo.attendanceCalendar(
                    buildMap {
                        put("from", range.first)
                        put("to", range.second)
                        statusFilter?.let { put("status", it) }
                    },
                ),
            )
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    correctionTarget?.let { row ->
        RequestCorrectionDialog(
            container = container,
            row = row,
            defaultDate = selectedDate ?: todayIso(),
            onDismiss = { correctionTarget = null },
            onSubmitted = { msg ->
                correctionTarget = null
                feedback = msg
                refresh++
            },
        )
    }

    Column(Modifier.fillMaxSize().background(brand.canvas).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("Attendance calendar", "Holidays, period presets, and daily totals", onBack = { nav.popBackStack() })
        AttendanceTabs("calendar", me, nav)

        feedback?.let {
            Surface(color = brand.successSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text(it, color = brand.successInk, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("THIS_MONTH" to "This Month", "LAST_MONTH" to "Last Month", "3_MONTHS" to "Last 3 Months", "6_MONTHS" to "Last 6 Months").forEach { (id, label) ->
                FilterChip(selected = preset == id, onClick = { preset = id }, label = { Text(label) })
            }
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All statuses") })
            listOf("PRESENT", "ABSENT", "LATE", "HALF_DAY", "EXCUSED").forEach { st ->
                FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st.pretty()) })
            }
        }

        if (preset == "THIS_MONTH") {
            MonthNavigator(month) { month = it }
        }

        when (val current = state) {
            LoadState.Loading -> InlineLoading()
            is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
            is LoadState.Ready -> {
                val days = current.value.objects("days")
                Column(Modifier.padding(horizontal = 20.dp)) {
                    if (preset == "THIS_MONTH") {
                        MonthGrid(month, days) { date ->
                            selectedDate = date
                            scope.launch {
                                dayRecords = runCatching {
                                    container.repo.attendanceDay(mapOf("date" to date)).objects("data")
                                }.getOrDefault(emptyList())
                            }
                        }
                    }
                    SectionTitle("Days (${days.size})")
                    days.forEach { day ->
                        val working = (day.int("working") ?: 0) > 0
                        SurfaceCard(
                            modifier = Modifier.padding(bottom = 8.dp),
                            onClick = {
                                selectedDate = day.nonBlank("date")
                                scope.launch {
                                    dayRecords = runCatching {
                                        container.repo.attendanceDay(mapOf("date" to selectedDate.orEmpty())).objects("data")
                                    }.getOrDefault(emptyList())
                                }
                            },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(formatDate(day.nonBlank("date")), style = MaterialTheme.typography.titleMedium, color = brand.ink)
                                    Text(
                                        if (!working) "No school" else "${day.int("present") ?: 0} present · ${day.int("absent") ?: 0} absent · ${day.int("late") ?: 0} late",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = brand.muted,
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
                    Column(Modifier.height(300.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dayRecords.forEach { row ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        listOfNotNull(row.nonBlank("first_name"), row.nonBlank("last_name")).joinToString(" ").ifBlank { row.nonBlank("student_code") ?: "Student" },
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    row.nonBlank("source")?.let { src ->
                                        Text(src, style = MaterialTheme.typography.labelSmall, color = brand.muted)
                                    }
                                }
                                StatusBadge(row.nonBlank("attendance_status") ?: "—", row.nonBlank("attendance_status") == "PRESENT")
                                if (me.can("attendance.correct_request")) {
                                    TextButton(onClick = { correctionTarget = row }) { Text("Correct") }
                                }
                            }
                            HorizontalDivider(color = brand.line)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedDate = null }) { Text("Close") } },
        )
    }
}

@Composable
fun AttendanceHistoryScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var activeSection by remember { mutableStateOf("events") }
    var dateFilter by remember { mutableStateOf("") }
    var needsReviewOnly by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var events by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var reviews by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var reconcileId by remember { mutableStateOf<String?>(null) }
    var reconcileReason by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        ShowDatePickerDialog(
            initialIso = dateFilter.ifBlank { todayIso() },
            onDismiss = { showDatePicker = false },
            onSelected = { dateFilter = it },
        )
    }

    LaunchedEffect(dateFilter, needsReviewOnly, refresh) {
        loading = true
        error = null
        try {
            val evRes = container.repo.attendanceEvents(
                buildMap {
                    dateFilter.takeIf { it.isNotBlank() }?.let { put("date", it) }
                    if (needsReviewOnly) put("review", "1")
                },
            )
            events = evRes.objects("data")
            reviews = runCatching { container.repo.attendanceReviews() }.getOrNull()?.objects("data") ?: emptyList()
        } catch (t: Throwable) {
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    reconcileId?.let { id ->
        AlertDialog(
            onDismissRequest = { reconcileId = null },
            title = { Text("Reconcile attendance event") },
            text = {
                LabeledField("Resolution note", reconcileReason, { reconcileReason = it }, singleLine = false)
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                container.repo.reconcileAttendanceEvent(id, reconcileReason.trim().ifBlank { "Verified by school officer" })
                                reconcileId = null
                                reconcileReason = ""
                                feedback = "Event reconciled."
                                refresh++
                            } catch (t: Throwable) {
                                error = t.friendlyMessage()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                ) { Text("Reconcile") }
            },
            dismissButton = { TextButton(onClick = { reconcileId = null }) { Text("Cancel") } },
        )
    }

    LazyColumn(Modifier.fillMaxSize().background(brand.canvas)) {
        item { PageHeading("Attendance history", "Device check-ins, quarantined logs, and review requests", onBack = { nav.popBackStack() }) }
        item { AttendanceTabs("history", me, nav) }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = activeSection == "events", onClick = { activeSection = "events" }, label = { Text("Events (${events.size})") })
                FilterChip(selected = activeSection == "reviews", onClick = { activeSection = "reviews" }, label = { Text("Reviews (${reviews.size})") })
                if (me.can("attendance.correct_approve")) {
                    FilterChip(selected = needsReviewOnly, onClick = { needsReviewOnly = !needsReviewOnly }, label = { Text("Needs review") })
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showDatePicker = true }, shape = RoundedCornerShape(10.dp)) {
                    Text(dateFilter.ifBlank { "Filter by date" })
                }
                if (dateFilter.isNotBlank()) {
                    TextButton(onClick = { dateFilter = "" }) { Text("Clear date") }
                }
            }
        }
        feedback?.let { msg ->
            item {
                Surface(color = brand.successSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
                    Text(msg, color = brand.successInk, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }
        }

        if (loading) {
            item { InlineLoading() }
        } else if (error != null) {
            item { ErrorState(error = error!!, onRetry = { refresh++ }) }
        } else if (activeSection == "events") {
            if (events.isEmpty()) {
                item { EmptyState("No check-in events", "No hardware or manual attendance events matched these filters.") }
            } else {
                items(events) { ev ->
                    val outcome = ev.nonBlank("outcome") ?: ev.nonBlank("status") ?: "RECORDED"
                    val canReconcile = me.can("attendance.correct_approve") && outcome in setOf("QUARANTINED_TIMESTAMP", "STORED_PENDING_RULES")
                    Box(Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) {
                        SurfaceCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(ev.nonBlank("first_name") ?: ev.nonBlank("student_code") ?: "Student", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = brand.ink)
                                    StatusBadge(outcome)
                                }
                                Text(
                                    listOfNotNull(
                                        formatDateTime(ev.nonBlank("effective_ts")),
                                        ev.nonBlank("device_name"),
                                        ev.nonBlank("location_type"),
                                        ev.nonBlank("timestamp_trust"),
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.muted,
                                )
                                if (canReconcile) {
                                    OutlinedButton(onClick = { reconcileId = ev.string("id") }) { Text("Reconcile event") }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (reviews.isEmpty()) {
                item { EmptyState("No review requests", "No attendance review items on record.") }
            } else {
                items(reviews) { rev ->
                    Box(Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) {
                        SurfaceCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(rev.nonBlank("reason") ?: "Review", style = MaterialTheme.typography.titleSmall, color = brand.ink)
                                    Text(formatDateTime(rev.nonBlank("created_at")), style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                }
                                StatusBadge(rev.nonBlank("status") ?: "PENDING")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AttendanceClassScreen(
    container: AppContainer,
    me: Me,
    classId: String,
    nav: NavHostController,
) {
    val brand = MaterialTheme.brand
    var date by remember { mutableStateOf(todayIso()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var roster by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var existing by remember { mutableStateOf<Map<String, JsonObject>>(emptyMap()) }
    var drafts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    var reason by remember { mutableStateOf("Manual class register") }
    var refresh by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val nfcTap by NfcBus.lastTap.collectAsStateWithLifecycle()

    if (showDatePicker) {
        ShowDatePickerDialog(initialIso = date, onDismiss = { showDatePicker = false }, onSelected = { date = it })
    }

    LaunchedEffect(nfcTap) {
        val tap = nfcTap ?: return@LaunchedEffect
        val cardUid = tap.cardUid
        NfcBus.consume()
        scope.launch {
            try {
                var matched = roster.find { it.string("card_uid")?.equals(cardUid, ignoreCase = true) == true }
                if (matched == null) {
                    val cards = container.repo.lookup("nfc_cards", cardUid)
                    val card = cards.firstOrNull { it.string("card_uid")?.equals(cardUid, ignoreCase = true) == true }
                    val studentId = card?.string("student_id")
                    if (studentId != null) matched = roster.find { it.string("id") == studentId }
                }
                if (matched != null) {
                    val studentId = matched.string("id").orEmpty()
                    val rec = existing[studentId]
                    val lockedNfc = rec?.nonBlank("source") == "NFC" && (rec.int("version") ?: 0) > 0
                    val name = listOfNotNull(matched.nonBlank("first_name"), matched.nonBlank("last_name")).joinToString(" ")
                    if (lockedNfc) {
                        savedMessage = "$name already scanned via gate reader ($cardUid)."
                    } else {
                        drafts = drafts + (studentId to "PRESENT")
                        savedMessage = "NFC Tap: Marked $name PRESENT ($cardUid)"
                    }
                } else {
                    savedMessage = "Card $cardUid not assigned in this class."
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

    val filteredRoster = remember(roster, search) {
        if (search.isBlank()) roster
        else {
            val q = search.trim().lowercase(Locale.US)
            roster.filter {
                val n = "${it.nonBlank("first_name").orEmpty()} ${it.nonBlank("last_name").orEmpty()} ${it.nonBlank("student_code").orEmpty()}".lowercase(Locale.US)
                q in n
            }
        }
    }

    Column(Modifier.fillMaxSize().background(brand.canvas)) {
        PageHeading("Class register", "Attendance for $date", onBack = { nav.popBackStack() })
        if (loading) {
            InlineLoading()
            return@Column
        }
        if (error != null && roster.isEmpty()) {
            ErrorState(error!!, offline) { refresh++ }
            return@Column
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { showDatePicker = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(date)
                }
                TextButton(onClick = { runCatching { LocalDate.parse(date) }.getOrNull()?.let { date = it.minusDays(1).toString() } }) { Text("−1d") }
                TextButton(onClick = { runCatching { LocalDate.parse(date) }.getOrNull()?.let { date = it.plusDays(1).toString() } }) { Text("+1d") }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search student in register") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
            )

            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Sensors, contentDescription = null, tint = brand.accentInk, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tap student NFC card or mark below", style = MaterialTheme.typography.labelSmall, color = brand.accentInk)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        val updated = drafts.toMutableMap()
                        filteredRoster.forEach { st ->
                            val sid = st.string("id").orEmpty()
                            val rec = existing[sid]
                            val nfcLocked = rec?.nonBlank("source") == "NFC" && (rec.int("version") ?: 0) > 0
                            if (sid.isNotBlank() && !nfcLocked) updated[sid] = "PRESENT"
                        }
                        drafts = updated
                    }) { Text("All Present") }
                    TextButton(onClick = {
                        val updated = drafts.toMutableMap()
                        filteredRoster.forEach { st ->
                            val sid = st.string("id").orEmpty()
                            val rec = existing[sid]
                            val nfcLocked = rec?.nonBlank("source") == "NFC" && (rec.int("version") ?: 0) > 0
                            if (sid.isNotBlank() && !nfcLocked) updated[sid] = "ABSENT"
                        }
                        drafts = updated
                    }) { Text("All Absent") }
                }
            }

            if (filteredRoster.isEmpty()) {
                EmptyState("No matching students", "Enroll students under Academics or clear your search filter.")
            } else {
                LazyColumn(Modifier.weight(1f)) {
                    items(filteredRoster) { student ->
                        val id = student.string("id").orEmpty()
                        val name = listOfNotNull(student.nonBlank("first_name"), student.nonBlank("last_name")).joinToString(" ")
                        val draft = drafts[id].orEmpty()
                        val rec = existing[id]
                        val nfcLocked = rec?.nonBlank("source") == "NFC" && (rec.int("version") ?: 0) > 0

                        SurfaceCard(modifier = Modifier.padding(vertical = 4.dp)) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(name, style = MaterialTheme.typography.titleMedium, color = brand.ink)
                                        Text(
                                            listOfNotNull(student.nonBlank("student_code"), if (nfcLocked) "NFC locked — use Corrections" else null).joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (nfcLocked) brand.warningInk else brand.muted,
                                        )
                                    }
                                    if (draft.isNotBlank()) StatusBadge(draft, draft == "PRESENT")
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    markStatuses.forEach { status ->
                                        FilterChip(
                                            selected = draft == status,
                                            enabled = !nfcLocked,
                                            onClick = { drafts = drafts + (id to status) },
                                            label = { Text(status.pretty(), style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for manual entry (min 5 chars)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                error?.let {
                    Text(it, color = brand.dangerInk, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
                savedMessage?.let {
                    Text(it, color = brand.successInk, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val marked = roster.mapNotNull { student ->
                            val id = student.string("id").orEmpty()
                            val rec = existing[id]
                            val nfcLocked = rec?.nonBlank("source") == "NFC" && (rec.int("version") ?: 0) > 0
                            val status = drafts[id].orEmpty()
                            if (id.isBlank() || status.isBlank() || nfcLocked) null else Triple(id, status, rec)
                        }
                        if (marked.isEmpty()) {
                            error = "Choose a status for at least one editable student."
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
                                container.repo.bulkAttendance(body)
                                savedMessage = "Saved ${marked.size} student records."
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
                    colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) { Text(if (saving) "Saving…" else "Save register", fontWeight = FontWeight.SemiBold) }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ManualAttendanceDialog(
    container: AppContainer,
    me: Me,
    classes: List<JsonObject>,
    initialClassId: String?,
    initialDate: String,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var classId by remember { mutableStateOf(initialClassId ?: classes.firstOrNull()?.string("id").orEmpty()) }
    var students by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var studentId by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("PRESENT") }
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(classId) {
        if (classId.isNotBlank()) {
            students = runCatching { container.repo.attendanceStudents(classId) }.getOrElse { emptyList() }
            if (students.none { it.string("id") == studentId }) {
                studentId = students.firstOrNull()?.string("id").orEmpty()
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Mark individual attendance") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (classes.isNotEmpty()) {
                    Text("Class", style = MaterialTheme.typography.labelSmall, color = brand.muted)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEach { cls ->
                            val cid = cls.string("id").orEmpty()
                            FilterChip(
                                selected = classId == cid,
                                onClick = { classId = cid },
                                label = { Text("${cls.string("grade").orEmpty()} ${cls.string("section").orEmpty()}") },
                            )
                        }
                    }
                }
                if (students.isNotEmpty()) {
                    Text("Student", style = MaterialTheme.typography.labelSmall, color = brand.muted)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        students.forEach { st ->
                            val sid = st.string("id").orEmpty()
                            FilterChip(
                                selected = studentId == sid,
                                onClick = { studentId = sid },
                                label = { Text(listOfNotNull(st.nonBlank("first_name"), st.nonBlank("last_name")).joinToString(" ")) },
                            )
                        }
                    }
                }
                Text("Status ($initialDate)", style = MaterialTheme.typography.labelSmall, color = brand.muted)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    markStatuses.forEach { s ->
                        FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.pretty()) })
                    }
                }
                LabeledField("Reason", reason, { reason = it; error = null }, singleLine = false)
                error?.let { Text(it, color = brand.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (studentId.isBlank() || reason.trim().length < 5) {
                        error = "Select a student and give a reason (5+ characters)."
                        return@Button
                    }
                    scope.launch {
                        busy = true
                        error = null
                        try {
                            val body = buildJsonObject {
                                put("student_id", studentId)
                                put("date", initialDate)
                                put("status", status)
                                put("reason", reason.trim())
                            }
                            container.repo.manualAttendance(body, classTeacherQuery = me.role == "teacher")
                            onSaved("Attendance recorded for $initialDate.")
                        } catch (t: Throwable) {
                            error = t.friendlyMessage()
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}

@Composable
fun RequestCorrectionDialog(
    container: AppContainer,
    row: JsonObject,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSubmitted: (String) -> Unit,
) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val stId = row.string("student_id") ?: row.string("id").orEmpty()
    val name = listOfNotNull(row.nonBlank("first_name"), row.nonBlank("last_name")).joinToString(" ")
        .ifBlank { row.nonBlank("student_code") ?: "Student" }
    var requestedStatus by remember { mutableStateOf("PRESENT") }
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Request correction · $name") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Date: $defaultDate · Current: ${row.nonBlank("attendance_status") ?: "Unmarked"}", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    markStatuses.forEach { st ->
                        FilterChip(selected = requestedStatus == st, onClick = { requestedStatus = st }, label = { Text(st.pretty()) })
                    }
                }
                LabeledField("Reason for correction", reason, { reason = it; error = null }, singleLine = false)
                error?.let { Text(it, color = brand.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (reason.trim().length < 5) {
                        error = "Explain the correction in at least 5 characters."
                        return@Button
                    }
                    scope.launch {
                        busy = true
                        error = null
                        try {
                            container.repo.createCorrection(
                                buildJsonObject {
                                    put("student_id", stId)
                                    put("date", defaultDate)
                                    put("requested_status", requestedStatus)
                                    put("reason", reason.trim())
                                },
                            )
                            onSubmitted("Correction request submitted.")
                        } catch (t: Throwable) {
                            error = t.friendlyMessage()
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
            ) { Text("Submit request") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}

/**
 * Structured Attendance Rule Builder matching AttendanceRuleBuilder.tsx for
 * immutable `attendance_rule_versions` payloads.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceRuleBuilderEditor(
    rulesJsonText: String,
    onRulesJsonChange: (String) -> Unit,
) {
    val brand = MaterialTheme.brand
    val parsed = remember(rulesJsonText) {
        runCatching { Json.parseToJsonElement(rulesJsonText) as? JsonObject }.getOrNull()
    }
    var absentCutoff by remember(parsed) { mutableStateOf(parsed?.string("absent_cutoff") ?: "11:00") }
    var graceMins by remember(parsed) { mutableStateOf((parsed?.int("absent_finalize_grace_minutes") ?: 15).toString()) }
    var debounceSecs by remember(parsed) { mutableStateOf((parsed?.int("repeat_tap_debounce_seconds") ?: 30).toString()) }
    var clockSkewSecs by remember(parsed) { mutableStateOf((parsed?.int("max_clock_skew_seconds") ?: 60).toString()) }
    var lateCountsAs by remember(parsed) { mutableStateOf(parsed?.string("late_counts_as") ?: "LATE") }
    var allowReentry by remember(parsed) { mutableStateOf(parsed?.bool("allow_reentry") ?: true) }
    var classroomArrival by remember(parsed) { mutableStateOf(parsed?.bool("classroom_tap_implies_arrival") ?: true) }
    var arrivalStart by remember(parsed) { mutableStateOf(parsed?.obj("arrival")?.string("on_time_end") ?: "08:15") }
    var lateEnd by remember(parsed) { mutableStateOf(parsed?.obj("arrival")?.string("late_end") ?: "09:30") }
    var normalDep by remember(parsed) { mutableStateOf(parsed?.obj("departure")?.string("normal_start") ?: "13:30") }
    val initialWeekly = remember(parsed) {
        (parsed?.get("weekly_off") as? JsonArray)?.mapNotNull { it.toString().toIntOrNull() }?.toSet() ?: setOf(7)
    }
    var weeklyOff by remember(parsed) { mutableStateOf(initialWeekly) }
    var notifyArrival by remember(parsed) { mutableStateOf(parsed?.obj("notify")?.bool("arrival") ?: true) }
    var notifyLate by remember(parsed) { mutableStateOf(parsed?.obj("notify")?.bool("late") ?: true) }
    var notifyAbsent by remember(parsed) { mutableStateOf(parsed?.obj("notify")?.bool("absent") ?: true) }
    var notifyDeparture by remember(parsed) { mutableStateOf(parsed?.obj("notify")?.bool("departure") ?: false) }

    fun emitJson() {
        val obj = buildJsonObject {
            put("arrival", buildJsonObject {
                put("on_time_end", arrivalStart)
                put("late_end", lateEnd)
            })
            put("departure", buildJsonObject {
                put("normal_start", normalDep)
            })
            put("absent_cutoff", absentCutoff)
            put("absent_finalize_grace_minutes", (graceMins.toIntOrNull() ?: 15).coerceIn(0, 360))
            put("repeat_tap_debounce_seconds", (debounceSecs.toIntOrNull() ?: 30).coerceIn(1, 600))
            put("max_clock_skew_seconds", (clockSkewSecs.toIntOrNull() ?: 60).coerceIn(1, 300))
            put("late_counts_as", lateCountsAs)
            put("allow_reentry", allowReentry)
            put("classroom_tap_implies_arrival", classroomArrival)
            put("weekly_off", buildJsonArray { weeklyOff.sorted().forEach { add(JsonPrimitive(it)) } })
            put("notify", buildJsonObject {
                put("arrival", notifyArrival)
                put("late", notifyLate)
                put("absent", notifyAbsent)
                put("departure", notifyDeparture)
            })
        }
        onRulesJsonChange(obj.toString())
    }

    LaunchedEffect(Unit) {
        if (rulesJsonText.isBlank()) emitJson()
    }

    SurfaceCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("VISUAL RULE BUILDER", style = MaterialTheme.typography.labelSmall, color = brand.accentInk, fontWeight = FontWeight.Bold)
            LabeledField("On-time arrival end (HH:mm)", arrivalStart, { arrivalStart = it; emitJson() })
            LabeledField("Late window end (HH:mm)", lateEnd, { lateEnd = it; emitJson() })
            LabeledField("Normal departure start (HH:mm)", normalDep, { normalDep = it; emitJson() })
            LabeledField("Absent cutoff (HH:mm)", absentCutoff, { absentCutoff = it; emitJson() })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Grace mins", graceMins, { graceMins = it; emitJson() }, modifier = Modifier.weight(1f))
                LabeledField("Debounce (s)", debounceSecs, { debounceSecs = it; emitJson() }, modifier = Modifier.weight(1f))
            }
            Text("Late counts as", style = MaterialTheme.typography.labelSmall, color = brand.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LATE", "PRESENT").forEach { mode ->
                    FilterChip(selected = lateCountsAs == mode, onClick = { lateCountsAs = mode; emitJson() }, label = { Text(mode) })
                }
            }
            Text("Weekly off days", style = MaterialTheme.typography.labelSmall, color = brand.muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun").forEach { (d, lbl) ->
                    FilterChip(
                        selected = d in weeklyOff,
                        onClick = {
                            weeklyOff = if (d in weeklyOff) weeklyOff - d else weeklyOff + d
                            emitJson()
                        },
                        label = { Text(lbl) },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Allow re-entry", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = allowReentry, onCheckedChange = { allowReentry = it; emitJson() })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Classroom tap counts as arrival", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = classroomArrival, onCheckedChange = { classroomArrival = it; emitJson() })
            }
            Text("Automatic parent notifications", style = MaterialTheme.typography.labelSmall, color = brand.muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    Triple("Arrival", notifyArrival) { v: Boolean -> notifyArrival = v; emitJson() },
                    Triple("Late", notifyLate) { v: Boolean -> notifyLate = v; emitJson() },
                    Triple("Absent", notifyAbsent) { v: Boolean -> notifyAbsent = v; emitJson() },
                    Triple("Departure", notifyDeparture) { v: Boolean -> notifyDeparture = v; emitJson() },
                ).forEach { (lbl, checked, setter) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = checked, onCheckedChange = setter)
                        Text(lbl, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
