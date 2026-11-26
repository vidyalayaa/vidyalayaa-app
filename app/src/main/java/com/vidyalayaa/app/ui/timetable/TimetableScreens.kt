package com.vidyalayaa.app.ui.timetable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.array
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.ui.attendance.AttendanceTabs
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.ShowDatePickerDialog
import com.vidyalayaa.app.ui.components.ShowTimePickerDialog
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatTime
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.todayIso
import com.vidyalayaa.app.util.weekdayName
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CALENDAR_KINDS = mapOf(
    "HOLIDAY" to "Holiday",
    "SCHOOL_EVENT" to "School event",
    "EXAM_DAY" to "Examination day",
    "ACTIVITY" to "Activity",
    "ANNOUNCEMENT" to "Announcement",
    "OTHER" to "Other",
    "WEEKEND_OVERRIDE" to "Weekend override",
    "SHORT_DAY" to "Short day",
)

private val WEEKDAY_LABELS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

private fun hmClock(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return if (raw.length >= 5) raw.substring(0, 5) else raw
}

private fun toSeconds(hm: String): Int {
    val p = hm.split(":")
    val h = p.getOrNull(0)?.toIntOrNull() ?: 0
    val m = p.getOrNull(1)?.toIntOrNull() ?: 0
    val s = p.getOrNull(2)?.toIntOrNull() ?: 0
    return h * 3600 + m * 60 + s
}

@Composable
fun TimetableScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
    basePath: String = "/timetable",
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val role = me.school?.role ?: me.role
    val isParent = basePath.startsWith("/parent/")
    val allowed = me.can("timetable.read") && me.featureOn("timetable")
    val manage = !isParent && role == "school_admin" && me.can("timetable.write")
    val teacher = !isParent && role == "teacher"

    if (!allowed) {
        Column(Modifier.fillMaxSize()) {
            PageHeading("Timetable", "Weekly schedule", onBack = if (isParent) ({ nav.popBackStack() }) else null)
            EmptyState("Timetable unavailable", "Choose an eligible school workspace to view its timetable.")
        }
        return
    }

    var view by remember { mutableStateOf("class") } // class | mine
    val mine = teacher && view == "mine"

    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var classId by remember { mutableStateOf("") }
    var config by remember { mutableStateOf<JsonObject?>(null) }
    var clockObj by remember { mutableStateOf<JsonObject?>(null) }
    var entries by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    var showTimingForm by remember { mutableStateOf(false) }
    var lectureEditor by remember { mutableStateOf<Pair<JsonObject?, Pair<Int?, Int?>>?>(null) }
    var deletingEntry by remember { mutableStateOf<JsonObject?>(null) }
    var retireReason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(basePath, refresh) {
        loading = true
        error = null
        try {
            coroutineScope {
                val c = async { container.api.get("$basePath/classes", mapOf("page_size" to "200")).jsonObject.objects("data") }
                val s = async { container.repo.timetableSettings(basePath) }
                val k = async { runCatching { container.repo.timetableClock(basePath) }.getOrNull() }
                classes = c.await()
                config = s.await()
                clockObj = k.await()
                if (classId.isBlank() && classes.size == 1) {
                    classId = classes.first().string("id").orEmpty()
                } else if (classId.isBlank() && classes.isNotEmpty() && !teacher) {
                    classId = classes.first().string("id").orEmpty()
                }
            }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(basePath, classId, mine, refresh) {
        if (!mine && classId.isBlank()) {
            entries = emptyList()
            return@LaunchedEffect
        }
        loading = true
        error = null
        try {
            val path = if (mine) "$basePath/mine" else "$basePath/classes/$classId/entries"
            entries = container.api.get(path, mapOf("page_size" to "200")).jsonObject.objects("data")
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val classroom = classes.firstOrNull { it.string("id") == classId }
    val settingsObj = config?.obj("settings")
    val configured = config?.bool("configured") == true
    val configuredDays = settingsObj?.array("days")?.mapNotNull { it.toString().toIntOrNull() } ?: listOf(1, 2, 3, 4, 5, 6)
    val breaks = settingsObj?.objects("breaks").orEmpty()

    val clockWeekday = clockObj?.int("weekday")
    val clockTimeStr = clockObj?.nonBlank("time")
    val clockSeconds = clockTimeStr?.let { toSeconds(it) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (manage && classroom != null && configured) {
                ExtendedFloatingActionButton(
                    onClick = { lectureEditor = null to (null to null) },
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add lecture") },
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
                title = "Your school week, clearly planned.",
                subtitle = if (mine) "All your lectures, across your assigned classes and sections."
                else "Class subjects, assigned teachers and lecture times in one weekly view.",
                onBack = if (isParent) ({ nav.popBackStack() }) else null,
                action = {
                    if (manage && config != null) {
                        OutlinedButton(onClick = { showTimingForm = true }) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Timings")
                        }
                    }
                },
            )
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (teacher) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !mine,
                            onClick = { view = "class" },
                            label = { Text("Class Timetable") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                        )
                        FilterChip(
                            selected = mine,
                            onClick = { view = "mine" },
                            label = { Text("My Timetable") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                        )
                    }
                }

                if (clockWeekday != null && clockTimeStr != null) {
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.accentSoft, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${WEEKDAY_LABELS.getOrElse(clockWeekday - 1) { "" }} $clockTimeStr · ${clockObj?.nonBlank("timezone") ?: me.school?.timezone ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accentInk,
                            )
                        }
                    }
                }

                notice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }

                if (!mine && classes.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        classes.forEach { classroomItem ->
                            val lbl = listOfNotNull(
                                classroomItem.nonBlank("grade")?.let { "Class $it" },
                                classroomItem.nonBlank("section"),
                            ).joinToString(" ")
                            FilterChip(
                                selected = classroomItem.string("id") == classId,
                                onClick = { classId = classroomItem.string("id").orEmpty() },
                                label = { Text(lbl.ifBlank { "Class" }) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                            )
                        }
                    }
                }

                if (!configured && config != null) {
                    Surface(shape = RoundedCornerShape(12.dp), color = palette.warningSoft, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (manage) "School timings have not been saved yet. Tap Timings above before adding lectures."
                            else "Your School Admin has not configured school timings yet.",
                            modifier = Modifier.padding(12.dp),
                            color = palette.warningInk,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                when {
                    loading -> InlineLoading()
                    error != null -> ErrorState(error!!, offline) { refresh++ }
                    !mine && classes.isEmpty() -> EmptyState("No classes available", "Timetable classes depend on your assignments or enrollment.")
                    !mine && classroom == null -> EmptyState("Choose a class and section", "Select a class above to view its weekly schedule.")
                    entries.isEmpty() -> EmptyState(
                        if (mine) "No lectures assigned to you" else "No timetable entries",
                        if (manage) "Tap Add lecture to schedule a subject and teacher." else "The timetable for this class has not been published.",
                    )
                    else -> {
                        val groupedDays = entries.groupBy { it.int("weekday") ?: 1 }.toSortedMap()
                        groupedDays.forEach { (dayNum, periods) ->
                            SectionTitle(weekdayName(dayNum - 1))
                            periods.sortedBy { it.nonBlank("starts_at").orEmpty() }.forEach { entry ->
                                val st = hmClock(entry.nonBlank("starts_at"))
                                val et = hmClock(entry.nonBlank("ends_at"))
                                val running = clockWeekday == dayNum && clockSeconds != null &&
                                    clockSeconds >= toSeconds(st) && clockSeconds < toSeconds(et)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (running) palette.accentSoft else palette.surface,
                                    border = BorderStroke(1.dp, if (running) palette.accentInk else palette.line),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.width(64.dp)) {
                                            Text(formatTime(entry.nonBlank("starts_at")), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                            Text(formatTime(entry.nonBlank("ends_at")), style = MaterialTheme.typography.labelSmall, color = palette.muted)
                                        }
                                        Box(Modifier.width(3.dp).height(38.dp).background(if (running) palette.accentInk else palette.accent, RoundedCornerShape(2.dp)))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    entry.nonBlank("subject_label") ?: entry.nonBlank("subject_name") ?: "Subject",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                if (running) {
                                                    Spacer(Modifier.width(6.dp))
                                                    StatusBadge("In progress", positive = true)
                                                }
                                            }
                                            Text(
                                                listOfNotNull(
                                                    entry.nonBlank("teacher_label") ?: entry.nonBlank("teacher_name"),
                                                    entry.nonBlank("class_label") ?: listOfNotNull(entry.nonBlank("grade"), entry.nonBlank("section")).joinToString(" ").takeIf { it.isNotBlank() },
                                                    entry.nonBlank("room")?.let { "Room $it" },
                                                ).joinToString(" · "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.muted,
                                            )
                                            if (entry.bool("assignment_valid") == false) {
                                                Text("Assignment needs review", style = MaterialTheme.typography.labelSmall, color = palette.warningInk)
                                            }
                                        }
                                        if (manage) {
                                            IconButton(onClick = { lectureEditor = entry to (null to null) }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit lecture")
                                            }
                                            IconButton(onClick = { deletingEntry = entry; retireReason = "" }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete lecture", tint = palette.dangerInk)
                                            }
                                        }
                                    }
                                }
                            }
                            if (breaks.isNotEmpty() && configuredDays.contains(dayNum)) {
                                breaks.forEach { brk ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.surfaceMuted,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(brk.nonBlank("label") ?: "Break", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                            Text("${brk.nonBlank("start_time") ?: ""}–${brk.nonBlank("end_time") ?: ""}", style = MaterialTheme.typography.labelSmall, color = palette.muted)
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

    if (showTimingForm && config != null) {
        TimingFormDialog(
            container = container,
            initialConfig = config!!,
            onDismiss = { showTimingForm = false },
            onSaved = { showTimingForm = false; notice = "School timings saved."; refresh++ },
        )
    }

    lectureEditor?.let { (existing, slot) ->
        if (classroom != null && settingsObj != null) {
            LectureFormDialog(
                container = container,
                classroom = classroom,
                settings = settingsObj,
                existingEntry = existing,
                presetDay = slot.first,
                presetPeriod = slot.second,
                onDismiss = { lectureEditor = null },
                onSaved = { lectureEditor = null; notice = "Lecture saved."; refresh++ },
            )
        }
    }

    deletingEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { if (!busy) deletingEntry = null },
            containerColor = palette.surface,
            title = { Text("Delete lecture") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Retire ${entry.nonBlank("subject_label") ?: "this lecture"} from the weekly schedule?")
                    LabeledField("Reason", retireReason, { retireReason = it })
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy && retireReason.trim().length >= 3,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching { container.repo.retireResource("timetable_entries", entry.string("id").orEmpty(), retireReason.trim()) }
                                .onSuccess { deletingEntry = null; notice = "Lecture removed."; refresh++ }
                                .onFailure { notice = it.friendlyMessage() }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.dangerInk, contentColor = palette.onAction),
                ) { Text(if (busy) "Deleting…" else "Delete lecture") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { deletingEntry = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun TimingFormDialog(
    container: AppContainer,
    initialConfig: JsonObject,
    endpoint: String? = null,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val initSettings = initialConfig.obj("settings")
    val expectedVersion = initialConfig.int("version") ?: 0

    var selectedDays by remember {
        mutableStateOf(
            initSettings?.array("days")?.mapNotNull { it.toString().toIntOrNull() } ?: listOf(1, 2, 3, 4, 5, 6),
        )
    }
    var startTime by remember { mutableStateOf(hmClock(initSettings?.nonBlank("start_time")).ifBlank { "08:30" }) }
    var durationStr by remember { mutableStateOf((initSettings?.int("lecture_duration") ?: 45).toString()) }
    var countStr by remember { mutableStateOf((initSettings?.int("lecture_count") ?: 7).toString()) }
    var breaks by remember {
        mutableStateOf<List<Triple<String, String, String>>>(
            initSettings?.objects("breaks")?.map {
                Triple(
                    it.nonBlank("label") ?: "Break",
                    hmClock(it.nonBlank("start_time")).ifBlank { "11:00" },
                    hmClock(it.nonBlank("end_time")).ifBlank { "11:20" },
                )
            } ?: emptyList(),
        )
    }
    var periods by remember {
        mutableStateOf<List<List<String>>>(
            initSettings?.objects("periods")?.mapIndexed { idx, p ->
                listOf(
                    (p.int("number") ?: (idx + 1)).toString(),
                    p.nonBlank("label") ?: "Lecture ${idx + 1}",
                    hmClock(p.nonBlank("start_time")),
                    hmClock(p.nonBlank("end_time")),
                )
            } ?: emptyList(),
        )
    }
    var showTimePickerFor by remember { mutableStateOf<Pair<String, String>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun generatePeriods() {
        val dur = durationStr.toIntOrNull() ?: 0
        val cnt = countStr.toIntOrNull() ?: 0
        if (dur !in 5..180 || cnt !in 1..16) {
            error = "Choose 1–16 lectures and duration 5–180 minutes."
            return
        }
        val sortedBreaks = breaks.map { (_, s, e) -> (toSeconds(s) / 60) to (toSeconds(e) / 60) }.sortedBy { it.first }
        var cur = toSeconds(startTime) / 60
        val generated = mutableListOf<List<String>>()
        for (i in 1..cnt) {
            for ((bs, be) in sortedBreaks) {
                if (cur < be && cur + dur > bs) cur = be
            }
            if (cur + dur >= 1440) {
                error = "Lectures exceed one day; reduce count or duration."
                return
            }
            val sStr = String.format(Locale.US, "%02d:%02d", cur / 60, cur % 60)
            val eMin = cur + dur
            val eStr = String.format(Locale.US, "%02d:%02d", eMin / 60, eMin % 60)
            val oldLabel = periods.getOrNull(i - 1)?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "Lecture $i"
            generated.add(listOf(i.toString(), oldLabel, sStr, eStr))
            cur = eMin
        }
        periods = generated
        error = null
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("School timings") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("School days", style = MaterialTheme.typography.titleSmall)
                WEEKDAY_LABELS.forEachIndexed { idx, name ->
                    val d = idx + 1
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = d in selectedDays,
                            onCheckedChange = { c ->
                                selectedDays = if (c) (selectedDays + d).distinct().sorted() else selectedDays.filter { it != d }
                            },
                        )
                        Text(name, style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedButton(onClick = { showTimePickerFor = "start" to startTime }, modifier = Modifier.fillMaxWidth()) {
                    Text("School start: $startTime")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledField("Duration (min)", durationStr, { durationStr = it }, modifier = Modifier.weight(1f))
                    LabeledField("Lectures", countStr, { countStr = it }, modifier = Modifier.weight(1f))
                }
                Text("Breaks", style = MaterialTheme.typography.titleSmall)
                breaks.forEachIndexed { idx, (lbl, s, e) ->
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.surfaceMuted, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LabeledField("Break ${idx + 1}", lbl, { v -> breaks = breaks.mapIndexed { i, b -> if (i == idx) b.copy(first = v) else b } })
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { showTimePickerFor = "bs:$idx" to s }, modifier = Modifier.weight(1f)) { Text("Start $s") }
                                OutlinedButton(onClick = { showTimePickerFor = "be:$idx" to e }, modifier = Modifier.weight(1f)) { Text("End $e") }
                                TextButton(onClick = { breaks = breaks.filterIndexed { i, _ -> i != idx } }) { Text("×") }
                            }
                        }
                    }
                }
                if (breaks.size < 10) {
                    OutlinedButton(onClick = { breaks = breaks + Triple("Break", "11:00", "11:20") }, modifier = Modifier.fillMaxWidth()) {
                        Text("Add break")
                    }
                }
                Button(
                    onClick = { generatePeriods() },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceMuted, contentColor = palette.ink),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Generate lecture times") }
                periods.forEach { p ->
                    Text("${p[1]}: ${p[2]}–${p[3]}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    if (periods.isEmpty()) generatePeriods()
                    if (periods.isEmpty() || selectedDays.isEmpty()) {
                        error = "Select at least one school day and generate lecture periods."
                        return@Button
                    }
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            val body = buildJsonObject {
                                put("expected_version", expectedVersion)
                                put(
                                    "settings",
                                    buildJsonObject {
                                        put("days", buildJsonArray { selectedDays.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } })
                                        put("start_time", startTime)
                                        put("lecture_duration", durationStr.toIntOrNull() ?: 45)
                                        put("lecture_count", countStr.toIntOrNull() ?: periods.size)
                                        put(
                                            "breaks",
                                            buildJsonArray {
                                                breaks.forEach { (l, s, e) ->
                                                    add(buildJsonObject {
                                                        put("label", l.trim().ifBlank { "Break" })
                                                        put("start_time", s)
                                                        put("end_time", e)
                                                    })
                                                }
                                            },
                                        )
                                        put(
                                            "periods",
                                            buildJsonArray {
                                                periods.forEach { p ->
                                                    add(buildJsonObject {
                                                        put("number", p[0].toIntOrNull() ?: 1)
                                                        put("label", p[1])
                                                        put("start_time", p[2])
                                                        put("end_time", p[3])
                                                    })
                                                }
                                            },
                                        )
                                    },
                                )
                            }
                            if (endpoint.isNullOrBlank()) {
                                container.repo.updateTimetableSettings(body)
                            } else {
                                container.api.put(endpoint, body)
                            }
                            onSaved()
                        } catch (e: Throwable) {
                            error = e.friendlyMessage()
                        } finally {
                            busy = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save timings") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )

    showTimePickerFor?.let { (tag, initialHm) ->
        ShowTimePickerDialog(
            initialHm = initialHm,
            onDismiss = { showTimePickerFor = null },
            onSelected = { chosen ->
                if (tag == "start") startTime = chosen
                else if (tag.startsWith("bs:")) {
                    val idx = tag.substringAfter("bs:").toIntOrNull()
                    if (idx != null) breaks = breaks.mapIndexed { i, b -> if (i == idx) b.copy(second = chosen) else b }
                } else if (tag.startsWith("be:")) {
                    val idx = tag.substringAfter("be:").toIntOrNull()
                    if (idx != null) breaks = breaks.mapIndexed { i, b -> if (i == idx) b.copy(third = chosen) else b }
                }
                showTimePickerFor = null
            },
        )
    }
}

@Composable
private fun LectureFormDialog(
    container: AppContainer,
    classroom: JsonObject,
    settings: JsonObject,
    existingEntry: JsonObject?,
    presetDay: Int?,
    presetPeriod: Int?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val days = settings.array("days")?.mapNotNull { it.toString().toIntOrNull() } ?: listOf(1, 2, 3, 4, 5, 6)
    val periods = settings.objects("periods")

    var assignments by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var weekday by remember { mutableIntStateOf(existingEntry?.int("weekday") ?: presetDay ?: days.first()) }
    var periodKey by remember {
        mutableStateOf(
            if (existingEntry != null) {
                val st = hmClock(existingEntry.nonBlank("starts_at"))
                val et = hmClock(existingEntry.nonBlank("ends_at"))
                periods.firstOrNull { hmClock(it.nonBlank("start_time")) == st && hmClock(it.nonBlank("end_time")) == et }
                    ?.int("number")?.toString() ?: "legacy"
            } else {
                (presetPeriod ?: periods.firstOrNull()?.int("number") ?: 1).toString()
            },
        )
    }
    var subjectId by remember { mutableStateOf(existingEntry?.string("subject_id").orEmpty()) }
    var teacherId by remember { mutableStateOf(existingEntry?.string("teacher_id").orEmpty()) }
    var room by remember { mutableStateOf(existingEntry?.nonBlank("room").orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(classroom) {
        loading = true
        runCatching { container.repo.timetableClassAssignments(classroom.string("id").orEmpty()) }
            .onSuccess { assignments = it.objects("data") }
            .onFailure { error = it.friendlyMessage() }
        loading = false
    }

    val subjectChoices = assignments.associate { (it.string("subject_id") ?: "") to (it.nonBlank("subject_label") ?: "Subject") }
    val teacherChoices = assignments.filter { it.string("subject_id") == subjectId }
        .associate { (it.string("teacher_id") ?: "") to (it.nonBlank("teacher_label") ?: "Teacher") }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text(if (existingEntry != null) "Edit lecture" else "Add lecture") },
        text = {
            if (loading) {
                InlineLoading()
            } else {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectField(
                        label = "Day",
                        value = weekday.toString(),
                        options = days.map { it.toString() },
                        labels = days.associate { it.toString() to WEEKDAY_LABELS.getOrElse(it - 1) { "Day $it" } },
                        onChange = { weekday = it.toIntOrNull() ?: weekday },
                    )
                    val pMap = buildMap {
                        if (periodKey == "legacy" && existingEntry != null) {
                            put("legacy", "Existing: ${hmClock(existingEntry.nonBlank("starts_at"))}–${hmClock(existingEntry.nonBlank("ends_at"))}")
                        }
                        periods.forEach { p ->
                            val num = (p.int("number") ?: 1).toString()
                            put(num, "${p.nonBlank("label") ?: "Period $num"} · ${hmClock(p.nonBlank("start_time"))}–${hmClock(p.nonBlank("end_time"))}")
                        }
                    }
                    SelectField(
                        label = "Lecture period",
                        value = periodKey,
                        options = pMap.keys.toList(),
                        labels = pMap,
                        onChange = { periodKey = it },
                    )
                    SelectField(
                        label = "Subject",
                        value = subjectId,
                        options = listOf("") + subjectChoices.keys,
                        labels = mapOf("" to "Select a class subject") + subjectChoices,
                        onChange = { subjectId = it; teacherId = "" },
                    )
                    SelectField(
                        label = "Assigned teacher",
                        value = teacherId,
                        options = listOf("") + teacherChoices.keys,
                        labels = mapOf("" to if (subjectId.isBlank()) "Choose subject first" else "Select teacher") + teacherChoices,
                        onChange = { teacherId = it },
                    )
                    LabeledField("Room (optional)", room, { room = it })
                    if (assignments.isEmpty()) {
                        Text(
                            "No active subject-teacher assignments found for this class. Configure them in Academics first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.warningInk,
                        )
                    }
                    error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && subjectId.isNotBlank() && teacherId.isNotBlank(),
                onClick = {
                    val chosenPeriod = periods.firstOrNull { (it.int("number") ?: 0).toString() == periodKey }
                    val st = chosenPeriod?.nonBlank("start_time") ?: hmClock(existingEntry?.nonBlank("starts_at"))
                    val et = chosenPeriod?.nonBlank("end_time") ?: hmClock(existingEntry?.nonBlank("ends_at"))
                    if (st.isBlank() || et.isBlank()) {
                        error = "Select a valid lecture period."
                        return@Button
                    }
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            val body = buildJsonObject {
                                put("class_id", classroom.string("id").orEmpty())
                                put("subject_id", subjectId)
                                put("teacher_id", teacherId)
                                put("weekday", weekday)
                                put("starts_at", st)
                                put("ends_at", et)
                                if (room.trim().isNotEmpty()) put("room", room.trim()) else put("room", JsonNull)
                            }
                            if (existingEntry == null) {
                                container.repo.create("timetable_entries", body)
                            } else {
                                container.repo.update("timetable_entries", existingEntry.string("id").orEmpty(), body)
                            }
                            onSaved()
                        } catch (e: Throwable) {
                            error = e.friendlyMessage()
                        } finally {
                            busy = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save lecture") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun CalendarScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
    basePath: String = "/calendar",
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val role = me.school?.role ?: me.role
    val isParent = basePath.startsWith("/parent/")
    val allowed = me.can("calendar.read")
    val canManage = !isParent && role == "school_admin" && me.can("calendar.write")

    if (!allowed) {
        Column(Modifier.fillMaxSize()) {
            PageHeading("School calendar", "Holidays & events", onBack = if (isParent) ({ nav.popBackStack() }) else null)
            EmptyState("Calendar unavailable", "Sign in to your school to see its calendar.")
        }
        return
    }

    var month by remember { mutableStateOf(YearMonth.now()) }
    var filterKind by remember { mutableStateOf("") }
    var filterClassId by remember { mutableStateOf("") }
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var events by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedDate by remember { mutableStateOf(todayIso()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }

    var showEditor by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<JsonObject?>(null) }
    var deletingEvent by remember { mutableStateOf<JsonObject?>(null) }
    var deletingBusy by remember { mutableStateOf(false) }

    LaunchedEffect(basePath) {
        classes = runCatching { container.api.get("$basePath/classes", mapOf("page_size" to "200")).jsonObject.objects("data") }
            .getOrDefault(emptyList())
    }

    LaunchedEffect(basePath, month, filterKind, filterClassId, refresh) {
        loading = true
        error = null
        try {
            val q = buildMap {
                put("from", month.atDay(1).toString())
                put("to", month.atEndOfMonth().toString())
                if (filterKind.isNotBlank()) put("kind", filterKind)
                if (filterClassId.isNotBlank()) put("class_ids", filterClassId)
            }
            events = container.api.get("$basePath/events", q).jsonObject.objects("data")
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    fun kindColor(k: String): Color = when (k) {
        "HOLIDAY" -> palette.dangerInk
        "EXAM_DAY" -> palette.warningInk
        "SCHOOL_EVENT", "ACTIVITY" -> palette.accentInk
        else -> palette.ink
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = { editingEvent = null; showEditor = true },
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add event") },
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
                "Your school year, at a glance.",
                if (canManage) "Plan school days, celebrations and everything in between." else "The dates that matter to your school day.",
                onBack = if (isParent) ({ nav.popBackStack() }) else null,
            )
            if (!isParent && role in listOf("school_admin", "principal", "teacher")) {
                AttendanceTabs("calendar", me, nav)
            }
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                notice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }

                SurfaceCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month") }
                        Text(
                            month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Filled.ChevronRight, contentDescription = "Next month") }
                    }
                    // Month visual grid
                    val firstDow = (month.atDay(1).dayOfWeek.value) % 7 // Sun=0..Sat=6
                    val daysInMonth = month.lengthOfMonth()
                    Row(Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                            Text(d, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = palette.muted, modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    val cells = List(firstDow) { null } + (1..daysInMonth).map { it }
                    val padded = cells + List((7 - cells.size % 7) % 7) { null }
                    padded.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            week.forEach { d ->
                                if (d == null) {
                                    Spacer(Modifier.weight(1f).height(38.dp))
                                } else {
                                    val iso = month.atDay(d).toString()
                                    val dayEvents = events.filter { ev ->
                                        val s = ev.nonBlank("start_date") ?: ev.nonBlank("on_date") ?: ""
                                        val e = ev.nonBlank("end_date") ?: ev.nonBlank("ends_on") ?: s
                                        iso >= s && iso <= e
                                    }
                                    val selected = iso == selectedDate
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) palette.accentSoft else Color.Transparent)
                                            .border(
                                                width = if (iso == todayIso() || selected) 1.dp else 0.dp,
                                                color = if (selected) palette.accentInk else if (iso == todayIso()) palette.accent else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp),
                                            )
                                            .clickable { selectedDate = iso },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(d.toString(), style = MaterialTheme.typography.bodySmall, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                            if (dayEvents.isNotEmpty()) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    dayEvents.take(3).forEach { ev ->
                                                        Box(Modifier.size(4.dp).clip(CircleShape).background(kindColor(ev.nonBlank("kind") ?: "OTHER")))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) {
                            SelectField(
                                label = "Event type",
                                value = filterKind,
                                options = listOf("") + CALENDAR_KINDS.keys,
                                labels = mapOf("" to "All types") + CALENDAR_KINDS,
                                onChange = { filterKind = it },
                            )
                        }
                        if (classes.isNotEmpty()) {
                            Box(Modifier.weight(1f)) {
                                SelectField(
                                    label = "Class",
                                    value = filterClassId,
                                    options = listOf("") + classes.mapNotNull { it.string("id") },
                                    labels = mapOf("" to "All classes") + classes.associate {
                                        (it.string("id") ?: "") to "Class ${it.nonBlank("grade") ?: ""} · ${it.nonBlank("section") ?: ""}"
                                    },
                                    onChange = { filterClassId = it },
                                )
                            }
                        }
                    }
                }

                when {
                    loading -> InlineLoading()
                    error != null -> ErrorState(error!!, offline) { refresh++ }
                    else -> {
                        val dayEvents = events.filter { ev ->
                            val s = ev.nonBlank("start_date") ?: ev.nonBlank("on_date") ?: ""
                            val e = ev.nonBlank("end_date") ?: ev.nonBlank("ends_on") ?: s
                            selectedDate >= s && selectedDate <= e
                        }
                        if (dayEvents.isNotEmpty()) {
                            SectionTitle("On ${formatDate(selectedDate)}")
                            dayEvents.forEach { ev ->
                                CalendarEventCard(
                                    event = ev,
                                    canManage = canManage,
                                    onEdit = { editingEvent = ev; showEditor = true },
                                    onDelete = { deletingEvent = ev },
                                )
                            }
                        }
                        SectionTitle("All events this month (${events.size})")
                        if (events.isEmpty()) {
                            EmptyState("Nothing scheduled", "No events in this month.")
                        } else {
                            events.forEach { ev ->
                                CalendarEventCard(
                                    event = ev,
                                    canManage = canManage,
                                    onEdit = { editingEvent = ev; showEditor = true },
                                    onDelete = { deletingEvent = ev },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        CalendarEventEditorDialog(
            container = container,
            existingEvent = editingEvent,
            defaultDate = selectedDate,
            classes = classes,
            onDismiss = { showEditor = false },
            onSaved = {
                showEditor = false
                notice = if (editingEvent == null) "Calendar event created." else "Calendar event updated."
                refresh++
            },
        )
    }

    deletingEvent?.let { ev ->
        AlertDialog(
            onDismissRequest = { if (!deletingBusy) deletingEvent = null },
            containerColor = palette.surface,
            title = { Text("Delete event") },
            text = { Text("Delete \"${ev.nonBlank("title") ?: "event"}\"?") },
            confirmButton = {
                Button(
                    enabled = !deletingBusy,
                    onClick = {
                        deletingBusy = true
                        scope.launch {
                            runCatching {
                                val id = ev.string("id").orEmpty()
                                val ver = ev.int("version")
                                val body = buildJsonObject {
                                    if (ver != null) put("expected_version", ver)
                                }
                                container.api.delete(
                                    "/calendar/events/$id",
                                    idempotencyKey = "calendar-delete-$id-${ver ?: 0}",
                                )
                                container.repo.deleteCalendarEvent(id)
                            }.onSuccess {
                                deletingEvent = null
                                notice = "Event deleted."
                                refresh++
                            }.onFailure { notice = it.friendlyMessage() }
                            deletingBusy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.dangerInk, contentColor = palette.onAction),
                ) { Text(if (deletingBusy) "Deleting…" else "Delete") }
            },
            dismissButton = { TextButton(enabled = !deletingBusy, onClick = { deletingEvent = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun CalendarEventCard(
    event: JsonObject,
    canManage: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val start = event.nonBlank("start_date") ?: event.nonBlank("on_date")
    val end = event.nonBlank("end_date") ?: event.nonBlank("ends_on")
    val kind = event.nonBlank("kind") ?: "OTHER"
    SurfaceCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(event.nonBlank("title") ?: event.nonBlank("label") ?: "Event", style = MaterialTheme.typography.titleMedium)
                Text(
                    buildString {
                        append(formatDate(start))
                        if (!end.isNullOrBlank() && end != start) append(" – ${formatDate(end)}")
                        event.nonBlank("audience")?.let { append(" · ${if (it == "SCHOOL") "Entire school" else "Selected classes"}") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
                event.nonBlank("description")?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
            }
            StatusBadge(CALENDAR_KINDS[kind] ?: kind.pretty(), positive = kind in listOf("SCHOOL_EVENT", "ACTIVITY"))
        }
        if (canManage) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit) { Text("Edit") }
                OutlinedButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun CalendarEventEditorDialog(
    container: AppContainer,
    existingEvent: JsonObject?,
    defaultDate: String,
    classes: List<JsonObject>,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(existingEvent?.nonBlank("title").orEmpty()) }
    var description by remember { mutableStateOf(existingEvent?.nonBlank("description").orEmpty()) }
    var kind by remember { mutableStateOf(existingEvent?.nonBlank("kind") ?: "SCHOOL_EVENT") }
    var start by remember { mutableStateOf(existingEvent?.nonBlank("start_date") ?: defaultDate) }
    var end by remember { mutableStateOf(existingEvent?.nonBlank("end_date") ?: defaultDate) }
    var audience by remember { mutableStateOf(existingEvent?.nonBlank("audience") ?: "SCHOOL") }
    var selectedClassIds by remember {
        mutableStateOf<List<String>>(existingEvent?.array("class_ids")?.map { it.toString().trim('"') } ?: emptyList())
    }
    var pickDateFor by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text(if (existingEvent != null) "Edit calendar event" else "Add calendar event") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Title", title, { title = it })
                LabeledField("Description", description, { description = it }, singleLine = false)
                SelectField(
                    label = "Event type",
                    value = kind,
                    options = CALENDAR_KINDS.keys.toList(),
                    labels = CALENDAR_KINDS,
                    onChange = { kind = it },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickDateFor = "start" }, modifier = Modifier.weight(1f)) {
                        Text("Start: ${formatDate(start)}")
                    }
                    OutlinedButton(onClick = { pickDateFor = "end" }, modifier = Modifier.weight(1f)) {
                        Text("End: ${formatDate(end)}")
                    }
                }
                SelectField(
                    label = "Target audience",
                    value = audience,
                    options = listOf("SCHOOL", "CLASSES"),
                    labels = mapOf("SCHOOL" to "Entire school", "CLASSES" to "Specific classes and sections"),
                    onChange = { audience = it; if (it == "SCHOOL") selectedClassIds = emptyList() },
                )
                if (audience == "CLASSES") {
                    Text("${selectedClassIds.size} class(es) selected", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    classes.forEach { c ->
                        val cid = c.string("id").orEmpty()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = cid in selectedClassIds,
                                onCheckedChange = { checked ->
                                    selectedClassIds = if (checked) (selectedClassIds + cid).distinct() else selectedClassIds.filter { it != cid }
                                },
                            )
                            Text("Class ${c.nonBlank("grade") ?: ""} · Section ${c.nonBlank("section") ?: ""}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    if (title.isBlank()) { error = "Give the event a title."; return@Button }
                    if (end < start) { error = "End date cannot precede start date."; return@Button }
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            val body = buildJsonObject {
                                put("title", title.trim())
                                if (description.isNotBlank()) put("description", description.trim()) else put("description", JsonNull)
                                put("kind", kind)
                                put("start_date", start)
                                put("end_date", end)
                                put("audience", audience)
                                put("class_ids", buildJsonArray { selectedClassIds.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } })
                                existingEvent?.int("version")?.let { put("expected_version", it) }
                            }
                            if (existingEvent == null) {
                                container.repo.createCalendarEvent(body)
                            } else {
                                container.repo.updateCalendarEvent(existingEvent.string("id").orEmpty(), body)
                            }
                            onSaved()
                        } catch (e: Throwable) {
                            error = e.friendlyMessage()
                        } finally {
                            busy = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save event") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )

    pickDateFor?.let { target ->
        ShowDatePickerDialog(
            initialIso = if (target == "start") start else end,
            onDismiss = { pickDateFor = null },
            onSelected = { chosen ->
                if (target == "start") {
                    start = chosen
                    if (end < chosen) end = chosen
                } else {
                    end = chosen
                }
                pickDateFor = null
            },
        )
    }
}
