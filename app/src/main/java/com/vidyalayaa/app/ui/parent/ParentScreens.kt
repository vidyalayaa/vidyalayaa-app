package com.vidyalayaa.app.ui.parent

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.double
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.push.NotificationBus
import com.vidyalayaa.app.ui.fees.FeeReceiptDialog
import com.vidyalayaa.app.ui.fees.MonthlyFeeStatusCardList
import com.vidyalayaa.app.ui.fees.OnlineFeePayDialog
import com.vidyalayaa.app.ui.fees.normalizeFeeStatusLabel
import com.vidyalayaa.app.push.formatNotificationContent
import com.vidyalayaa.app.ui.attendance.RequestCorrectionDialog
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InfoRow
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LoadState
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.PersonAvatar
import com.vidyalayaa.app.ui.components.ProgressRow
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.ShowDatePickerDialog
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.homework.HomeworkScreen
import com.vidyalayaa.app.ui.homework.MaterialsScreen
import com.vidyalayaa.app.ui.notifications.NotificationDeviceCard
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.ui.results.AcademicStudentView
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.ui.timetable.CalendarScreen
import com.vidyalayaa.app.ui.timetable.TimetableScreen
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatDateTime
import com.vidyalayaa.app.util.formatMoney
import com.vidyalayaa.app.util.formatNumber
import com.vidyalayaa.app.util.formatTime
import com.vidyalayaa.app.util.isoDaysAgo
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.todayIso
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.LocalDate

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
    // Delegate dedicated full-experience tabs directly to child-scoped feature screens
    when (section) {
        "calendar" -> {
            CalendarScreen(container, me, nav, basePath = "/parent/children/$childId/calendar")
            return
        }
        "timetable" -> {
            TimetableScreen(container, me, nav, basePath = "/parent/children/$childId/timetable")
            return
        }
        "homework" -> {
            HomeworkScreen(container, me, nav, basePath = "/parent/children/$childId/homework")
            return
        }
    }

    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var refresh by remember { mutableIntStateOf(0) }
    val notifTick by NotificationBus.updates.collectAsStateWithLifecycle()
    var notice by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }

    var correctionRow by remember { mutableStateOf<JsonObject?>(null) }
    var materialSelection by remember { mutableStateOf<Pair<String, String>?>(null) }
    var receiptDialog by remember { mutableStateOf<Pair<JsonObject, JsonObject?>?>(null) }
    var onlinePayIds by remember { mutableStateOf<List<String>?>(null) }
    var showOnlinePay by remember { mutableStateOf(false) }
    var showRequestReport by remember { mutableStateOf(false) }

    LaunchedEffect(childId, section, refresh, notifTick) {
        if (section == "results") {
            state = LoadState.Ready(JsonObject(emptyMap()))
            return@LaunchedEffect
        }
        state = LoadState.Loading
        try {
            val value = when (section) {
                "profile", "students" -> container.repo.parentProfile(childId)
                "attendance" -> container.repo.parentSection(
                    childId, "attendance",
                    mapOf("from" to isoDaysAgo(60), "to" to todayIso()),
                )
                else -> container.repo.parentSection(childId, section)
            }
            state = LoadState.Ready(value)
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    if (materialSelection != null) {
        val (cid, sid) = materialSelection!!
        MaterialsScreen(
            container = container,
            me = me,
            nav = nav,
            basePath = "/parent/children/$childId/materials",
            presetClassId = cid,
            presetSubjectId = sid,
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        PageHeading(
            title = parentTabs.firstOrNull { it.first == section }?.second ?: section.pretty(),
            subtitle = "Family workspace",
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
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        when (val current = state) {
            LoadState.Loading -> InlineLoading()
            is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
            is LoadState.Ready -> Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                notice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }
                actionError?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }

                when (section) {
                    "profile", "students" -> ProfileSection(container, childId, current.value)
                    "attendance" -> AttendanceSection(
                        value = current.value,
                        canCorrect = me.can("attendance.correct_request"),
                        onRequestCorrection = { row -> correctionRow = row },
                    )
                    "results" -> ParentResultsTab(container, me, childId)
                    "fees" -> FeesSection(
                        value = current.value,
                        onOpenPayments = { nav.navigate("parent-section/$childId/payments") { launchSingleTop = true } },
                        onPayOnline = { ids ->
                            onlinePayIds = ids
                            showOnlinePay = true
                        },
                    )
                    "academics" -> AcademicsSection(current.value) { cid, sid -> materialSelection = cid to sid }
                    "reports" -> ReportsSection(
                        value = current.value,
                        onRequestReport = { showRequestReport = true },
                        onDownloadReport = { rid, fmt ->
                            scope.launch {
                                runCatching {
                                    val ticket = container.repo.reportDownload(rid)
                                    val url = ticket.nonBlank("url") ?: error("Download URL unavailable.")
                                    val ext = if (fmt == "CSV") "csv" else "pdf"
                                    val mime = if (fmt == "CSV") "text/csv" else "application/pdf"
                                    container.files.downloadAndOpen(container.api, url, "child-report.$ext", mime)
                                    notice = "Downloaded report."
                                }.onFailure { actionError = it.friendlyMessage() }
                            }
                        },
                    )
                    "payments" -> PaymentsSection(
                        value = current.value,
                        onViewReceipt = { pid ->
                            scope.launch {
                                runCatching {
                                    val payment = container.api.get("/fees/payments/$pid").jsonObject
                                    receiptDialog = (payment.obj("receipt_snapshot") ?: payment) to payment
                                }.onFailure { actionError = it.friendlyMessage() }
                            }
                        },
                        onDownloadPdf = { pid, rno ->
                            scope.launch {
                                runCatching {
                                    container.files.downloadAndOpen(
                                        container.api,
                                        "/fees/payments/$pid/receipt",
                                        "receipt-$rno.pdf",
                                        "application/pdf",
                                    )
                                }.onSuccess { notice = "Downloaded PDF receipt $rno." }
                                    .onFailure { actionError = it.friendlyMessage() }
                            }
                        },
                    )
                    "notifications" -> {
                        var deviceBusy by remember { mutableStateOf(false) }
                        NotificationDeviceCard(
                            container = container,
                            me = me,
                            busy = deviceBusy,
                            onBusyChange = { deviceBusy = it },
                            onNotice = { actionError = null; notice = it; refresh++ },
                            onError = { notice = null; actionError = it },
                        )
                        RecordsSection(section, current.value)
                    }
                    "corrections" -> {
                        SurfaceCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Request a correction from Attendance records.", style = MaterialTheme.typography.bodySmall, color = palette.muted, modifier = Modifier.weight(1f))
                                TextButton(onClick = { nav.navigate("parent-section/$childId/attendance") { launchSingleTop = true } }) {
                                    Text("Attendance")
                                }
                            }
                        }
                        RecordsSection(section, current.value)
                    }
                    else -> RecordsSection(section, current.value)
                }
            }
        }
    }

    correctionRow?.let { row ->
        RequestCorrectionDialog(
            container = container,
            row = row,
            defaultDate = row.nonBlank("attendance_date") ?: todayIso(),
            onDismiss = { correctionRow = null },
            onSubmitted = { correctionRow = null; notice = "Correction request sent."; refresh++ },
        )
    }

    receiptDialog?.let { (receipt, payment) ->
        FeeReceiptDialog(container = container, receipt = receipt, payment = payment) { receiptDialog = null }
    }

    if (showOnlinePay) {
        val value = (state as? LoadState.Ready<JsonObject>)?.value
        val gw = value?.obj("gateway")
        val monthly = value?.objects("monthly").orEmpty()
        val fees = monthly.flatMap { it.objects("fees") }.ifEmpty { value?.objects("data").orEmpty() }
        val sessionId = fees.firstOrNull()?.nonBlank("academic_session_id").orEmpty()
        if (gw != null && gw.bool("enabled") == true && sessionId.isNotBlank()) {
            OnlineFeePayDialog(
                container = container,
                studentId = childId,
                academicSessionId = sessionId,
                openFees = fees,
                preselectedIds = onlinePayIds,
                gateway = gw,
                onDismiss = { showOnlinePay = false },
                onSettled = {
                    showOnlinePay = false
                    notice = "Online payment verified and receipt generated."
                    refresh++
                },
            )
        }
    }

    if (showRequestReport) {
        RequestChildReportDialog(
            container = container,
            childId = childId,
            csvAllowed = me.featureOn("advanced_reporting"),
            onDismiss = { showRequestReport = false },
            onCreated = { showRequestReport = false; notice = "Report queued."; refresh++ },
        )
    }
}

@Composable
private fun ProfileSection(container: AppContainer, childId: String, value: JsonObject) {
    val student = value.obj("student") ?: value
    val enrollment = student.obj("enrollment") ?: value.obj("enrollment")
    val parent = value.obj("parent")
    val name = listOfNotNull(student.nonBlank("first_name"), student.nonBlank("last_name")).joinToString(" ").ifBlank { "Student" }
    val grade = enrollment?.nonBlank("grade") ?: student.nonBlank("grade")
    val section = enrollment?.nonBlank("section") ?: student.nonBlank("section")
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PersonAvatar(container, "student", childId, name, student.nonBlank("profile_photo_id"), size = 56.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(name, style = MaterialTheme.typography.titleLarge)
                Text(
                    listOfNotNull(grade, section).joinToString(" ").ifBlank { "No active class" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.brand.muted,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        InfoRow("Student code", student.nonBlank("student_code") ?: "—")
        InfoRow("Date of birth", formatDate(student.nonBlank("date_of_birth")))
        InfoRow("Gender", (student.nonBlank("gender") ?: "—").pretty())
        InfoRow("Status", (student.nonBlank("status") ?: "—").pretty())
        InfoRow("Session", enrollment?.nonBlank("session_name") ?: student.nonBlank("session_name") ?: "—")
        InfoRow("Roll number", enrollment?.nonBlank("roll_number") ?: student.nonBlank("roll_number") ?: "—")
        InfoRow("Class teacher", enrollment?.nonBlank("class_teacher") ?: student.nonBlank("class_teacher") ?: "—")
    }
    if (parent != null) {
        SurfaceCard {
            Text("Your contact details", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            InfoRow("Name", parent.nonBlank("full_name") ?: "—")
            InfoRow("Email", parent.nonBlank("email") ?: "—")
            InfoRow("Phone", parent.nonBlank("phone") ?: "—")
        }
    }
}

@Composable
private fun AttendanceSection(
    value: JsonObject,
    canCorrect: Boolean,
    onRequestCorrection: (JsonObject) -> Unit,
) {
    val palette = MaterialTheme.brand
    val summary = value.obj("summary")
    val rows = value.objects("data")
    if (summary != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Attendance", summary.double("attendance_percentage")?.let { "${formatNumber(it)}%" } ?: "—", accent = palette.accentSoft, modifier = Modifier.weight(1f))
            StatTile("Present", summary.int("present_days")?.toString() ?: "—", hint = "${summary.int("school_days") ?: 0} school days", modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Absent", summary.int("absent_days")?.toString() ?: "—", modifier = Modifier.weight(1f))
            StatTile("Late", summary.int("late_days")?.toString() ?: "—", modifier = Modifier.weight(1f))
        }
    }
    SectionTitle("Daily records (${rows.size})")
    if (rows.isEmpty()) EmptyState("No attendance in this period")
    rows.forEach { row ->
        val st = row.nonBlank("attendance_status") ?: "—"
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(formatDate(row.nonBlank("attendance_date")), style = MaterialTheme.typography.titleSmall)
                    Text(
                        listOfNotNull(
                            row.nonBlank("first_arrival_at")?.let { "In " + formatTime(it) },
                            row.nonBlank("last_departure_at")?.let { "Out " + formatTime(it) },
                        ).joinToString(" · ").ifBlank { row.nonBlank("day_note") ?: "" },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                    )
                }
                StatusBadge(st.pretty(), positive = st == "PRESENT")
            }
            if (canCorrect) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { onRequestCorrection(row) }) { Text("Request correction") }
            }
        }
    }
}

@Composable
private fun ParentResultsTab(container: AppContainer, me: Me, childId: String) {
    val palette = MaterialTheme.brand
    var historyMode by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(!historyMode, { historyMode = false }, { Text("Report cards & AI") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent))
        FilterChip(historyMode, { historyMode = true }, { Text("Marks by subject") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent))
    }
    if (!historyMode) {
        AcademicStudentView(container = container, me = me, studentId = childId)
    } else {
        var examFilter by remember { mutableStateOf("") }
        var subjectFilter by remember { mutableStateOf("") }
        var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
        var refresh by remember { mutableIntStateOf(0) }
        LaunchedEffect(childId, examFilter, subjectFilter, refresh) {
            state = LoadState.Loading
            runCatching {
                val q = buildMap {
                    put("from", isoDaysAgo(364))
                    put("to", todayIso())
                    if (examFilter.isNotBlank()) put("exam_id", examFilter)
                    if (subjectFilter.isNotBlank()) put("subject_id", subjectFilter)
                }
                container.api.get("/parent/children/$childId/results/insights", q).jsonObject
            }.onSuccess { state = LoadState.Ready(it) }.onFailure { state = LoadState.Failed(it.friendlyMessage(), it.isOffline()) }
        }
        when (val s = state) {
            LoadState.Loading -> InlineLoading()
            is LoadState.Failed -> ErrorState(s.message, s.offline) { refresh++ }
            is LoadState.Ready -> {
                val res = s.value
                val exams = res.objects("exams")
                val subjects = res.objects("subjects")
                val rows = res.objects("data")
                SurfaceCard {
                    SelectField("Examination", examFilter, listOf("") + exams.mapNotNull { it.string("id") }, mapOf("" to "All exams") + exams.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Exam") }, onChange = { examFilter = it })
                    Spacer(Modifier.height(6.dp))
                    SelectField("Subject", subjectFilter, listOf("") + subjects.mapNotNull { it.string("id") }, mapOf("" to "All subjects") + subjects.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Subject") }, onChange = { subjectFilter = it })
                }
                if (rows.isEmpty()) EmptyState("No published results in this selection")
                rows.forEach { row ->
                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(row.nonBlank("subject") ?: "Subject", style = MaterialTheme.typography.titleSmall)
                                Text("${row.nonBlank("examination") ?: ""} · ${formatDate(row.nonBlank("exam_date"))}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                            Text("${formatNumber(row.double("score") ?: 0.0)} / ${formatNumber(row.double("max_score") ?: 0.0)}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AcademicsSection(value: JsonObject, onOpenMaterials: (String, String) -> Unit) {
    val palette = MaterialTheme.brand
    val rows = value.objects("data")
    if (rows.isEmpty()) { EmptyState("No subjects published yet"); return }
    rows.forEach { row ->
        val cid = row.string("class_id").orEmpty()
        val sid = row.string("subject_id").orEmpty()
        SurfaceCard(onClick = { if (cid.isNotBlank() && sid.isNotBlank()) onOpenMaterials(cid, sid) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.nonBlank("subject") ?: "Subject", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Teacher ${row.nonBlank("teacher") ?: "—"} · Class Teacher ${row.nonBlank("class_teacher") ?: "—"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                    )
                }
                Text("Materials ›", color = palette.accentInk, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun FeesSection(
    value: JsonObject,
    onOpenPayments: () -> Unit,
    onPayOnline: (List<String>?) -> Unit,
) {
    val palette = MaterialTheme.brand
    val rows = value.objects("data")
    val summary = value.obj("summary")
    val monthly = value.objects("monthly")
    val gateway = value.obj("gateway")
    val gatewayEnabled = gateway?.bool("enabled") == true
    val totalDue = summary?.double("total_due") ?: rows.sumOf { it.double("amount_due") ?: 0.0 }
    val totalPaid = summary?.double("total_paid") ?: rows.sumOf { it.double("amount_paid") ?: 0.0 }
    val balance = summary?.double("balance") ?: rows.sumOf { it.double("balance") ?: 0.0 }
    val overdue = summary?.double("overdue") ?: 0.0
    val nextDue = summary?.nonBlank("next_due_on")

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile("Total fees", formatMoney(totalDue), modifier = Modifier.weight(1f))
        StatTile("Paid", formatMoney(totalPaid), accent = palette.successSoft, modifier = Modifier.weight(1f))
    }
    SurfaceCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Remaining balance", style = MaterialTheme.typography.labelLarge)
                Text(
                    formatMoney(balance),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (balance > 0) palette.dangerInk else palette.ink,
                )
                if (overdue > 0.0) {
                    Text("Overdue: ${formatMoney(overdue)}", style = MaterialTheme.typography.bodySmall, color = palette.dangerInk)
                }
                nextDue?.let {
                    Text("Next due date: ${formatDate(it)}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onOpenPayments) {
                    Icon(Icons.Filled.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Receipts")
                }
                if (gatewayEnabled && balance > 0.0 && monthly.isNotEmpty()) {
                    Button(
                        onClick = { onPayOnline(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    ) { Text("Pay online") }
                }
            }
        }
    }
    MonthlyFeeStatusCardList(
        monthly = monthly,
        gatewayEnabled = gatewayEnabled,
        onPayMonth = onPayOnline,
    )
    SectionTitle("Fee records")
    if (rows.isEmpty()) EmptyState("No fee records")
    rows.forEach { row ->
        val disp = row.nonBlank("display_status") ?: row.nonBlank("status") ?: "PENDING"
        SurfaceCard {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(row.nonBlank("fee_type") ?: "Fee", style = MaterialTheme.typography.titleSmall)
                    Text(
                        listOfNotNull(row.nonBlank("installment_label"), row.nonBlank("academic_year"), row.nonBlank("due_on")?.let { "Due " + formatDate(it) }).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                    )
                    Text("Paid ${formatMoney(row.double("amount_paid") ?: 0.0, row.nonBlank("currency"))} of ${formatMoney(row.double("amount_due") ?: 0.0, row.nonBlank("currency"))}", style = MaterialTheme.typography.bodySmall)
                }
                StatusBadge(normalizeFeeStatusLabel(disp), positive = disp.equals("PAID", ignoreCase = true))
            }
        }
    }
}

@Composable
private fun PaymentsSection(
    value: JsonObject,
    onViewReceipt: (String) -> Unit,
    onDownloadPdf: (String, String) -> Unit,
) {
    val rows = value.objects("data")
    if (rows.isEmpty()) { EmptyState("No payments recorded yet"); return }
    rows.forEach { row ->
        val pid = row.string("id").orEmpty()
        val rno = row.nonBlank("receipt_no") ?: pid
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(row.nonBlank("receipt_no") ?: "Payment", style = MaterialTheme.typography.titleSmall)
                    Text("Paid ${formatMoney(row.double("amount") ?: 0.0, row.nonBlank("currency"))} · ${formatDate(row.nonBlank("payment_date"))} · ${(row.nonBlank("payment_method") ?: "").pretty()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.brand.muted)
                }
                StatusBadge(row.nonBlank("status") ?: "PAID", positive = row.nonBlank("status") != "REVERSED")
            }
            if (pid.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onViewReceipt(pid) }) {
                        Icon(Icons.Filled.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("View receipt")
                    }
                    OutlinedButton(onClick = { onDownloadPdf(pid, rno) }) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsSection(
    value: JsonObject,
    onRequestReport: () -> Unit,
    onDownloadReport: (String, String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val rows = value.objects("data")
    Button(
        onClick = onRequestReport,
        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Request child report")
    }
    if (rows.isEmpty()) { EmptyState("No reports requested yet"); return }
    rows.forEach { row ->
        val rid = row.string("id").orEmpty()
        val fmt = row.nonBlank("format") ?: "PDF"
        val ready = row.nonBlank("status") == "COMPLETED"
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text((row.nonBlank("kind") ?: "Report").pretty(), style = MaterialTheme.typography.titleSmall)
                    Text("${formatDateTime(row.nonBlank("created_at"))} · $fmt", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                }
                StatusBadge((row.nonBlank("status") ?: "QUEUED").pretty(), positive = ready)
            }
            if (ready && rid.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { onDownloadReport(rid, fmt) }) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Download $fmt")
                }
            }
        }
    }
}

@Composable
private fun RequestChildReportDialog(
    container: AppContainer,
    childId: String,
    csvAllowed: Boolean,
    onDismiss: () -> Unit,
    onCreated: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf("ATTENDANCE") }
    var format by remember { mutableStateOf("PDF") }
    var from by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1).toString()) }
    var to by remember { mutableStateOf(todayIso()) }
    var pickFor by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Request child's report") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField("Report type", kind, listOf("ATTENDANCE", "ACADEMIC", "FEES"), onChange = { kind = it })
                if (csvAllowed) {
                    SelectField("Format", format, listOf("PDF", "CSV"), onChange = { format = it })
                }
                OutlinedButton(onClick = { pickFor = "from" }, modifier = Modifier.fillMaxWidth()) { Text("From: ${formatDate(from)}") }
                OutlinedButton(onClick = { pickFor = "to" }, modifier = Modifier.fillMaxWidth()) { Text("To: ${formatDate(to)}") }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.createReport(
                                buildJsonObject {
                                    put("student_id", childId)
                                    put("kind", kind)
                                    put("format", format)
                                    put("from", from)
                                    put("to", to)
                                },
                            )
                        }.onSuccess { onCreated() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Queuing…" else "Create report") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )

    pickFor?.let { tag ->
        ShowDatePickerDialog(if (tag == "from") from else to, { pickFor = null }) {
            if (tag == "from") from = it else to = it
            pickFor = null
        }
    }
}

@Composable
private fun RecordsSection(section: String, value: JsonObject) {
    val rows = value.objects("data")
    if (rows.isEmpty()) { EmptyState("Nothing here yet"); return }
    rows.forEach { row ->
        SurfaceCard {
            when (section) {
                "announcements" -> {
                    Text(row.nonBlank("title") ?: "Announcement", style = MaterialTheme.typography.titleMedium)
                    Text(formatDateTime(row.nonBlank("published_at")), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.brand.muted)
                    Text(row.nonBlank("body").orEmpty(), style = MaterialTheme.typography.bodyMedium)
                }
                "notifications" -> {
                    val formatted = formatNotificationContent(row)
                    Text(formatted.title, style = MaterialTheme.typography.titleSmall)
                    if (formatted.body.isNotBlank()) Text(formatted.body, style = MaterialTheme.typography.bodySmall)
                    Text(formatDateTime(formatted.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.brand.muted)
                }
                "corrections" -> {
                    Text("Correction · " + formatDate(row.nonBlank("attendance_date")), style = MaterialTheme.typography.titleSmall)
                    Text(row.nonBlank("reason").orEmpty(), style = MaterialTheme.typography.bodySmall)
                    InfoRow("Requested", (row.nonBlank("requested_status") ?: "").pretty())
                    StatusBadge(row.nonBlank("status") ?: "PENDING")
                }
                else -> {
                    Text(row.nonBlank("title") ?: row.nonBlank("name") ?: row.nonBlank("label") ?: "Record", style = MaterialTheme.typography.titleSmall)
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
