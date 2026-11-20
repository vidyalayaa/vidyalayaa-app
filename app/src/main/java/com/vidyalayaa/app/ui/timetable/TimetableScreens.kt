package com.vidyalayaa.app.ui.timetable

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LoadState
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.theme.Lime
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatTime
import com.vidyalayaa.app.util.isoDaysAhead
import com.vidyalayaa.app.util.isoDaysAgo
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.weekdayName
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Composable
fun TimetableScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val teacher = me.role == "teacher"
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var classId by remember { mutableStateOf<String?>(null) }
    var entries by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }
    val canWrite = me.role == "school_admin" && me.school?.permissions?.contains("timetable.write") == true

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            if (teacher) {
                entries = container.repo.timetableMine().objects("data")
            } else {
                classes = container.repo.timetableClasses()
                if (classId == null) classId = classes.firstOrNull()?.string("id")
            }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(classId) {
        val id = classId ?: return@LaunchedEffect
        if (teacher) return@LaunchedEffect
        loading = true
        try {
            entries = container.repo.timetableClass(id, null).objects("data")
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canWrite) {
                ExtendedFloatingActionButton(
                    onClick = { nav.navigate("resource-detail/timetable_entries/new") },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add period") },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PageHeading(
                "Timetable",
                if (teacher) "Your weekly schedule" else "Class periods and rooms",
                action = {
                    if (me.school?.permissions?.contains("timetable.read") == true) {
                        TextButton(onClick = { refresh++ }) { Text("Refresh") }
                    }
                },
            )
            if (classes.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().horizontalScrollUi().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    classes.take(12).forEach { classroom ->
                        FilterChip(
                            selected = classroom.string("id") == classId,
                            onClick = { classId = classroom.string("id") },
                            label = {
                                Text(
                                    listOfNotNull(classroom.nonBlank("grade"), classroom.nonBlank("section"))
                                        .joinToString(" "),
                                )
                            },
                        )
                    }
                }
            }
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error!!, offline) { refresh++ }
                entries.isEmpty() -> EmptyState("No timetable entries", "The timetable for this class has not been published.")
                else -> Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp).padding(bottom = 88.dp),
                ) {
                    entries.groupBy { it.int("weekday") ?: 1 }.toSortedMap().forEach { (day, periods) ->
                        SectionTitle(weekdayName(day - 1))
                        periods.forEach { entry ->
                            SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(
                                        Modifier.width(68.dp),
                                    ) {
                                        Text(
                                            formatTime(entry.nonBlank("starts_at")),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            formatTime(entry.nonBlank("ends_at")),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Box(
                                        Modifier.width(3.dp).height(36.dp)
                                            .background(Lime, RoundedCornerShape(2.dp)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            entry.nonBlank("subject_label") ?: entry.nonBlank("subject_name")
                                                ?: entry.nonBlank("subject") ?: "Subject",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            listOfNotNull(
                                                entry.nonBlank("teacher_label") ?: entry.nonBlank("teacher_name"),
                                                entry.nonBlank("class_label") ?: listOfNotNull(
                                                    entry.nonBlank("grade"), entry.nonBlank("section"),
                                                ).joinToString(" "),
                                                entry.nonBlank("room")?.let { "Room $it" },
                                            ).filter { it.isNotBlank() }.joinToString(" · "),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (entry["assignment_valid"]?.toString() == "false") {
                                        StatusBadge("Check assignment", false)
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
private fun Modifier.horizontalScrollUi(): Modifier {
    val state = rememberScrollState()
    return this.then(Modifier.horizontalScroll(state))
}

@Composable
fun CalendarScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var month by remember { mutableStateOf(java.time.YearMonth.now()) }
    var events by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }
    val canWrite = me.role == "school_admin" && me.school?.permissions?.contains("calendar.write") == true

    LaunchedEffect(month, refresh) {
        loading = true
        error = null
        try {
            events = container.repo.calendarEvents(
                mapOf(
                    "from" to month.atDay(1).toString(),
                    "to" to month.atEndOfMonth().toString(),
                ),
            ).objects("data")
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canWrite) {
                ExtendedFloatingActionButton(
                    onClick = { showCreate = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add event") },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            PageHeading("School calendar", "Holidays, exams and events")
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹") }
                Text(
                    month.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.ENGLISH)),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { month = month.plusMonths(1) }) { Text("›") }
            }
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error!!, offline) { refresh++ }
                events.isEmpty() -> EmptyState("Nothing scheduled", "No events in this month.")
                else -> Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 88.dp)) {
                    events.groupBy { it.nonBlank("start_date") ?: it.nonBlank("on_date") ?: "" }
                        .toSortedMap().forEach { (date, items) ->
                            SectionTitle(formatDate(date))
                            items.forEach { event ->
                                SurfaceCard(modifier = Modifier.padding(bottom = 6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                event.nonBlank("title") ?: event.nonBlank("label") ?: "Event",
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            val end = event.nonBlank("end_date") ?: event.nonBlank("ends_on")
                                            if (!end.isNullOrBlank() && end != date) {
                                                Text(
                                                    "Until " + formatDate(end),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            event.nonBlank("description")?.let {
                                                Text(
                                                    it,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        StatusBadge((event.nonBlank("kind") ?: "EVENT").pretty())
                                    }
                                }
                            }
                        }
                }
            }
        }
    }

    if (showCreate) {
        CalendarEventDialog(
            onDismiss = { showCreate = false },
            onCreate = { title, description, kind, start, end ->
                container.api.post(
                    "/calendar/events",
                    buildJsonObject {
                        put("title", title)
                        put("description", description)
                        put("kind", kind)
                        put("start_date", start)
                        put("end_date", end)
                        put("audience", "SCHOOL")
                        put("class_ids", kotlinx.serialization.json.JsonArray(emptyList()))
                    },
                    idempotencyKey = java.util.UUID.randomUUID().toString(),
                )
                showCreate = false
                refresh++
            },
        )
    }
}

@Composable
private fun CalendarEventDialog(
    onDismiss: () -> Unit,
    onCreate: suspend (String, String, String, String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("SCHOOL_EVENT") }
    var start by remember { mutableStateOf(com.vidyalayaa.app.util.todayIso()) }
    var end by remember { mutableStateOf(com.vidyalayaa.app.util.todayIso()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New calendar event") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                com.vidyalayaa.app.ui.components.LabeledField("Title", title, { title = it })
                Spacer(Modifier.height(8.dp))
                com.vidyalayaa.app.ui.resources.SelectField(
                    label = "Type",
                    value = kind,
                    options = listOf("HOLIDAY", "SCHOOL_EVENT", "EXAM_DAY", "ACTIVITY", "ANNOUNCEMENT", "OTHER", "SHORT_DAY"),
                    onChange = { kind = it },
                )
                Spacer(Modifier.height(8.dp))
                com.vidyalayaa.app.ui.components.LabeledField("Start date", start, { start = it })
                Spacer(Modifier.height(8.dp))
                com.vidyalayaa.app.ui.components.LabeledField("End date", end, { end = it })
                Spacer(Modifier.height(8.dp))
                com.vidyalayaa.app.ui.components.LabeledField(
                    "Description", description, { description = it }, singleLine = false,
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    if (title.isBlank()) { error = "Give the event a title."; return@TextButton }
                    busy = true
                    scope.launch {
                        try {
                            onCreate(title, description, kind, start, end)
                        } catch (e: Exception) {
                            error = e.message
                        } finally {
                            busy = false
                        }
                    }
                },
            ) { Text(if (busy) "Saving…" else "Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
