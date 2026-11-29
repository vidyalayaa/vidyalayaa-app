package com.vidyalayaa.app.ui.fees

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.push.NotificationBus
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.bool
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
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.LoadState
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.ShowDatePickerDialog
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatMoney
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.todayIso
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.util.Locale

private val FEE_CATEGORIES = listOf("TUITION", "ADMISSION", "EXAMINATION", "ANNUAL", "OTHER")
private val FEE_FREQUENCIES = listOf("MONTHLY", "QUARTERLY", "HALF_YEARLY", "ANNUAL", "ONE_TIME", "CUSTOM")
private val FEE_METHODS = listOf("CASH", "UPI", "BANK_TRANSFER", "CARD", "CHEQUE", "ONLINE", "OTHER")

@Composable
fun FeesScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val role = me.school?.role ?: me.role
    val allowed = me.can("fees.read")
    val staff = role in listOf("school_admin", "finance_staff", "principal")
    val manage = role in listOf("school_admin", "finance_staff") && me.can("fees.write")

    if (!allowed) {
        Column(Modifier.fillMaxSize()) {
            PageHeading("Fees", "Assessments, payments and transport")
            EmptyState("Fee access unavailable", "Choose an authorized school workspace.")
        }
        return
    }

    var tab by remember { mutableStateOf("students") } // students | structures | transport | reports | gateway
    var sessions by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var allClasses by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var gatewayStatus by remember { mutableStateOf<JsonObject?>(null) }
    var sessionId by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var classId by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }

    var students by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var statement by remember { mutableStateOf<JsonObject?>(null) }
    var structures by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var routes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var reportData by remember { mutableStateOf<JsonObject?>(null) }

    var categoryFilter by remember { mutableStateOf("") }
    var fromFilter by remember { mutableStateOf("") }
    var toFilter by remember { mutableStateOf("") }
    var reportPage by remember { mutableIntStateOf(1) }

    var loading by remember { mutableStateOf(true) }
    var statementLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val notifTick by NotificationBus.updates.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }

    var showPaymentFor by remember { mutableStateOf<Pair<JsonObject, String?>?>(null) }
    var showReceipt by remember { mutableStateOf<Pair<JsonObject, JsonObject?>?>(null) }
    var showStructureDialog by remember { mutableStateOf(false) }
    var routeDialog by remember { mutableStateOf<Pair<Boolean, JsonObject?>?>(null) }
    var showTransportAssign by remember { mutableStateOf(false) }
    var reasonAction by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) } // title, endpoint, isTransportEnd
    var previewAssessment by remember { mutableStateOf<Triple<String, Int, String>?>(null) } // structureId, count, amount
    var adjustFee by remember { mutableStateOf<JsonObject?>(null) }
    var showConcessionDialog by remember { mutableStateOf(false) }
    var showStudentPlanDialog by remember { mutableStateOf(false) }
    var updatePaymentObj by remember { mutableStateOf<JsonObject?>(null) }
    var onlinePayIds by remember { mutableStateOf<List<String>?>(null) }
    var showOnlinePay by remember { mutableStateOf(false) }

    LaunchedEffect(refresh, notifTick) {
        loading = true
        error = null
        try {
            val opt = container.repo.feeOptions()
            sessions = opt.objects("sessions")
            allClasses = opt.objects("classes")
            gatewayStatus = opt.obj("gateway")
            if (sessionId.isBlank()) {
                sessionId = sessions.firstOrNull { it["is_current"]?.toString() == "true" }?.string("id")
                    ?: sessions.firstOrNull()?.string("id").orEmpty()
            }
            if (staff) {
                routes = runCatching { container.repo.feeRoutes().objects("data") }.getOrDefault(emptyList())
            }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(sessionId, grade, classId, search, refresh) {
        if (sessionId.isBlank()) return@LaunchedEffect
        if (search.isNotBlank()) delay(250)
        runCatching {
            val q = buildMap {
                put("academic_session_id", sessionId)
                put("page_size", "100")
                if (classId.isNotBlank()) put("class_id", classId)
                if (grade.isNotBlank()) put("grade", grade)
                if (search.isNotBlank()) put("search", search.trim())
            }
            container.api.get("/fees/students", q).jsonObject.objects("data")
        }.onSuccess { list ->
            students = list
            if (!staff && studentId.isBlank() && list.size == 1) {
                studentId = list.first().string("id").orEmpty()
            }
        }
    }

    LaunchedEffect(studentId, sessionId, refresh, notifTick) {
        if (studentId.isBlank() || sessionId.isBlank()) {
            statement = null
            return@LaunchedEffect
        }
        statementLoading = true
        runCatching { container.repo.feeStudent(studentId, sessionId) }
            .onSuccess { statement = it }
            .onFailure { error = it.friendlyMessage() }
        statementLoading = false
    }

    LaunchedEffect(sessionId, grade, refresh) {
        if (!staff || sessionId.isBlank() || grade.isBlank()) {
            structures = emptyList()
            return@LaunchedEffect
        }
        structures = runCatching {
            container.repo.feeStructures(mapOf("academic_session_id" to sessionId, "grade" to grade))
                .objects("data")
        }.getOrDefault(emptyList())
    }

    LaunchedEffect(tab, sessionId, grade, classId, studentId, search, categoryFilter, fromFilter, toFilter, reportPage, refresh, notifTick) {
        if (!staff || sessionId.isBlank() || (tab != "reports" && tab != "students")) return@LaunchedEffect
        val q = buildMap {
            put("academic_session_id", sessionId)
            if (grade.isNotBlank()) put("grade", grade)
            if (classId.isNotBlank()) put("class_id", classId)
            if (studentId.isNotBlank()) put("student_id", studentId)
            if (search.isNotBlank()) put("search", search.trim())
            if (categoryFilter.isNotBlank()) put("category", categoryFilter)
            if (fromFilter.isNotBlank()) put("from", fromFilter)
            if (toFilter.isNotBlank()) put("to", toFilter)
            put("page", reportPage.toString())
        }
        reportData = runCatching { container.repo.feeReports(q) }.getOrNull()
    }

    val currentSession = sessions.firstOrNull { it.string("id") == sessionId }
    val sessionClasses = allClasses.filter { it.string("academic_session_id") == sessionId }
    val grades = sessionClasses.mapNotNull { it.nonBlank("grade") }.distinct().sorted()
    val gradeSections = sessionClasses.filter { it.nonBlank("grade") == grade }
    val latestStructure = structures.firstOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        PageHeading(
            title = if (staff) "Fees, clearly accounted for." else "Your student fee statement.",
            subtitle = if (staff) "Class fee structures, student installments, transport and recorded collections."
            else "View your academic and transport fees, due dates and school-issued receipts.",
        )

        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (staff) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "students" to "Student fees",
                        "structures" to "Class fee structures",
                        "transport" to "Transport routes",
                        "reports" to "Dashboard & reports",
                        "gateway" to "Gateway & automation",
                    ).forEach { (k, lbl) ->
                        FilterChip(
                            selected = tab == k,
                            onClick = { tab = k; error = null; notice = null },
                            label = { Text(lbl) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                        )
                    }
                }
            }

            // Selection Filters
            SurfaceCard {
                SelectField(
                    label = "Academic year",
                    value = sessionId,
                    options = sessions.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                    labels = sessions.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Session") },
                    onChange = { sessionId = it; grade = ""; classId = ""; studentId = "" },
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        SelectField(
                            label = "Class",
                            value = grade,
                            options = listOf("") + grades,
                            labels = (listOf("") + grades).associateWith { if (it.isBlank()) "All classes" else "Class $it" },
                            onChange = { grade = it; classId = ""; studentId = "" },
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        SelectField(
                            label = "Section",
                            value = classId,
                            options = listOf("") + gradeSections.mapNotNull { it.string("id") },
                            labels = mapOf("" to "All sections") + gradeSections.associate {
                                (it.string("id") ?: "") to (it.nonBlank("section") ?: "Section")
                            },
                            onChange = { classId = it; studentId = "" },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Find student by name, code or receipt") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            notice?.let {
                Surface(shape = RoundedCornerShape(10.dp), color = palette.accentSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(it, modifier = Modifier.padding(12.dp), color = palette.accentInk, style = MaterialTheme.typography.bodySmall)
                }
            }
            error?.let { ErrorState(it, offline) { refresh++ } }

            if (loading) {
                InlineLoading()
            } else {
                when (tab) {
                    "structures" -> {
                        if (grade.isBlank()) {
                            EmptyState("Select a class", "Fee structures are configured by class and academic year.")
                        } else {
                            SurfaceCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Class $grade · ${currentSession?.nonBlank("name") ?: ""}", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            latestStructure?.let {
                                                "Version ${it.int("version") ?: 1} · ${if (it.nonBlank("mode") == "SAME") "Same fee all sections" else "By section"}"
                                            } ?: "No fee structure configured yet",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.muted,
                                        )
                                    }
                                    if (manage) {
                                        Button(
                                            onClick = { showStructureDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                        ) { Text(if (latestStructure != null) "Edit version" else "Configure") }
                                    }
                                }
                                latestStructure?.objects("items")?.forEachIndexed { idx, item ->
                                    HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp))
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(item.nonBlank("label") ?: item.nonBlank("category") ?: "Fee", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${item.nonBlank("category")?.pretty() ?: ""} · ${item.nonBlank("frequency")?.pretty() ?: ""} · First due ${formatDate(item.nonBlank("first_due_on"))}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.muted,
                                            )
                                        }
                                        Text(formatMoney(item.double("amount") ?: 0.0), fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                if (manage && latestStructure != null && classId.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        enabled = !busy,
                                        onClick = {
                                            busy = true
                                            scope.launch {
                                                runCatching {
                                                    val sid = latestStructure.string("id").orEmpty()
                                                    val prev = container.repo.previewFeeAssessment(
                                                        buildJsonObject {
                                                            put("structure_id", sid)
                                                            put("class_id", classId)
                                                            if (studentId.isNotBlank()) put("student_id", studentId)
                                                        },
                                                    )
                                                    val cnt = prev.int("installments") ?: 0
                                                    if (cnt == 0) {
                                                        notice = "All matching installments are already assessed or outside enrollment dates."
                                                    } else {
                                                        previewAssessment = Triple(sid, cnt, prev.nonBlank("amount") ?: "0")
                                                    }
                                                }.onFailure { error = it.friendlyMessage() }
                                                busy = false
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { Text("Preview & assess fees for selected section") }
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedButton(
                                        enabled = !busy,
                                        onClick = {
                                            busy = true
                                            scope.launch {
                                                runCatching { container.repo.autoGenerateFeeDues(sessionId, classId) }
                                                    .onSuccess { res ->
                                                        notice = "Auto-generated ${res.int("total_created") ?: 0} installments."
                                                        refresh++
                                                    }.onFailure { error = it.friendlyMessage() }
                                                busy = false
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { Text("Run auto-generation for section") }
                                }
                            }
                            if (structures.size > 1) {
                                SectionTitle("Previous versions")
                                structures.drop(1).forEach { st ->
                                    SurfaceCard {
                                        Text(
                                            "Version ${st.int("version") ?: 1} · ${formatDate(st.nonBlank("created_at"))} · ${st.nonBlank("mode")?.pretty() ?: ""}",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        st.objects("items").forEach { item ->
                                            Text(
                                                "• ${item.nonBlank("label") ?: ""}: ${formatMoney(item.double("amount") ?: 0.0)} (${item.nonBlank("frequency")?.pretty() ?: ""})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.muted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "transport" -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("School transport routes", style = MaterialTheme.typography.titleMedium)
                            if (manage) {
                                Button(
                                    onClick = { routeDialog = true to null },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add route")
                                }
                            }
                        }
                        if (routes.isEmpty()) {
                            EmptyState("No transport routes", "Add bus routes or transport services to assign students.")
                        } else {
                            routes.forEach { route ->
                                val active = route.bool("active") ?: true
                                SurfaceCard {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(route.nonBlank("name") ?: "Route", style = MaterialTheme.typography.titleMedium)
                                            route.nonBlank("description")?.let {
                                                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                            }
                                        }
                                        StatusBadge(if (active) "Active" else "Paused", positive = active)
                                    }
                                    if (manage) {
                                        Spacer(Modifier.height(6.dp))
                                        OutlinedButton(onClick = { routeDialog = true to route }) { Text("Edit route") }
                                    }
                                }
                            }
                        }
                    }

                    "reports" -> {
                        SurfaceCard {
                            SelectField(
                                label = "Category",
                                value = categoryFilter,
                                options = listOf("") + FEE_CATEGORIES + "TRANSPORT",
                                labels = (listOf("") + FEE_CATEGORIES + "TRANSPORT").associateWith { if (it.isBlank()) "All categories" else it.pretty() },
                                onChange = { categoryFilter = it; reportPage = 1 },
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LabeledField("From (YYYY-MM-DD)", fromFilter, { fromFilter = it }, modifier = Modifier.weight(1f))
                                LabeledField("To (YYYY-MM-DD)", toFilter, { toFilter = it }, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                enabled = !busy,
                                onClick = {
                                    busy = true
                                    scope.launch {
                                        runCatching {
                                            val q = buildMap {
                                                put("academic_session_id", sessionId)
                                                if (grade.isNotBlank()) put("grade", grade)
                                                if (classId.isNotBlank()) put("class_id", classId)
                                                if (studentId.isNotBlank()) put("student_id", studentId)
                                                if (categoryFilter.isNotBlank()) put("category", categoryFilter)
                                                if (fromFilter.isNotBlank()) put("from", fromFilter)
                                                if (toFilter.isNotBlank()) put("to", toFilter)
                                            }
                                            val file = container.repo.exportFeeReportCsv(q)
                                            val csv = file.string("csv") ?: error("Export empty.")
                                            val fn = file.nonBlank("filename") ?: "fee-report.csv"
                                            container.files.saveTextAndShare(csv, fn, "text/csv")
                                            notice = "Exported $fn."
                                        }.onFailure { error = it.friendlyMessage() }
                                        busy = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export CSV")
                            }
                        }

                        reportData?.let { rep ->
                            FeeTotalsBlock(rep.objects("summary"))
                            val collections = rep.objects("collections")
                            SectionTitle("Date-wise verified collection")
                            if (collections.isEmpty()) {
                                Text("No verified collections match these filters.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            } else {
                                SurfaceCard {
                                    collections.forEachIndexed { idx, col ->
                                        if (idx > 0) HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 6.dp))
                                        InfoRow(
                                            "${formatDate(col.nonBlank("payment_date"))} · ${col.nonBlank("category")?.pretty() ?: ""}",
                                            "${col.int("receipts") ?: 0} rcpts · ${formatMoney(col.double("collected") ?: 0.0, col.nonBlank("currency"))}",
                                        )
                                    }
                                }
                            }
                            val recPage = rep.obj("records")
                            val records = recPage?.objects("data").orEmpty()
                            SectionTitle("Student fee records")
                            records.forEach { rec ->
                                SurfaceCard(
                                    onClick = {
                                        val sid = rec.string("student_id") ?: return@SurfaceCard
                                        studentId = sid
                                        tab = "students"
                                    },
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(rec.nonBlank("student_label") ?: "Student", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${rec.nonBlank("class_label") ?: ""} · ${rec.nonBlank("fee_type") ?: ""} · Due ${formatDate(rec.nonBlank("due_on"))}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.muted,
                                            )
                                        }
                                        val out = if (rec.nonBlank("status") == "WAIVED") 0.0 else ((rec.double("amount_due") ?: 0.0) - (rec.double("amount_paid") ?: 0.0))
                                        Text("${formatMoney(out, rec.nonBlank("currency"))} due", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            FeeAnalyticsExtrasSection(
                                report = rep,
                                onSelectStudent = { sid ->
                                    studentId = sid
                                    tab = "students"
                                },
                            )
                        }
                    }

                    "gateway" -> {
                        FeeGatewaySettingsTab(
                            container = container,
                            initial = gatewayStatus,
                            isAdmin = role == "school_admin",
                            onSaved = { msg ->
                                notice = msg
                                refresh++
                            },
                        )
                    }

                    else -> {
                        if (staff && studentId.isBlank()) {
                            reportData?.let { rep ->
                                FeeTotalsBlock(rep.objects("summary"))
                            }
                        }
                        if (studentId.isBlank()) {
                            SectionTitle("Choose a student (${students.size})")
                            if (students.isEmpty()) {
                                EmptyState("No students match", "Choose another year, class, or search filter.")
                            } else {
                                students.forEach { st ->
                                    val sid = st.string("id").orEmpty()
                                    SurfaceCard(onClick = { studentId = sid }) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(st.nonBlank("name") ?: "Student", style = MaterialTheme.typography.titleMedium)
                                                Text(st.nonBlank("student_code").orEmpty(), style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                            }
                                            Text("Statement ›", color = palette.accentInk, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                        } else {
                            OutlinedButton(onClick = { studentId = "" }) { Text("← All students") }
                            if (statementLoading) {
                                InlineLoading()
                            } else if (statement != null) {
                                StudentStatementBlock(
                                    container = container,
                                    me = me,
                                    value = statement!!,
                                    manage = manage,
                                    onCollect = { feeId -> showPaymentFor = statement!! to feeId },
                                    onAssignTransport = { showTransportAssign = true },
                                    onEndTransport = { tid ->
                                        reasonAction = Triple("End student transport", "/fees/transport/$tid/end", true)
                                    },
                                    onRemind = { fid ->
                                        scope.launch {
                                            runCatching { container.repo.remindFee(fid) }
                                                .onSuccess { res ->
                                                    notice = if (res.bool("queued") == true) "Fee reminder queued." else "Reminder already queued today."
                                                }.onFailure { error = it.friendlyMessage() }
                                        }
                                    },
                                    onVoid = { fid ->
                                        reasonAction = Triple("Void fee assessment", "/fees/assessments/$fid/void", false)
                                    },
                                    onOpenReceipt = { paymentObj ->
                                        val snap = paymentObj.obj("receipt_snapshot") ?: paymentObj
                                        showReceipt = snap to paymentObj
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
                                                .onFailure { error = it.friendlyMessage() }
                                        }
                                    },
                                    onReversePayment = { pid ->
                                        reasonAction = Triple("Reverse fee payment", "/fees/payments/$pid/reverse", false)
                                    },
                                    onAdjustFee = { feeObj -> adjustFee = feeObj },
                                    onUpdatePayment = { paymentObj -> updatePaymentObj = paymentObj },
                                    onOpenConcession = { showConcessionDialog = true },
                                    onOpenStudentPlan = { showStudentPlanDialog = true },
                                    onAutoGenerate = {
                                        scope.launch {
                                            runCatching { container.repo.autoGenerateFeeDues(sessionId, studentId = studentId) }
                                                .onSuccess { res ->
                                                    notice = "Auto-generated ${res.int("total_created") ?: 0} student fee installments."
                                                    refresh++
                                                }.onFailure { error = it.friendlyMessage() }
                                        }
                                    },
                                    onDeactivateConcession = { cid ->
                                        reasonAction = Triple("Deactivate student concession", "/fees/concessions/$cid/deactivate", false)
                                    },
                                    onReverseAdjustment = { aid ->
                                        reasonAction = Triple("Reverse fee adjustment", "/fees/adjustments/$aid/reverse", false)
                                    },
                                    onPayOnline = { ids ->
                                        onlinePayIds = ids
                                        showOnlinePay = true
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewAssessment?.let { (sid, cnt, amt) ->
        AlertDialog(
            onDismissRequest = { if (!busy) previewAssessment = null },
            containerColor = palette.surface,
            title = { Text("Confirm fee assessment") },
            text = { Text("Create $cnt new installments totalling ${formatMoney(amt.toDoubleOrNull() ?: 0.0)}? Existing charges remain unchanged.") },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                container.repo.assessFees(
                                    buildJsonObject {
                                        put("structure_id", sid)
                                        put("class_id", classId)
                                        if (studentId.isNotBlank()) put("student_id", studentId)
                                    },
                                )
                            }.onSuccess { r ->
                                previewAssessment = null
                                notice = "${r.int("created") ?: cnt} installments assessed."
                                refresh++
                            }.onFailure { error = it.friendlyMessage() }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text("Assess fees") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { previewAssessment = null }) { Text("Cancel") } },
        )
    }

    showPaymentFor?.let { (stmtObj, preFeeId) ->
        val openFees = stmtObj.objects("assessments").filter {
            it.nonBlank("voided_at") == null &&
                it.nonBlank("status") != "WAIVED" &&
                (it.double("amount_due") ?: 0.0) > (it.double("amount_paid") ?: 0.0)
        }
        CollectPaymentDialog(
            container = container,
            fees = openFees,
            studentId = studentId,
            sessionId = sessionId,
            initialFeeId = preFeeId,
            onDismiss = { showPaymentFor = null },
            onReceiptCreated = { receipt ->
                showPaymentFor = null
                NotificationBus.emitUpdated()
                refresh++
                showReceipt = receipt to null
            },
        )
    }

    showReceipt?.let { (receiptObj, paymentObj) ->
        FeeReceiptDialog(
            container = container,
            receipt = receiptObj,
            payment = paymentObj,
            onDismiss = { showReceipt = null },
        )
    }

    if (showStructureDialog && currentSession != null) {
        FeeStructureFormDialog(
            container = container,
            year = sessionId,
            grade = grade,
            classes = gradeSections,
            latest = latestStructure,
            defaultStart = (currentSession.nonBlank("starts_on") ?: todayIso()).take(10),
            onDismiss = { showStructureDialog = false },
            onSaved = { showStructureDialog = false; notice = "Fee structure saved."; NotificationBus.emitUpdated(); refresh++ },
        )
    }

    routeDialog?.let { (open, initialRoute) ->
        if (open) {
            RouteEditorDialog(
                container = container,
                initial = initialRoute,
                onDismiss = { routeDialog = null },
                onSaved = { routeDialog = null; notice = "Transport route saved."; refresh++ },
            )
        }
    }

    if (showTransportAssign && currentSession != null && studentId.isNotBlank()) {
        TransportAssignDialog(
            container = container,
            studentId = studentId,
            year = sessionId,
            defaultStart = (currentSession.nonBlank("starts_on") ?: todayIso()).take(10),
            defaultEnd = (currentSession.nonBlank("ends_on") ?: todayIso()).take(10),
            routes = routes.filter { it.bool("active") ?: true },
            onDismiss = { showTransportAssign = false },
            onSaved = { showTransportAssign = false; notice = "Transport service assigned."; refresh++ },
        )
    }

    reasonAction?.let { (title, endpoint, isTransport) ->
        FeeReasonDialog(
            container = container,
            title = title,
            endpoint = endpoint,
            isTransportEnd = isTransport,
            onDismiss = { reasonAction = null },
            onSaved = {
                reasonAction = null
                notice = "Action recorded."
                NotificationBus.emitUpdated()
                refresh++
            },
        )
    }

    adjustFee?.let { f ->
        FeeAdjustmentDialog(
            container = container,
            fee = f,
            onDismiss = { adjustFee = null },
            onSaved = { msg -> adjustFee = null; notice = msg; refresh++ },
        )
    }

    if (showConcessionDialog && studentId.isNotBlank() && sessionId.isNotBlank()) {
        FeeConcessionDialog(
            container = container,
            studentId = studentId,
            sessionId = sessionId,
            onDismiss = { showConcessionDialog = false },
            onSaved = { msg -> showConcessionDialog = false; notice = msg; refresh++ },
        )
    }

    if (showStudentPlanDialog && currentSession != null && studentId.isNotBlank() && statement != null) {
        val nextVer = statement!!.objects("student_structures").maxOfOrNull { it.int("version") ?: 0 } ?: 0
        FeeStudentStructureDialog(
            container = container,
            studentId = studentId,
            sessionId = sessionId,
            expectedVersion = nextVer,
            defaultStart = (currentSession.nonBlank("starts_on") ?: todayIso()).take(10),
            onDismiss = { showStudentPlanDialog = false },
            onSaved = { msg -> showStudentPlanDialog = false; notice = msg; refresh++ },
        )
    }

    updatePaymentObj?.let { p ->
        FeeUpdatePaymentDialog(
            container = container,
            payment = p,
            isAdmin = role == "school_admin",
            today = todayIso(),
            onDismiss = { updatePaymentObj = null },
            onSaved = { msg -> updatePaymentObj = null; notice = msg; refresh++ },
        )
    }

    if (showOnlinePay && statement != null && studentId.isNotBlank() && sessionId.isNotBlank()) {
        val gw = statement!!.obj("gateway") ?: gatewayStatus
        if (gw != null && gw.bool("enabled") == true) {
            OnlineFeePayDialog(
                container = container,
                studentId = studentId,
                academicSessionId = sessionId,
                openFees = statement!!.objects("assessments"),
                preselectedIds = onlinePayIds,
                gateway = gw,
                onDismiss = { showOnlinePay = false },
                onSettled = {
                    showOnlinePay = false
                    notice = "Online payment verified and receipt issued."
                    refresh++
                },
            )
        }
    }
}

@Composable
fun FeeTotalsBlock(summaryRows: List<JsonObject>) {
    val palette = MaterialTheme.brand
    summaryRows.forEach { r ->
        val cur = r.nonBlank("currency") ?: "INR"
        val exp = r.double("expected") ?: r.double("billed") ?: 0.0
        val col = r.double("collected") ?: r.double("paid") ?: 0.0
        val out = r.double("outstanding") ?: r.double("balance") ?: 0.0
        val ovd = r.double("overdue") ?: 0.0
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Total expected", formatMoney(exp, cur), modifier = Modifier.weight(1f))
            StatTile("Total paid", formatMoney(col, cur), modifier = Modifier.weight(1f), accent = palette.successSoft)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Remaining balance", formatMoney(out, cur), modifier = Modifier.weight(1f), accent = palette.warningSoft)
            StatTile("Overdue", formatMoney(ovd, cur), modifier = Modifier.weight(1f), accent = palette.accentSoft)
        }
    }
}

@Composable
fun FeeStudentScreen(
    container: AppContainer,
    me: Me,
    studentId: String,
    nav: NavHostController,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val manage = (me.school?.role in listOf("school_admin", "finance_staff")) && me.can("fees.write")
    var sessions by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var routes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var sessionId by remember { mutableStateOf<String?>(null) }
    var gatewayStatus by remember { mutableStateOf<JsonObject?>(null) }
    var state by remember { mutableStateOf<LoadState<JsonObject>>(LoadState.Loading) }
    var refresh by remember { mutableIntStateOf(0) }
    val notifTick by NotificationBus.updates.collectAsStateWithLifecycle()
    var notice by remember { mutableStateOf<String?>(null) }

    var showPaymentFor by remember { mutableStateOf<Pair<JsonObject, String?>?>(null) }
    var showReceipt by remember { mutableStateOf<Pair<JsonObject, JsonObject?>?>(null) }
    var showTransportAssign by remember { mutableStateOf(false) }
    var reasonAction by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var adjustFee by remember { mutableStateOf<JsonObject?>(null) }
    var showConcessionDialog by remember { mutableStateOf(false) }
    var showStudentPlanDialog by remember { mutableStateOf(false) }
    var updatePaymentObj by remember { mutableStateOf<JsonObject?>(null) }
    var onlinePayIds by remember { mutableStateOf<List<String>?>(null) }
    var showOnlinePay by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val options = runCatching { container.repo.feeOptions() }.getOrNull()
        sessions = options?.objects("sessions").orEmpty()
        gatewayStatus = options?.obj("gateway")
        sessionId = sessions.firstOrNull { it["is_current"]?.toString() == "true" }?.string("id")
            ?: sessions.firstOrNull()?.string("id")
        routes = runCatching { container.repo.feeRoutes().objects("data") }.getOrDefault(emptyList())
    }

    LaunchedEffect(sessionId, refresh, notifTick) {
        val id = sessionId ?: return@LaunchedEffect
        state = LoadState.Loading
        try {
            state = LoadState.Ready(container.repo.feeStudent(studentId, id))
        } catch (e: Throwable) {
            state = LoadState.Failed(e.friendlyMessage(), e.isOffline())
        }
    }

    val currentSession = sessions.firstOrNull { it.string("id") == sessionId }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("Fee statement", "Assessments, payments and transport", onBack = { nav.popBackStack() })
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (sessions.size > 1) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sessions.forEach { s ->
                        FilterChip(
                            selected = s.string("id") == sessionId,
                            onClick = { sessionId = s.string("id") },
                            label = { Text(s.nonBlank("name") ?: "Session") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                        )
                    }
                }
            }
            notice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }

            when (val current = state) {
                LoadState.Loading -> InlineLoading()
                is LoadState.Failed -> ErrorState(current.message, current.offline) { refresh++ }
                is LoadState.Ready -> StudentStatementBlock(
                    container = container,
                    me = me,
                    value = current.value,
                    manage = manage,
                    onCollect = { fid -> showPaymentFor = current.value to fid },
                    onAssignTransport = { showTransportAssign = true },
                    onEndTransport = { tid -> reasonAction = Triple("End student transport", "/fees/transport/$tid/end", true) },
                    onRemind = { fid ->
                        scope.launch {
                            runCatching { container.repo.remindFee(fid) }
                                .onSuccess { res -> notice = if (res.bool("queued") == true) "Fee reminder queued." else "Reminder already sent today." }
                        }
                    },
                    onVoid = { fid -> reasonAction = Triple("Void fee assessment", "/fees/assessments/$fid/void", false) },
                    onOpenReceipt = { p -> showReceipt = (p.obj("receipt_snapshot") ?: p) to p },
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
                        }
                    },
                    onReversePayment = { pid -> reasonAction = Triple("Reverse fee payment", "/fees/payments/$pid/reverse", false) },
                    onAdjustFee = { f -> adjustFee = f },
                    onUpdatePayment = { p -> updatePaymentObj = p },
                    onOpenConcession = { showConcessionDialog = true },
                    onOpenStudentPlan = { showStudentPlanDialog = true },
                    onAutoGenerate = {
                        val sid = sessionId ?: return@StudentStatementBlock
                        scope.launch {
                            runCatching { container.repo.autoGenerateFeeDues(sid, studentId = studentId) }
                                .onSuccess { res -> notice = "Auto-generated ${res.int("total_created") ?: 0} installments."; refresh++ }
                        }
                    },
                    onDeactivateConcession = { cid -> reasonAction = Triple("Deactivate concession", "/fees/concessions/$cid/deactivate", false) },
                    onReverseAdjustment = { aid -> reasonAction = Triple("Reverse adjustment", "/fees/adjustments/$aid/reverse", false) },
                    onPayOnline = { ids -> onlinePayIds = ids; showOnlinePay = true },
                )
            }
        }
    }

    showPaymentFor?.let { (stmtObj, preFeeId) ->
        val openFees = stmtObj.objects("assessments").filter {
            it.nonBlank("voided_at") == null && it.nonBlank("status") != "WAIVED" &&
                (it.double("amount_due") ?: 0.0) > (it.double("amount_paid") ?: 0.0)
        }
        CollectPaymentDialog(
            container = container,
            fees = openFees,
            studentId = studentId,
            sessionId = sessionId.orEmpty(),
            initialFeeId = preFeeId,
            onDismiss = { showPaymentFor = null },
            onReceiptCreated = { receipt -> showPaymentFor = null; refresh++; showReceipt = receipt to null },
        )
    }

    showReceipt?.let { (receiptObj, paymentObj) ->
        FeeReceiptDialog(container, receiptObj, paymentObj) { showReceipt = null }
    }

    if (showTransportAssign && currentSession != null) {
        TransportAssignDialog(
            container = container,
            studentId = studentId,
            year = sessionId.orEmpty(),
            defaultStart = (currentSession.nonBlank("starts_on") ?: todayIso()).take(10),
            defaultEnd = (currentSession.nonBlank("ends_on") ?: todayIso()).take(10),
            routes = routes.filter { it.bool("active") ?: true },
            onDismiss = { showTransportAssign = false },
            onSaved = { showTransportAssign = false; notice = "Transport assigned."; refresh++ },
        )
    }

    reasonAction?.let { (title, endpoint, isTransport) ->
        FeeReasonDialog(container, title, endpoint, isTransport, { reasonAction = null }) {
            reasonAction = null; notice = "Updated."; NotificationBus.emitUpdated(); refresh++
        }
    }

    adjustFee?.let { f ->
        FeeAdjustmentDialog(
            container = container,
            fee = f,
            onDismiss = { adjustFee = null },
            onSaved = { msg -> adjustFee = null; notice = msg; refresh++ },
        )
    }

    if (showConcessionDialog && !sessionId.isNullOrBlank()) {
        FeeConcessionDialog(
            container = container,
            studentId = studentId,
            sessionId = sessionId!!,
            onDismiss = { showConcessionDialog = false },
            onSaved = { msg -> showConcessionDialog = false; notice = msg; refresh++ },
        )
    }

    val readyStmt = (state as? LoadState.Ready<JsonObject>)?.value
    if (showStudentPlanDialog && currentSession != null && readyStmt != null) {
        val nextVer = readyStmt.objects("student_structures").maxOfOrNull { it.int("version") ?: 0 } ?: 0
        FeeStudentStructureDialog(
            container = container,
            studentId = studentId,
            sessionId = sessionId.orEmpty(),
            expectedVersion = nextVer,
            defaultStart = (currentSession.nonBlank("starts_on") ?: todayIso()).take(10),
            onDismiss = { showStudentPlanDialog = false },
            onSaved = { msg -> showStudentPlanDialog = false; notice = msg; refresh++ },
        )
    }

    updatePaymentObj?.let { p ->
        FeeUpdatePaymentDialog(
            container = container,
            payment = p,
            isAdmin = (me.school?.role ?: me.role) == "school_admin",
            today = todayIso(),
            onDismiss = { updatePaymentObj = null },
            onSaved = { msg -> updatePaymentObj = null; notice = msg; refresh++ },
        )
    }

    if (showOnlinePay && readyStmt != null && !sessionId.isNullOrBlank()) {
        val gw = readyStmt.obj("gateway") ?: gatewayStatus
        if (gw != null && gw.bool("enabled") == true) {
            OnlineFeePayDialog(
                container = container,
                studentId = studentId,
                academicSessionId = sessionId!!,
                openFees = readyStmt.objects("assessments"),
                preselectedIds = onlinePayIds,
                gateway = gw,
                onDismiss = { showOnlinePay = false },
                onSettled = { showOnlinePay = false; notice = "Online payment verified."; refresh++ },
            )
        }
    }
}

@Composable
private fun StudentStatementBlock(
    container: AppContainer,
    me: Me,
    value: JsonObject,
    manage: Boolean,
    onCollect: (String?) -> Unit,
    onAssignTransport: () -> Unit,
    onEndTransport: (String) -> Unit,
    onRemind: (String) -> Unit,
    onVoid: (String) -> Unit,
    onOpenReceipt: (JsonObject) -> Unit,
    onDownloadPdf: (String, String) -> Unit,
    onReversePayment: (String) -> Unit,
    onAdjustFee: (JsonObject) -> Unit,
    onUpdatePayment: (JsonObject) -> Unit,
    onOpenConcession: () -> Unit,
    onOpenStudentPlan: () -> Unit,
    onAutoGenerate: () -> Unit,
    onDeactivateConcession: (String) -> Unit,
    onReverseAdjustment: (String) -> Unit,
    onPayOnline: (List<String>?) -> Unit,
) {
    val palette = MaterialTheme.brand
    val role = me.school?.role ?: me.role
    val isAdmin = role == "school_admin"
    val student = value.obj("student")
    val assessments = value.objects("assessments")
    val monthly = value.objects("monthly")
    val payments = value.objects("payments")
    val adjustments = value.objects("adjustments")
    val concessions = value.objects("concessions")
    val gateway = value.obj("gateway")
    val gatewayEnabled = gateway?.bool("enabled") == true
    val summary = value.objects("summary")
    val transport = value.objects("transport")
    val today = todayIso()

    SurfaceCard {
        Text(student?.nonBlank("name") ?: "Student", style = MaterialTheme.typography.titleLarge)
        Text(student?.nonBlank("student_code").orEmpty(), style = MaterialTheme.typography.bodySmall, color = palette.muted)
        val hasOpen = assessments.any {
            it.nonBlank("voided_at") == null && it.nonBlank("status") != "WAIVED" &&
                (it.double("amount_due") ?: 0.0) > (it.double("amount_paid") ?: 0.0)
        }
        if (manage) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onAssignTransport, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.DirectionsBus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Transport")
                }
                Button(
                    enabled = hasOpen,
                    onClick = { onCollect(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Wallet, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Record payment")
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onAutoGenerate) { Text("Auto-generate dues") }
                OutlinedButton(onClick = onOpenStudentPlan) { Text("Student plan") }
                OutlinedButton(onClick = onOpenConcession) { Text("Add concession") }
            }
        } else if (role == "parent" && gatewayEnabled && hasOpen) {
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onPayOnline(null) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Wallet, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Pay fees online")
            }
        }
    }

    FeeTotalsBlock(summary)

    MonthlyFeeStatusCardList(
        monthly = monthly,
        gatewayEnabled = !manage && role == "parent" && gatewayEnabled,
        onPayMonth = { ids -> onPayOnline(ids) },
    )

    val upcoming = assessments.filter {
        it.nonBlank("voided_at") == null && it.nonBlank("status") != "WAIVED" &&
            (it.double("amount_due") ?: 0.0) > (it.double("amount_paid") ?: 0.0) &&
            (it.nonBlank("due_on")?.take(10) ?: "") >= today
    }
    SurfaceCard {
        Text("Upcoming installments", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        if (upcoming.isEmpty()) {
            Text("No upcoming unpaid installments.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
        } else {
            upcoming.take(3).forEach { f ->
                val bal = (f.double("amount_due") ?: 0.0) - (f.double("amount_paid") ?: 0.0)
                InfoRow("${f.nonBlank("fee_type") ?: "Fee"} · Due ${formatDate(f.nonBlank("due_on"))}", formatMoney(bal, f.nonBlank("currency")))
            }
        }
    }

    val academicFees = assessments.filter { it.nonBlank("category") != "TRANSPORT" }
    SectionTitle("Academic fees (${academicFees.size})")
    if (academicFees.isEmpty()) EmptyState("No academic fee assessments")
    academicFees.forEach { f ->
        AssessmentCard(f, today, manage, isAdmin, onCollect, onRemind, onAdjustFee, onVoid)
    }

    val transportFees = assessments.filter { it.nonBlank("category") == "TRANSPORT" }
    SectionTitle("Transport fees (${transportFees.size})")
    transportFees.forEach { f ->
        AssessmentCard(f, today, manage, isAdmin, onCollect, onRemind, onAdjustFee, onVoid)
    }
    transport.forEach { t ->
        val tid = t.string("id").orEmpty()
        val endedOn = t.nonBlank("ended_on")
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(t.nonBlank("route_name") ?: "Route", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${formatDate(t.nonBlank("starts_on"))} – ${formatDate(endedOn ?: t.nonBlank("ends_on"))} · ${formatMoney(t.double("amount") ?: 0.0)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                    )
                }
                if (manage && endedOn == null) {
                    OutlinedButton(onClick = { onEndTransport(tid) }) { Text("End service") }
                }
            }
        }
    }

    SectionTitle("Payment history & receipts (${payments.size})")
    if (payments.isEmpty()) EmptyState("No payments recorded")
    payments.forEach { p ->
        val pid = p.string("id").orEmpty()
        val reversed = p.nonBlank("reversed_at") != null
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.nonBlank("receipt_no") ?: "Payment", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${if (p.nonBlank("kind") == "OPENING") "Opening balance" else formatDate(p.nonBlank("payment_date"))} · ${formatMoney(p.double("amount") ?: 0.0, p.nonBlank("currency"))} · ${p.nonBlank("payment_method")?.pretty() ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                    )
                    p.nonBlank("reversal_reason")?.let {
                        Text("Reversed: $it", style = MaterialTheme.typography.labelSmall, color = palette.dangerInk)
                    }
                }
                StatusBadge(if (reversed) "Reversed" else "Paid", positive = !reversed)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onOpenReceipt(p) }) {
                    Icon(Icons.Filled.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Receipt")
                }
                if (pid.isNotBlank()) {
                    OutlinedButton(onClick = { onDownloadPdf(pid, p.nonBlank("receipt_no") ?: pid) }) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                }
                if (manage && !reversed && pid.isNotBlank() && p.nonBlank("kind") == "PAYMENT") {
                    OutlinedButton(onClick = { onUpdatePayment(p) }) { Text("Update") }
                    TextButton(onClick = { onReversePayment(pid) }) { Text("Reverse", color = palette.dangerInk) }
                } else if (manage && !reversed && pid.isNotBlank()) {
                    TextButton(onClick = { onReversePayment(pid) }) { Text("Reverse", color = palette.dangerInk) }
                }
            }
        }
    }

    if (concessions.isNotEmpty() || adjustments.isNotEmpty()) {
        SectionTitle("Scholarships, concessions & adjustments")
        concessions.forEach { c ->
            val cid = c.string("id").orEmpty()
            val active = c.bool("active") == true
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.nonBlank("title") ?: "Concession", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${c.nonBlank("kind")?.pretty() ?: ""} · ${if (c.nonBlank("mode") == "PERCENTAGE") "${c.double("value") ?: 0.0}%" else formatMoney(c.double("value") ?: 0.0)} · ${c.nonBlank("reason") ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                        )
                    }
                    if (manage && active && cid.isNotBlank()) {
                        TextButton(onClick = { onDeactivateConcession(cid) }) { Text("Deactivate", color = palette.dangerInk) }
                    } else {
                        StatusBadge(if (active) "Active" else "Ended", positive = active)
                    }
                }
            }
        }
        adjustments.forEach { adj ->
            val aid = adj.string("id").orEmpty()
            val revoked = adj.nonBlank("reversed_at") != null
            val kind = adj.nonBlank("kind") ?: "DISCOUNT"
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${adj.nonBlank("title") ?: kind.pretty()} (${adj.nonBlank("fee_type") ?: ""})", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${if (kind == "LATE_FEE") "+" else "-"}${formatMoney(adj.double("amount") ?: 0.0)} · ${adj.nonBlank("reason") ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                        )
                    }
                    if (manage && !revoked && aid.isNotBlank()) {
                        TextButton(onClick = { onReverseAdjustment(aid) }) { Text("Reverse", color = palette.dangerInk) }
                    } else if (revoked) {
                        StatusBadge("Reversed", positive = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun AssessmentCard(
    f: JsonObject,
    today: String,
    manage: Boolean,
    isAdmin: Boolean,
    onCollect: (String?) -> Unit,
    onRemind: (String) -> Unit,
    onAdjust: (JsonObject) -> Unit,
    onVoid: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val fid = f.string("id").orEmpty()
    val dueAmt = f.double("amount_due") ?: 0.0
    val paidAmt = f.double("amount_paid") ?: 0.0
    val balance = dueAmt - paidAmt
    val voided = f.nonBlank("voided_at") != null
    val status = when {
        voided -> "Voided"
        f.nonBlank("status") == "WAIVED" -> "Waived"
        balance <= 0.0 -> "Paid"
        (f.nonBlank("due_on")?.take(10) ?: "") < today -> "Overdue"
        paidAmt > 0.0 -> "Partially paid"
        else -> "Pending"
    }
    SurfaceCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(f.nonBlank("fee_type") ?: "Fee", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${f.nonBlank("installment_label") ?: f.nonBlank("category")?.pretty() ?: ""} · Due ${formatDate(f.nonBlank("due_on"))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
                Text(
                    "Payable ${formatMoney(dueAmt, f.nonBlank("currency"))} · Paid ${formatMoney(paidAmt, f.nonBlank("currency"))} · Bal ${formatMoney(if (f.nonBlank("status") == "WAIVED") 0.0 else balance, f.nonBlank("currency"))}",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            StatusBadge(status, positive = status == "Paid")
        }
        if (manage && !voided && f.nonBlank("status") != "WAIVED") {
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (balance > 0.0) {
                    OutlinedButton(onClick = { onCollect(fid) }) { Text("Collect") }
                    OutlinedButton(onClick = { onRemind(fid) }) { Text("Remind") }
                }
                OutlinedButton(onClick = { onAdjust(f) }) { Text("Adjust") }
                if (paidAmt == 0.0) {
                    TextButton(onClick = { onVoid(fid) }) { Text("Void", color = palette.dangerInk) }
                }
            }
        }
    }
}

@Composable
private fun CollectPaymentDialog(
    container: AppContainer,
    fees: List<JsonObject>,
    studentId: String,
    sessionId: String,
    initialFeeId: String?,
    onDismiss: () -> Unit,
    onReceiptCreated: (JsonObject) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var amounts by remember {
        mutableStateOf(
            fees.associate { f ->
                val fid = f.string("id").orEmpty()
                val bal = ((f.double("amount_due") ?: 0.0) - (f.double("amount_paid") ?: 0.0)).coerceAtLeast(0.0)
                fid to if (fid == initialFeeId) String.format(Locale.US, "%.2f", bal) else ""
            },
        )
    }
    var date by remember { mutableStateOf(todayIso()) }
    var method by remember { mutableStateOf("CASH") }
    var reference by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var receiptNo by remember { mutableStateOf("") }
    var review by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val total = fees.sumOf { ((amounts[it.string("id").orEmpty()]?.toDoubleOrNull() ?: 0.0) * 100.0) } / 100.0

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text(if (review) "Confirm fee payment" else "Record fee payment") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (review) {
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.accentSoft, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Confirm receipt of ${formatMoney(total)} by ${method.pretty()} on ${formatDate(date)}.",
                            modifier = Modifier.padding(10.dp),
                            color = palette.accentInk,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    fees.filter { (amounts[it.string("id").orEmpty()]?.toDoubleOrNull() ?: 0.0) > 0.0 }.forEach { f ->
                        val amt = amounts[f.string("id").orEmpty()]?.toDoubleOrNull() ?: 0.0
                        InfoRow(f.nonBlank("fee_type") ?: "Fee", formatMoney(amt, f.nonBlank("currency")))
                    }
                    Text("Reference: ${reference.ifBlank { "—" }} · Receipt: ${receiptNo.ifBlank { "Auto" }}", style = MaterialTheme.typography.bodySmall)
                } else {
                    OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Payment date: ${formatDate(date)}")
                    }
                    SelectField("Payment method", method, FEE_METHODS, onChange = { method = it })
                    fees.forEach { f ->
                        val fid = f.string("id").orEmpty()
                        val bal = ((f.double("amount_due") ?: 0.0) - (f.double("amount_paid") ?: 0.0)).coerceAtLeast(0.0)
                        OutlinedTextField(
                            value = amounts[fid].orEmpty(),
                            onValueChange = { nv -> amounts = amounts + (fid to nv) },
                            label = { Text("${f.nonBlank("fee_type") ?: "Fee"} (bal ${formatMoney(bal, f.nonBlank("currency"))})") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    LabeledField("Reference (optional)", reference, { reference = it })
                    LabeledField("Custom receipt # (optional)", receiptNo, { receiptNo = it })
                    LabeledField("Notes (optional)", note, { note = it }, singleLine = false)
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    val allocs = fees.mapNotNull { f ->
                        val fid = f.string("id").orEmpty()
                        val amt = amounts[fid]?.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) fid to amt else null
                    }
                    if (allocs.isEmpty()) { error = "Allocate an amount to at least one fee installment."; return@Button }
                    if (!review) { error = null; review = true; return@Button }
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            container.repo.collectFeePayment(
                                buildJsonObject {
                                    put("student_id", studentId)
                                    put("academic_session_id", sessionId)
                                    put("payment_date", date)
                                    put("payment_method", method)
                                    put("reference", reference.trim())
                                    put("note", note.trim())
                                    if (receiptNo.isNotBlank()) put("receipt_no", receiptNo.trim())
                                    put(
                                        "allocations",
                                        buildJsonArray {
                                            allocs.forEach { (fid, amt) ->
                                                add(buildJsonObject {
                                                    put("fee_id", fid)
                                                    put("amount", amt)
                                                })
                                            }
                                        },
                                    )
                                },
                            )
                        }.onSuccess { res ->
                            val r = res.obj("receipt") ?: res
                            onReceiptCreated(r)
                        }.onFailure {
                            error = it.friendlyMessage()
                            review = false
                        }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Recording…" else if (review) "Confirm & save" else "Review payment") }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = { if (review) review = false else onDismiss() }) {
                Text(if (review) "Back" else "Cancel")
            }
        },
    )

    if (pickDate) {
        ShowDatePickerDialog(date, { pickDate = false }) { date = it; pickDate = false }
    }
}

@Composable
fun FeeReceiptDialog(
    container: AppContainer,
    receipt: JsonObject,
    payment: JsonObject?,
    onDismiss: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val cur = receipt.nonBlank("currency") ?: "INR"
    val revReason = payment?.nonBlank("reversal_reason")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text("Fee receipt") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(receipt.nonBlank("school_name") ?: "School", style = MaterialTheme.typography.titleMedium)
                Text(receipt.nonBlank("receipt_no").orEmpty(), style = MaterialTheme.typography.labelLarge, color = palette.accentInk)
                if (!revReason.isNullOrBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.dangerSoft, modifier = Modifier.fillMaxWidth()) {
                        Text("Reversed — $revReason", modifier = Modifier.padding(10.dp), color = palette.dangerInk, style = MaterialTheme.typography.bodySmall)
                    }
                }
                HorizontalDivider(color = palette.line)
                InfoRow("Student", receipt.nonBlank("student_name") ?: "—")
                InfoRow("Code", receipt.nonBlank("student_code") ?: "—")
                InfoRow("Class", receipt.nonBlank("class_label") ?: "—")
                InfoRow("Academic year", receipt.nonBlank("academic_year") ?: "—")
                InfoRow("Payment date", formatDate(receipt.nonBlank("payment_date")))
                InfoRow("Method", receipt.nonBlank("payment_method")?.pretty() ?: "—")
                InfoRow("Reference", receipt.nonBlank("reference") ?: "—")
                HorizontalDivider(color = palette.line)
                receipt.objects("lines").forEach { l ->
                    InfoRow(
                        "${l.nonBlank("label") ?: "Fee"} (${l.nonBlank("installment") ?: ""})",
                        formatMoney(l.double("amount") ?: 0.0, cur),
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = palette.accentSoft, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        InfoRow("Amount paid", formatMoney(receipt.double("amount") ?: 0.0, cur))
                        InfoRow("Year balance after", formatMoney(receipt.double("balance_after") ?: 0.0, cur))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        val pid = payment?.string("id") ?: receipt.string("payment_id")
                        val rno = receipt.nonBlank("receipt_no") ?: pid ?: "copy"
                        if (!pid.isNullOrBlank()) {
                            runCatching {
                                container.files.downloadAndOpen(
                                    container.api,
                                    "/fees/payments/$pid/receipt",
                                    "receipt-$rno.pdf",
                                    "application/pdf",
                                )
                            }.onFailure {
                                val fallback = "${receipt.nonBlank("school_name") ?: "Vidyalayaa"} — Receipt $rno (${formatMoney(receipt.double("amount") ?: 0.0, cur)})"
                                container.files.saveTextAndShare(fallback, "fee-receipt-$rno.txt", "text/plain")
                            }
                        } else {
                            val txt = buildString {
                                appendLine("${receipt.nonBlank("school_name") ?: "Vidyalayaa"} — Fee Receipt")
                                appendLine("Receipt No: ${receipt.nonBlank("receipt_no") ?: "—"}")
                                appendLine("Student: ${receipt.nonBlank("student_name") ?: "—"} (${receipt.nonBlank("student_code") ?: "—"})")
                                appendLine("Class: ${receipt.nonBlank("class_label") ?: "—"} · Year: ${receipt.nonBlank("academic_year") ?: "—"}")
                                appendLine("Date: ${formatDate(receipt.nonBlank("payment_date"))} · Method: ${receipt.nonBlank("payment_method")?.pretty() ?: "—"}")
                                appendLine()
                                receipt.objects("lines").forEach { l ->
                                    appendLine("- ${l.nonBlank("label") ?: "Fee"}: ${formatMoney(l.double("amount") ?: 0.0, cur)}")
                                }
                                appendLine()
                                appendLine("Amount Paid: ${formatMoney(receipt.double("amount") ?: 0.0, cur)}")
                                appendLine("Balance After: ${formatMoney(receipt.double("balance_after") ?: 0.0, cur)}")
                            }
                            container.files.saveTextAndShare(txt, "fee-receipt-$rno.txt", "text/plain")
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (payment?.string("id") != null) "Download PDF" else "Export receipt") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun FeeStructureFormDialog(
    container: AppContainer,
    year: String,
    grade: String,
    classes: List<JsonObject>,
    latest: JsonObject?,
    defaultStart: String,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(latest?.nonBlank("mode") ?: "SAME") }
    var autoGenerate by remember { mutableStateOf(latest?.bool("auto_generate") ?: false) }
    var description by remember { mutableStateOf(latest?.nonBlank("description").orEmpty()) }
    var items by remember {
        mutableStateOf<List<MutableMap<String, String>>>(
            latest?.objects("items")?.map {
                mutableMapOf(
                    "class_id" to (it.string("class_id") ?: ""),
                    "category" to (it.nonBlank("category") ?: "TUITION"),
                    "label" to (it.nonBlank("label") ?: "Tuition"),
                    "amount" to (it.double("amount")?.toString() ?: "0"),
                    "frequency" to (it.nonBlank("frequency") ?: "MONTHLY"),
                    "first_due_on" to (it.nonBlank("first_due_on")?.take(10) ?: defaultStart),
                )
            } ?: emptyList(),
        )
    }
    var pickDueIdx by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Class $grade fee structure") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField(
                    label = "Mode",
                    value = mode,
                    options = listOf("SAME", "SECTION"),
                    labels = mapOf("SAME" to "Same fee for all sections", "SECTION" to "Different fees by section"),
                    onChange = { mode = it; items = emptyList() },
                )
                val targetGroups = if (mode == "SAME") listOf("" to "All sections") else classes.map { (it.string("id") ?: "") to "Section ${it.nonBlank("section") ?: ""}" }
                targetGroups.forEach { (cid, groupTitle) ->
                    Text(groupTitle, style = MaterialTheme.typography.titleSmall)
                    items.forEachIndexed { idx, map ->
                        if ((map["class_id"] ?: "") == cid) {
                            Surface(shape = RoundedCornerShape(10.dp), color = palette.surfaceMuted, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SelectField("Category", map["category"] ?: "TUITION", FEE_CATEGORIES, onChange = { v ->
                                        items = items.mapIndexed { i, m -> if (i == idx) m.toMutableMap().apply { put("category", v) } else m }
                                    })
                                    LabeledField("Fee label", map["label"] ?: "", { v ->
                                        items = items.mapIndexed { i, m -> if (i == idx) m.toMutableMap().apply { put("label", v) } else m }
                                    })
                                    LabeledField("Amount (INR)", map["amount"] ?: "", { v ->
                                        items = items.mapIndexed { i, m -> if (i == idx) m.toMutableMap().apply { put("amount", v) } else m }
                                    }, keyboardType = KeyboardType.Decimal)
                                    SelectField("Schedule", map["frequency"] ?: "MONTHLY", FEE_FREQUENCIES, onChange = { v ->
                                        items = items.mapIndexed { i, m -> if (i == idx) m.toMutableMap().apply { put("frequency", v) } else m }
                                    })
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        TextButton(onClick = { pickDueIdx = idx }) { Text("Due: ${formatDate(map["first_due_on"])}") }
                                        TextButton(onClick = { items = items.filterIndexed { i, _ -> i != idx } }) { Text("Remove", color = palette.dangerInk) }
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            items = items + mutableMapOf(
                                "class_id" to cid,
                                "category" to "TUITION",
                                "label" to "Tuition",
                                "amount" to "",
                                "frequency" to "MONTHLY",
                                "first_due_on" to defaultStart,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("+ Add item ($groupTitle)") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = autoGenerate, onCheckedChange = { autoGenerate = it })
                    Text("Auto-generate student fee dues", style = MaterialTheme.typography.bodySmall)
                }
                LabeledField("Description (optional)", description, { description = it })
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && items.isNotEmpty(),
                onClick = {
                    val parsed = mutableListOf<Pair<MutableMap<String, String>, Double>>()
                    for (m in items) {
                        val amt = m["amount"]?.toDoubleOrNull()
                        if (m["label"].isNullOrBlank() || amt == null || amt <= 0.0) {
                            error = "Every fee item needs a label and positive amount."
                            return@Button
                        }
                        parsed += m to amt
                    }
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            container.repo.saveFeeStructure(
                                buildJsonObject {
                                    put("academic_session_id", year)
                                    put("grade", grade)
                                    put("mode", mode)
                                    put("expected_version", latest?.int("version") ?: 0)
                                    put("auto_generate", autoGenerate)
                                    put("description", description.trim())
                                    put(
                                        "items",
                                        buildJsonArray {
                                            parsed.forEach { (m, amt) ->
                                                val freq = m["frequency"] ?: "MONTHLY"
                                                val due = m["first_due_on"] ?: defaultStart
                                                add(buildJsonObject {
                                                    val cid = m["class_id"]
                                                    if (cid.isNullOrBlank()) put("class_id", JsonNull) else put("class_id", cid)
                                                    put("category", m["category"] ?: "TUITION")
                                                    put("label", m["label"]?.trim().orEmpty())
                                                    put("amount", amt)
                                                    put("frequency", freq)
                                                    put("first_due_on", due)
                                                    if (freq == "CUSTOM") {
                                                        put("custom_schedule", buildJsonArray {
                                                            add(buildJsonObject {
                                                                put("due_on", due)
                                                                put("amount", amt)
                                                            })
                                                        })
                                                    }
                                                })
                                            }
                                        },
                                    )
                                },
                            )
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save new version") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )

    pickDueIdx?.let { idx ->
        val cur = items.getOrNull(idx)?.get("first_due_on")
        ShowDatePickerDialog(cur, { pickDueIdx = null }) { chosen ->
            items = items.mapIndexed { i, m -> if (i == idx) m.toMutableMap().apply { put("first_due_on", chosen) } else m }
            pickDueIdx = null
        }
    }
}

@Composable
private fun RouteEditorDialog(
    container: AppContainer,
    initial: JsonObject?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial?.nonBlank("name").orEmpty()) }
    var description by remember { mutableStateOf(initial?.nonBlank("description").orEmpty()) }
    var active by remember { mutableStateOf(initial?.bool("active") ?: true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text(if (initial != null) "Edit transport route" else "Add transport route") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Route / service name", name, { name = it })
                LabeledField("Description", description, { description = it }, singleLine = false)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("Available for new assignments", style = MaterialTheme.typography.bodySmall)
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && name.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            val body = buildJsonObject {
                                put("name", name.trim())
                                put("description", description.trim())
                                put("active", active)
                            }
                            if (initial == null) container.repo.createFeeRoute(body)
                            else container.repo.updateFeeRoute(initial.string("id").orEmpty(), body)
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save route") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun TransportAssignDialog(
    container: AppContainer,
    studentId: String,
    year: String,
    defaultStart: String,
    defaultEnd: String,
    routes: List<JsonObject>,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var routeId by remember { mutableStateOf(routes.firstOrNull()?.string("id").orEmpty()) }
    var amount by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf("MONTHLY") }
    var starts by remember { mutableStateOf(defaultStart) }
    var ends by remember { mutableStateOf(defaultEnd) }
    var due by remember { mutableStateOf(defaultStart) }
    var pickFor by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Assign student transport") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField(
                    label = "Route / service",
                    value = routeId,
                    options = routes.mapNotNull { it.string("id") }.ifEmpty { listOf("") },
                    labels = routes.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Route") },
                    onChange = { routeId = it },
                )
                LabeledField("Bus fee per installment (INR)", amount, { amount = it }, keyboardType = KeyboardType.Decimal)
                SelectField("Billing frequency", frequency, FEE_FREQUENCIES, onChange = { frequency = it })
                OutlinedButton(onClick = { pickFor = "starts" }, modifier = Modifier.fillMaxWidth()) { Text("Starts: ${formatDate(starts)}") }
                OutlinedButton(onClick = { pickFor = "ends" }, modifier = Modifier.fillMaxWidth()) { Text("Ends: ${formatDate(ends)}") }
                OutlinedButton(onClick = { pickFor = "due" }, modifier = Modifier.fillMaxWidth()) { Text("First due: ${formatDate(due)}") }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && routeId.isNotBlank(),
                onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) { error = "Enter a valid fee amount."; return@Button }
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.assignTransport(
                                buildJsonObject {
                                    put("student_id", studentId)
                                    put("academic_session_id", year)
                                    put("route_id", routeId)
                                    put("amount", amt)
                                    put("frequency", frequency)
                                    put("starts_on", starts)
                                    put("ends_on", ends)
                                    put("first_due_on", due)
                                },
                            )
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Assigning…" else "Assign & assess") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )

    pickFor?.let { tag ->
        val cur = when (tag) { "starts" -> starts; "ends" -> ends; else -> due }
        ShowDatePickerDialog(cur, { pickFor = null }) { chosen ->
            when (tag) {
                "starts" -> starts = chosen
                "ends" -> ends = chosen
                else -> due = chosen
            }
            pickFor = null
        }
    }
}

@Composable
private fun FeeReasonDialog(
    container: AppContainer,
    title: String,
    endpoint: String,
    isTransportEnd: Boolean,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf("") }
    var endedOn by remember { mutableStateOf(todayIso()) }
    var pickDate by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isTransportEnd) "Future unpaid transport installments will be voided."
                    else "The original record is retained in your school's audit trail.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
                if (isTransportEnd) {
                    OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Last service date: ${formatDate(endedOn)}")
                    }
                }
                LabeledField("Reason (min 5 characters)", reason, { reason = it }, singleLine = false)
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && reason.trim().length >= 5,
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            val body = buildJsonObject {
                                put("reason", reason.trim())
                                if (isTransportEnd) put("ended_on", endedOn)
                            }
                            container.api.post(endpoint, body, idempotencyKey = java.util.UUID.randomUUID().toString())
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.dangerInk, contentColor = palette.onAction),
            ) { Text(if (busy) "Working…" else "Confirm") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )

    if (pickDate) {
        ShowDatePickerDialog(endedOn, { pickDate = false }) { endedOn = it; pickDate = false }
    }
}
