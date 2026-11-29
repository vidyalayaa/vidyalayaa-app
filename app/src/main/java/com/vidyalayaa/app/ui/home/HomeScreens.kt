package com.vidyalayaa.app.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.push.NotificationBus
import com.vidyalayaa.app.push.formatNotificationContent
import com.vidyalayaa.app.ui.auth.generateQrBitmap
import com.vidyalayaa.app.ui.components.AskVidyalayaaDialog
import com.vidyalayaa.app.ui.components.BarChart
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.PersonAvatar
import com.vidyalayaa.app.ui.components.ProgressRow
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.fees.FeesScreen
import com.vidyalayaa.app.ui.fees.OnlineFeePayDialog
import com.vidyalayaa.app.ui.fees.normalizeFeeStatusLabel
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.pretty
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

private data class HomeBundle(
    val dashboard: JsonObject,
    val analytics: JsonObject? = null,
    val feeReports: JsonObject? = null,
    val teachingClasses: List<JsonObject> = emptyList(),
    val pendingCorrections: Int = 0,
    val events: List<JsonObject> = emptyList(),
)

private data class ParentBundle(
    val profile: JsonObject? = null,
    val children: List<JsonObject> = emptyList(),
    val overview: JsonObject? = null,
    val analytics: JsonObject? = null,
    val events: List<JsonObject> = emptyList(),
    val notices: List<JsonObject> = emptyList(),
)

@Composable
fun HomeScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
) {
    val role = me.role.orEmpty().lowercase(Locale.US)
    if (role == "finance_staff") {
        FeesScreen(container, me, nav)
        return
    }
    if (role == "parent") {
        ParentHomeScreen(container, me, nav)
        return
    }
    if (role == "student") {
        StudentHomeScreen(container, me, nav)
        return
    }

    val isPrincipalOrAdmin = role == "school_admin" || role == "principal"
    val isTeacher = role == "teacher"

    var refreshKey by remember { mutableIntStateOf(0) }
    val notifTick by NotificationBus.updates.collectAsStateWithLifecycle()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var bundle by remember { mutableStateOf<HomeBundle?>(null) }
    var showAskDialog by remember { mutableStateOf(false) }

    if (showAskDialog) {
        AskVidyalayaaDialog(container = container, me = me, nav = nav, onDismiss = { showAskDialog = false })
    }

    LaunchedEffect(me.school, me.role, refreshKey, notifTick) {
        loading = true
        error = null
        try {
            val loaded = coroutineScope {
                val dashJob = async { container.repo.dashboard() }
                val analyticsJob = async {
                    if (me.can("marks.read")) {
                        runCatching { container.repo.analyticsOverview() }.getOrNull()
                    } else null
                }
                val feesJob = async {
                    if (isPrincipalOrAdmin && me.can("fees.read")) {
                        runCatching { container.repo.feeReports(emptyMap()) }.getOrNull()
                    } else null
                }
                val classesJob = async {
                    if (isTeacher) {
                        runCatching { container.repo.teachingClasses() }.getOrElse { emptyList() }
                    } else emptyList()
                }
                val correctionsJob = async {
                    if (isPrincipalOrAdmin) {
                        runCatching { container.repo.corrections(mapOf("status" to "REQUESTED", "reviewable" to "1")) }
                            .map { it.arr("data").size }
                            .getOrDefault(0)
                    } else 0
                }
                val eventsJob = async {
                    if (me.can("calendar.read")) {
                        val today = LocalDate.now()
                        val range = mapOf("from" to today.toString(), "to" to today.plusDays(30).toString())
                        runCatching { container.repo.calendarEvents(range) }
                            .map { it.arrObjects("data") }
                            .getOrElse { emptyList() }
                    } else emptyList()
                }

                HomeBundle(
                    dashboard = dashJob.await(),
                    analytics = analyticsJob.await(),
                    feeReports = feesJob.await(),
                    teachingClasses = classesJob.await(),
                    pendingCorrections = correctionsJob.await(),
                    events = eventsJob.await(),
                )
            }
            bundle = loaded
        } catch (t: Throwable) {
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val firstName = remember(me) { extractFirstName(me) }
    val schoolName = me.school?.schoolName?.takeIf { it.isNotBlank() } ?: "Vidyalayaa Campus"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.brand.canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PageHeading(
                eyebrow = bundle?.dashboard?.str("date")?.takeIf { it.isNotBlank() } ?: "Today's Brief",
                title = "Morning brief",
                subtitle = "$schoolName · ${roleDisplayName(me.role.orEmpty())}",
                action = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isPrincipalOrAdmin || isTeacher) {
                            IconButton(onClick = { showAskDialog = true }) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "Ask Vidyalayaa", tint = MaterialTheme.brand.accentInk)
                            }
                        }
                        IconButton(onClick = { refreshKey++ }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh dashboard", tint = MaterialTheme.brand.muted)
                        }
                    }
                },
            )
        }

        if (loading && bundle == null) {
            item { InlineLoading() }
            return@LazyColumn
        }

        if (error != null && bundle == null) {
            item { ErrorState(error = error ?: "Unable to load dashboard.", onRetry = { refreshKey++ }) }
            return@LazyColumn
        }

        val current = bundle ?: return@LazyColumn
        val dash = current.dashboard
        val stats = dash.obj("stats")
        val totalStudents = stats?.intVal("students") ?: 0
        val present = stats?.intVal("present") ?: 0
        val late = stats?.intVal("late") ?: 0
        val absent = stats?.intVal("absent") ?: 0
        val deviceHealth = dash.obj("deviceHealth") ?: dash.obj("device_health")
        val trendList = dash.arrObjects("trend")
        val recentList = dash.arrObjects("recent")
        val notices = dash.arrObjects("notices")
        val configured = dash.boolVal("configured") ?: true

        if (!configured && isPrincipalOrAdmin) {
            item {
                Surface(
                    color = MaterialTheme.brand.warningSoft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.brand.warningLine),
                    modifier = Modifier.fillMaxWidth().clickable { nav.navigate("academics") },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.brand.warningInk)
                        Column(Modifier.weight(1f)) {
                            Text("Complete campus setup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.brand.warningInk)
                            Text("Set up academic sessions, classes, and students to activate daily attendance and analytics.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.brand.warningInk)
                        }
                    }
                }
            }
        }

        val offlineReaders = deviceHealth?.let { (it.intVal("total") ?: 0) - (it.intVal("online") ?: 0) } ?: 0
        if (offlineReaders > 0 && isPrincipalOrAdmin && me.featureOn("nfc_attendance")) {
            item {
                Surface(
                    color = MaterialTheme.brand.dangerSoft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.brand.dangerLine),
                    modifier = Modifier.fillMaxWidth().clickable { nav.navigate("devices") },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Sensors, contentDescription = null, tint = MaterialTheme.brand.dangerInk)
                        Text(
                            "$offlineReaders NFC gate reader${if (offlineReaders == 1) " is" else "s are"} currently offline. Tap to check devices.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.brand.dangerInk,
                        )
                    }
                }
            }
        }

        if (isPrincipalOrAdmin) {
            current.analytics?.let { analytics ->
                item {
                    AcademicOverviewCard(
                        analytics = analytics,
                        onOpenResults = { nav.navigate("intelligence") },
                    )
                }
            }

            if (current.events.isNotEmpty()) {
                item {
                    UpcomingEventsCard(
                        events = current.events,
                        onOpenCalendar = { nav.navigate("calendar") },
                    )
                }
            }

            item {
                AdminActionStrip(
                    pendingCorrections = current.pendingCorrections,
                    canMarkAttendance = me.can("attendance.manual_write"),
                    canReviewCorrections = me.can("attendance.correct_approve"),
                    canPostAnnouncement = me.can("announcements.write"),
                    canOpenFees = me.can("fees.read"),
                    canIssueCard = me.can("cards.manage") && me.featureOn("nfc_attendance"),
                    canInviteMember = me.can("users.manage"),
                    onMarkAttendance = { nav.navigate("attendance") },
                    onReviewCorrections = { nav.navigate("corrections") },
                    onPostAnnouncement = { nav.navigate("resource/announcements") },
                    onOpenFees = { nav.navigate("fees") },
                    onIssueCard = { nav.navigate("resource/nfc_cards") },
                    onInviteMember = { nav.navigate("invitations") },
                )
            }

            current.feeReports?.let { feeReport ->
                val summaries = feeReport.arrObjects("summary")
                if (summaries.isNotEmpty()) {
                    item {
                        FeeOverviewCard(
                            summary = summaries.first(),
                            onOpenFees = { nav.navigate("fees") },
                        )
                    }
                }
            }
        } else if (isTeacher) {
            item {
                TeacherPortalSection(
                    classes = current.teachingClasses,
                    onOpenAttendance = { nav.navigate("attendance") },
                    onOpenClassRollCall = { classId -> nav.navigate("attendance/class/$classId") },
                    onOpenHomework = { nav.navigate("homework") },
                    onOpenSubjectTests = { nav.navigate("subject-tests") },
                    onOpenOfficialResults = { nav.navigate("official-results") },
                    onOpenIntelligence = { nav.navigate("intelligence") },
                    onOpenMaterials = { nav.navigate("materials") },
                )
            }
        }

        item {
            WelcomeHeroCard(
                firstName = firstName,
                schoolName = schoolName,
                present = present,
                totalStudents = totalStudents,
                primaryLabel = if (isTeacher) "Mark Class Roll Call" else "Take Attendance",
                onPrimaryClick = { nav.navigate("attendance") },
            )
        }

        item {
            ConnectionHealthCard(
                deviceHealth = deviceHealth,
                canManageDevices = isPrincipalOrAdmin && me.featureOn("nfc_attendance"),
                onOpenDevices = { nav.navigate("devices") },
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        label = "TOTAL STUDENTS",
                        value = totalStudents.toString(),
                        hint = "Active roster",
                        accent = MaterialTheme.brand.accentSoft,
                        modifier = Modifier.weight(1f),
                    )
                    val rate = if (totalStudents > 0) ((present * 100f) / totalStudents).roundToInt() else 0
                    StatTile(
                        label = "PRESENT TODAY",
                        value = present.toString(),
                        hint = "$rate% checked in",
                        accent = MaterialTheme.brand.successSoft,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        label = "LATE ARRIVALS",
                        value = late.toString(),
                        hint = "After bell",
                        accent = MaterialTheme.brand.warningSoft,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "ABSENT",
                        value = absent.toString(),
                        hint = "Not checked in",
                        accent = MaterialTheme.brand.dangerSoft,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (trendList.isNotEmpty()) {
            item {
                SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Attendance overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.brand.ink)
                                Text("Present vs enrolled over recent school days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.brand.muted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                LegendDot("Present", MaterialTheme.brand.chartPrimary)
                                LegendDot("Total", MaterialTheme.brand.chartSecondary.copy(alpha = 0.55f))
                            }
                        }
                        BarChart(
                            values = trendList.map { (it.intVal("present") ?: 0).toFloat() },
                            secondaryValues = trendList.map { (it.intVal("total") ?: 0).toFloat() },
                            labels = trendList.map { it.str("date").takeLast(5) },
                            highlightLast = true,
                        )
                    }
                }
            }
        }

        item {
            NoticeboardCard(
                notices = notices,
                onViewAll = { nav.navigate("resource/announcements") },
            )
        }

        item {
            RecentArrivalsCard(
                container = container,
                recent = recentList,
                onViewAll = { nav.navigate("attendance") },
            )
        }

        item {
            Text(
                text = "vidyalayaa. · $schoolName",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.brand.muted,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentHomeScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
) {
    val schoolId = me.school?.schoolId.orEmpty()
    val scope = rememberCoroutineScope()
    var refreshKey by remember { mutableIntStateOf(0) }
    val notifTick by NotificationBus.updates.collectAsStateWithLifecycle()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedChildId by remember(schoolId) {
        mutableStateOf(container.settings.parentChild(me.id, schoolId).takeIf { it.isNotBlank() })
    }
    var bundle by remember { mutableStateOf<ParentBundle?>(null) }
    var showQrPass by remember { mutableStateOf(false) }
    var showOnlinePay by remember { mutableStateOf(false) }
    var feeActionError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(me.school, selectedChildId, refreshKey, notifTick) {
        loading = true
        error = null
        try {
            val fam = container.repo.familyProfile()
            val children = fam.arrObjects("children")
            val activeId = selectedChildId?.takeIf { id -> children.any { it.str("id") == id } }
                ?: children.firstOrNull()?.str("id")
            if (activeId != null && activeId != selectedChildId) {
                selectedChildId = activeId
                container.settings.setParentChild(me.id, schoolId, activeId)
            }

            val loaded = coroutineScope {
                val ovJob = async {
                    if (activeId != null) runCatching { container.repo.studentOverview(activeId) }.getOrNull() else null
                }
                val anJob = async {
                    if (activeId != null) runCatching { container.repo.analyticsOverview(activeId) }.getOrNull() else null
                }
                val evJob = async {
                    val today = LocalDate.now()
                    val range = mapOf("from" to today.toString(), "to" to today.plusDays(30).toString())
                    runCatching { container.repo.calendarEvents(range) }.map { it.arrObjects("data") }.getOrElse { emptyList() }
                }
                val noJob = async {
                    runCatching { container.repo.notifications(emptyMap()) }.map { it.arrObjects("data") }.getOrElse { emptyList() }
                }
                ParentBundle(
                    profile = fam.obj("profile"),
                    children = children,
                    overview = ovJob.await(),
                    analytics = anJob.await(),
                    events = evJob.await(),
                    notices = noJob.await(),
                )
            }
            bundle = loaded
        } catch (t: Throwable) {
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val firstName = remember(me) { extractFirstName(me) }
    val schoolName = me.school?.schoolName?.takeIf { it.isNotBlank() } ?: "Vidyalayaa"

    val current = bundle
    val children = current?.children.orEmpty()
    val activeChild = children.firstOrNull { it.str("id") == selectedChildId } ?: children.firstOrNull()
    val childId = activeChild?.str("id").orEmpty()

    if (showQrPass && current != null) {
        val ov = current.overview
        val st = ov?.obj("student") ?: activeChild
        val cardUid = ov?.obj("card")?.str("card_uid").orEmpty()
        val code = st?.str("student_code").orEmpty()
        val qrContent = cardUid.ifBlank { code }.ifBlank { childId }
        PassQrDialog(
            studentName = "${st?.str("first_name").orEmpty()} ${st?.str("last_name").orEmpty()}".trim().ifBlank { "Student" },
            qrPayload = qrContent,
            cardNumber = cardUid,
            onDismiss = { showQrPass = false },
        )
    }

    if (showOnlinePay && current != null && childId.isNotBlank()) {
        val feesObj = current.overview?.obj("fees")
        val gw = feesObj?.obj("gateway")
        val monthly = feesObj?.arrObjects("monthly").orEmpty()
        val fees = monthly.flatMap { it.arrObjects("fees") }
        val sessionId = fees.firstOrNull()?.str("academic_session_id").orEmpty()
        if (gw != null && gw.boolVal("enabled") == true && sessionId.isNotBlank()) {
            OnlineFeePayDialog(
                container = container,
                studentId = childId,
                academicSessionId = sessionId,
                openFees = fees,
                gateway = gw,
                onDismiss = { showOnlinePay = false },
                onSettled = {
                    showOnlinePay = false
                    refreshKey++
                },
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.brand.canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PageHeading(
                eyebrow = "PARENT PORTAL · $schoolName",
                title = "Welcome, $firstName",
                subtitle = "Follow attendance, classes, homework, marks, and fee statements.",
                action = {
                    IconButton(onClick = { refreshKey++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = MaterialTheme.brand.muted)
                    }
                },
            )
        }

        if (loading && bundle == null) {
            item { InlineLoading() }
            return@LazyColumn
        }

        if (error != null && bundle == null) {
            item { ErrorState(error = error ?: "Unable to load family workspace.", onRetry = { refreshKey++ }) }
            return@LazyColumn
        }

        if (children.isEmpty()) {
            item {
                EmptyState(
                    title = "No student linked yet",
                    message = "Once the school links a student to your guardian profile, their Digital Pass, attendance, fees, and marks will appear here.",
                )
            }
            return@LazyColumn
        }

        if (children.size > 1) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    children.forEach { child ->
                        val id = child.str("id")
                        val selected = id == childId
                        val childName = "${child.str("first_name")} ${child.str("last_name")}".trim()
                            .ifBlank { child.str("student_code") }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) MaterialTheme.brand.accent else MaterialTheme.brand.surface)
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.brand.accentActive else MaterialTheme.brand.line,
                                    RoundedCornerShape(999.dp),
                                )
                                .clickable {
                                    selectedChildId = id
                                    container.settings.setParentChild(me.id, schoolId, id)
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = childName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.brand.onAccent else MaterialTheme.brand.ink,
                            )
                        }
                    }
                }
            }
        }

        val ov = current?.overview
        val studentObj = ov?.obj("student") ?: activeChild
        val enrollmentObj = ov?.obj("enrollment")
        val cardObj = ov?.obj("card")
        val attendanceObj = ov?.obj("attendance")
        val todayAtt = attendanceObj?.obj("today")
        val summaryAtt = attendanceObj?.obj("summary")
        val feesObj = ov?.obj("fees")
        val feeSummary = feesObj?.obj("summary")

        item {
            val studentName = "${studentObj?.str("first_name").orEmpty()} ${studentObj?.str("last_name").orEmpty()}".trim()
                .ifBlank { "Student" }
            val studentCode = studentObj?.str("student_code").orEmpty()
            val gradeSec = listOfNotNull(
                enrollmentObj?.str("grade")?.takeIf { it.isNotBlank() }?.let { "Grade $it" },
                enrollmentObj?.str("section")?.takeIf { it.isNotBlank() }?.let { "Sec $it" },
            ).joinToString(" · ").ifBlank { "Enrolled" }
            val todayStatus = todayAtt?.str("attendance_status").orEmpty()
                .ifBlank { todayAtt?.str("status").orEmpty() }
                .ifBlank { "not_marked" }
            val movement = todayAtt?.str("movement_status").orEmpty()
            val rawUid = cardObj?.str("card_uid").orEmpty()
            val photoRev = studentObj?.str("profile_photo_id")?.takeIf { it.isNotBlank() }
                ?: studentObj?.str("photo_revision")?.takeIf { it.isNotBlank() }
                ?: studentObj?.str("photo_updated_at")

            DigitalStudentPassCard(
                container = container,
                studentId = childId,
                studentName = studentName,
                studentCode = studentCode,
                photoRevision = photoRev,
                classLabel = gradeSec,
                schoolName = schoolName,
                todayStatus = todayStatus,
                movementStatus = movement,
                maskedCardNumber = maskCardUid(rawUid),
                onTapPass = { nav.navigate("parent-section/$childId/students") },
                onShowQr = { showQrPass = true },
            )
        }

        item {
            val presentDays = summaryAtt?.intVal("present") ?: 0
            val totalDays = (summaryAtt?.intVal("total") ?: 0).coerceAtLeast(presentDays)
            val attPct = if (totalDays > 0) ((presentDays * 100f) / totalDays).roundToInt() else 0

            val outstanding = feeSummary?.doubleVal("balance") ?: feeSummary?.doubleVal("outstanding") ?: 0.0
            val unpaidCount = feeSummary?.intVal("unpaid_count") ?: 0
            val overdue = feeSummary?.doubleVal("overdue") ?: if (unpaidCount > 0 && outstanding > 0.0) outstanding else 0.0
            val expected = feeSummary?.doubleVal("total_due") ?: feeSummary?.doubleVal("expected") ?: outstanding
            val currency = feeSummary?.str("currency")?.takeIf { it.isNotBlank() } ?: "INR"

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { nav.navigate("parent-section/$childId/attendance") },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("30-DAY ATTENDANCE", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, color = MaterialTheme.brand.muted, fontWeight = FontWeight.Bold)
                            StatusBadge(if (totalDays > 0) "$attPct%" else "No logs")
                        }
                        ProgressRow(
                            label = "$presentDays of $totalDays school days present",
                            value = presentDays.toDouble(),
                            max = totalDays.coerceAtLeast(1).toDouble(),
                            valueLabel = "View details",
                        )
                    }
                }

                val feesObj = current?.overview?.obj("fees")
                val feeMonthly = feesObj?.arrObjects("monthly").orEmpty()
                val recentPayments = feesObj?.arrObjects("recent_payments").orEmpty()
                val latestPayment = recentPayments.firstOrNull { it.str("status") != "REVERSED" }
                val gatewayObj = feesObj?.obj("gateway")
                val gatewayEnabled = gatewayObj?.boolVal("enabled") == true
                val totalPaid = feeSummary?.doubleVal("total_paid") ?: 0.0
                val nextDue = feeSummary?.str("next_due_on")?.takeIf { it.isNotBlank() }

                SurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { nav.navigate("parent-section/$childId/fees") },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("FEE STATEMENT", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, color = MaterialTheme.brand.muted, fontWeight = FontWeight.Bold)
                            StatusBadge(status = if (overdue > 0.0) "overdue" else if (outstanding <= 0.0) "paid" else "due")
                        }
                        Text(
                            text = formatCurrency(outstanding, currency),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (overdue > 0.0) MaterialTheme.brand.dangerInk else MaterialTheme.brand.ink,
                        )
                        Text(
                            text = "Total ${formatCurrency(expected, currency)} · Paid ${formatCurrency(totalPaid, currency)}${nextDue?.let { " · Next due $it" }.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.brand.muted,
                        )
                        if (feeMonthly.isNotEmpty()) {
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                feeMonthly.take(6).forEach { m ->
                                    val mLabel = m.str("label").ifBlank { m.str("month") }
                                    val mStatus = m.str("status").ifBlank { "PENDING" }
                                    Surface(
                                        shape = RoundedCornerShape(100.dp),
                                        color = if (mStatus == "PAID") MaterialTheme.brand.successSoft else if (mStatus == "OVERDUE") MaterialTheme.brand.dangerSoft else MaterialTheme.brand.surfaceMuted,
                                    ) {
                                        Text(
                                            "$mLabel: ${normalizeFeeStatusLabel(mStatus)}",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (mStatus == "OVERDUE") MaterialTheme.brand.dangerInk else MaterialTheme.brand.ink,
                                        )
                                    }
                                }
                            }
                        }
                        if ((gatewayEnabled && outstanding > 0.0 && feeMonthly.isNotEmpty()) || latestPayment != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (gatewayEnabled && outstanding > 0.0 && feeMonthly.isNotEmpty()) {
                                    Button(
                                        onClick = { showOnlinePay = true },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.brand.accent, contentColor = MaterialTheme.brand.onAccent),
                                    ) { Text("Pay online") }
                                }
                                if (latestPayment != null) {
                                    val pid = latestPayment.str("id")
                                    val rno = latestPayment.str("receipt_no").ifBlank { pid }
                                    OutlinedButton(
                                        onClick = {
                                            feeActionError = null
                                            scope.launch {
                                                runCatching {
                                                    container.files.downloadAndOpen(
                                                        container.api,
                                                        "/fees/payments/$pid/receipt",
                                                        "receipt-$rno.pdf",
                                                        "application/pdf",
                                                    )
                                                }.onFailure { feeActionError = it.friendlyMessage() }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) { Text("Download receipt") }
                                }
                            }
                        }
                        feeActionError?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.brand.dangerInk)
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("STUDENT WORKSPACE", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, color = MaterialTheme.brand.muted, fontWeight = FontWeight.Bold)
                val shortcuts = listOf(
                    Triple("Attendance", Icons.Rounded.FactCheck, "parent-section/$childId/attendance"),
                    Triple("Homework", Icons.AutoMirrored.Rounded.Assignment, "parent-section/$childId/homework"),
                    Triple("Results & AI", Icons.Rounded.AutoStories, "parent-section/$childId/results"),
                    Triple("Timetable", Icons.Rounded.Schedule, "parent-section/$childId/timetable"),
                    Triple("Fees & Receipts", Icons.Rounded.ReceiptLong, "parent-section/$childId/fees"),
                    Triple("Calendar", Icons.Rounded.CalendarMonth, "parent-section/$childId/calendar"),
                    Triple("Reports", Icons.Rounded.Badge, "parent-section/$childId/reports"),
                    Triple("Corrections", Icons.Rounded.Notifications, "parent-section/$childId/corrections"),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 2,
                ) {
                    shortcuts.forEach { (title, icon, route) ->
                        SurfaceCard(
                            modifier = Modifier.weight(1f),
                            onClick = { nav.navigate(route) },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.brand.accentSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(icon, contentDescription = null, tint = MaterialTheme.brand.accentInk, modifier = Modifier.size(18.dp))
                                }
                                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.brand.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        current?.analytics?.let { analytics ->
            item {
                AcademicOverviewCard(
                    analytics = analytics,
                    onOpenResults = { nav.navigate("parent-section/$childId/results") },
                )
            }
        }

        if (current?.events.orEmpty().isNotEmpty()) {
            item {
                UpcomingEventsCard(
                    events = current!!.events,
                    onOpenCalendar = { nav.navigate("parent-section/$childId/calendar") },
                )
            }
        }

        if (current?.notices.orEmpty().isNotEmpty()) {
            item {
                NoticeboardCard(
                    notices = current!!.notices,
                    onViewAll = { nav.navigate("notifications") },
                )
            }
        }
    }
}

@Composable
fun StudentHomeScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
) {
    var refreshKey by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf<JsonObject?>(null) }
    var academics by remember { mutableStateOf<JsonObject?>(null) }
    var analytics by remember { mutableStateOf<JsonObject?>(null) }
    var notices by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var events by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var showQrPass by remember { mutableStateOf(false) }

    LaunchedEffect(me.school, me.id, refreshKey) {
        loading = true
        error = null
        try {
            coroutineScope {
                val profJob = async { runCatching { container.repo.studentProfile() }.getOrNull() }
                val acadJob = async { runCatching { container.repo.studentAcademics() }.getOrNull() }
                val anJob = async { runCatching { container.repo.analyticsOverview() }.getOrNull() }
                val noJob = async { runCatching { container.repo.notifications(emptyMap()) }.map { it.arrObjects("data") }.getOrElse { emptyList() } }
                val evJob = async {
                    val today = LocalDate.now()
                    val range = mapOf("from" to today.toString(), "to" to today.plusDays(30).toString())
                    runCatching { container.repo.calendarEvents(range) }.map { it.arrObjects("data") }.getOrElse { emptyList() }
                }
                profile = profJob.await()
                academics = acadJob.await()
                analytics = anJob.await()
                notices = noJob.await()
                events = evJob.await()
            }
        } catch (t: Throwable) {
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val firstName = remember(me) { extractFirstName(me) }
    val schoolName = me.school?.schoolName?.takeIf { it.isNotBlank() } ?: "Vidyalayaa"

    val studentObj = profile?.obj("student") ?: profile?.obj("data") ?: profile
    val enrollmentObj = profile?.obj("enrollment")
        ?: profile?.arrObjects("enrollments")?.firstOrNull { it.boolVal("is_current") == true }
        ?: profile?.arrObjects("enrollments")?.firstOrNull()
        ?: academics?.obj("enrollment")
        ?: academics?.arrObjects("classes")?.firstOrNull()
    val cardObj = profile?.obj("card")
    val todayAtt = profile?.obj("attendance")?.obj("today")

    if (showQrPass) {
        val cardUid = cardObj?.str("card_uid").orEmpty()
        val code = studentObj?.str("student_code").orEmpty()
        PassQrDialog(
            studentName = me.fullName.ifBlank { firstName },
            qrPayload = cardUid.ifBlank { code }.ifBlank { me.id },
            cardNumber = cardUid,
            onDismiss = { showQrPass = false },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.brand.canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PageHeading(
                eyebrow = "STUDENT PORTAL · $schoolName",
                title = "Welcome, $firstName",
                subtitle = "Your classes, attendance pass, homework, exam marks, and AI study plan.",
                action = {
                    IconButton(onClick = { refreshKey++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = MaterialTheme.brand.muted)
                    }
                },
            )
        }

        if (loading && profile == null && academics == null && analytics == null) {
            item { InlineLoading() }
            return@LazyColumn
        }

        if (error != null && profile == null && academics == null && analytics == null) {
            item { ErrorState(error = error ?: "Unable to load student workspace.", onRetry = { refreshKey++ }) }
            return@LazyColumn
        }

        item {
            val fullName = "${studentObj?.str("first_name").orEmpty()} ${studentObj?.str("last_name").orEmpty()}".trim()
                .ifBlank { me.fullName.ifBlank { firstName } }
            val grade = enrollmentObj?.str("grade").orEmpty().ifBlank { studentObj?.str("grade").orEmpty() }
            val section = enrollmentObj?.str("section").orEmpty().ifBlank { studentObj?.str("section").orEmpty() }
            val gradeSec = listOfNotNull(
                grade.takeIf { it.isNotBlank() }?.let { "Grade $it" },
                section.takeIf { it.isNotBlank() }?.let { "Sec $it" },
            ).joinToString(" · ").ifBlank { "Student Account" }
            val studentId = studentObj?.str("id")?.takeIf { it.isNotBlank() }
            val photoRev = studentObj?.str("profile_photo_id")?.takeIf { it.isNotBlank() }
                ?: studentObj?.str("photo_revision")?.takeIf { it.isNotBlank() }
                ?: studentObj?.str("photo_updated_at")
            DigitalStudentPassCard(
                container = container,
                studentId = studentId,
                studentName = fullName,
                studentCode = studentObj?.str("student_code").orEmpty(),
                photoRevision = photoRev,
                classLabel = gradeSec,
                schoolName = schoolName,
                todayStatus = todayAtt?.str("attendance_status").orEmpty().ifBlank { todayAtt?.str("status").orEmpty() }.ifBlank { "active" },
                movementStatus = todayAtt?.str("movement_status").orEmpty(),
                maskedCardNumber = maskCardUid(cardObj?.str("card_uid").orEmpty()),
                onTapPass = { nav.navigate("student") },
                onShowQr = { showQrPass = true },
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudentPortalActionCard(
                    title = "View my profile & learning",
                    subtitle = "Personal details, enrolled subjects, and attendance record",
                    icon = Icons.Rounded.Person,
                    highlight = true,
                    onClick = { nav.navigate("student") },
                )
                StudentPortalActionCard(
                    title = "My Homework & Diary",
                    subtitle = "Open assigned classwork, calendar dates, and files",
                    icon = Icons.AutoMirrored.Rounded.Assignment,
                    highlight = false,
                    onClick = { nav.navigate("homework") },
                )
                StudentPortalActionCard(
                    title = "Results, AI Analysis & Study Plan",
                    subtitle = "Report cards, AI recommendations, and your 7-day study checklist",
                    icon = Icons.Rounded.AutoStories,
                    highlight = false,
                    onClick = { nav.navigate("results") },
                )
            }
        }

        analytics?.let { an ->
            item {
                AcademicOverviewCard(
                    analytics = an,
                    onOpenResults = { nav.navigate("results") },
                )
            }
        }

        if (events.isNotEmpty()) {
            item {
                UpcomingEventsCard(
                    events = events,
                    onOpenCalendar = { nav.navigate("calendar") },
                )
            }
        }

        if (notices.isNotEmpty()) {
            item {
                NoticeboardCard(
                    notices = notices,
                    onViewAll = { nav.navigate("notifications") },
                )
            }
        }
    }
}

@Composable
private fun WelcomeHeroCard(
    firstName: String,
    schoolName: String,
    present: Int,
    totalStudents: Int,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
) {
    val brand = MaterialTheme.brand
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(brand.hero, brand.accentActive)))
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(color = brand.heroInk.copy(alpha = 0.1f), shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = schoolName.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = brand.heroInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text("Welcome back, $firstName", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = brand.heroInk)
                Text(
                    text = if (totalStudents > 0) "$present of $totalStudents students are checked in for today's session." else "Your campus operations, roll call, and notices are synced here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = brand.heroMuted,
                )
                Button(
                    onClick = onPrimaryClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brand.action, contentColor = brand.onAction),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(primaryLabel, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            CampusBuildingIllustration(inkColor = brand.heroInk, modifier = Modifier.size(84.dp))
        }
    }
}

@Composable
private fun CampusBuildingIllustration(inkColor: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseInk = inkColor.copy(alpha = 0.22f)
        val strongInk = inkColor.copy(alpha = 0.72f)
        drawRoundRect(color = baseInk, topLeft = Offset(w * 0.22f, h * 0.26f), size = Size(w * 0.56f, h * 0.68f), cornerRadius = CornerRadius(10f, 10f))
        drawRoundRect(color = baseInk, topLeft = Offset(w * 0.04f, h * 0.44f), size = Size(w * 0.2f, h * 0.50f), cornerRadius = CornerRadius(6f, 6f))
        drawRoundRect(color = baseInk, topLeft = Offset(w * 0.76f, h * 0.44f), size = Size(w * 0.2f, h * 0.50f), cornerRadius = CornerRadius(6f, 6f))
        drawLine(color = strongInk, start = Offset(w * 0.5f, h * 0.06f), end = Offset(w * 0.5f, h * 0.26f), strokeWidth = 3f)
        drawCircle(color = strongInk, radius = w * 0.055f, center = Offset(w * 0.5f, h * 0.43f))
        drawRoundRect(color = strongInk, topLeft = Offset(w * 0.41f, h * 0.64f), size = Size(w * 0.18f, h * 0.30f), cornerRadius = CornerRadius(8f, 8f))
    }
}

@Composable
private fun ConnectionHealthCard(
    deviceHealth: JsonObject?,
    canManageDevices: Boolean,
    onOpenDevices: () -> Unit,
) {
    val brand = MaterialTheme.brand
    val total = deviceHealth?.intVal("total") ?: 0
    val online = deviceHealth?.intVal("online") ?: 0
    val pending = deviceHealth?.intVal("pending") ?: 0

    val pulse = rememberInfiniteTransition(label = "radar").animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1900, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "radarRing",
    ).value

    Surface(
        color = brand.inverse,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().then(if (canManageDevices) Modifier.clickable(onClick = onOpenDevices) else Modifier),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (online > 0 || total == 0) brand.accent else brand.warningInk),
                    )
                    Text("CONNECTION & GATES", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, color = brand.accent, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = if (total == 0) "Manual classroom roll call" else "$online of $total gate readers online",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = brand.inverseInk,
                )
                Text(
                    text = when {
                        total == 0 -> "Teachers can take class attendance directly inside Vidyalayaa."
                        pending > 0 -> "$pending attendance logs awaiting device sync."
                        else -> "All campus gate terminals synced cleanly."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.inverseMuted,
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = size.minDimension / 2f
                    drawCircle(color = brand.accent.copy(alpha = (1f - pulse) * 0.45f), radius = maxRadius * pulse, center = center, style = Stroke(width = 2.dp.toPx()))
                    drawCircle(color = brand.inverseLine, radius = maxRadius * 0.72f, center = center, style = Stroke(width = 1.dp.toPx()))
                }
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(brand.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Sensors, contentDescription = null, tint = brand.accent, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminActionStrip(
    pendingCorrections: Int,
    canMarkAttendance: Boolean,
    canReviewCorrections: Boolean,
    canPostAnnouncement: Boolean,
    canOpenFees: Boolean,
    canIssueCard: Boolean,
    canInviteMember: Boolean,
    onMarkAttendance: () -> Unit,
    onReviewCorrections: () -> Unit,
    onPostAnnouncement: () -> Unit,
    onOpenFees: () -> Unit,
    onIssueCard: () -> Unit,
    onInviteMember: () -> Unit,
) {
    val brand = MaterialTheme.brand
    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("ADMIN QUICK ACTIONS", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold, color = brand.muted)
                if (pendingCorrections > 0 && canReviewCorrections) {
                    Surface(
                        color = brand.warningSoft,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable(onClick = onReviewCorrections),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = brand.warningInk, modifier = Modifier.size(13.dp))
                            Text(
                                "$pendingCorrections correction${if (pendingCorrections == 1) "" else "s"} pending",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = brand.warningInk,
                            )
                        }
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canMarkAttendance) QuickChip("Class Register", onClick = onMarkAttendance)
                if (canIssueCard) QuickChip("Issue NFC Card", onClick = onIssueCard)
                if (canOpenFees) QuickChip("Fee Desk", onClick = onOpenFees)
                if (canPostAnnouncement) QuickChip("Announcement", onClick = onPostAnnouncement)
                if (canReviewCorrections) QuickChip("Corrections", onClick = onReviewCorrections)
                if (canInviteMember) QuickChip("Invite Member", onClick = onInviteMember)
            }
        }
    }
}

@Composable
private fun FeeOverviewCard(
    summary: JsonObject,
    onOpenFees: () -> Unit,
) {
    val brand = MaterialTheme.brand
    val currency = summary.str("currency").takeIf { it.isNotBlank() } ?: "INR"
    val expected = summary.doubleVal("expected") ?: 0.0
    val collected = summary.doubleVal("collected") ?: 0.0
    val outstanding = summary.doubleVal("outstanding") ?: 0.0
    val overdue = summary.doubleVal("overdue") ?: 0.0
    val fraction = if (expected > 0.0) (collected / expected).toFloat().coerceIn(0f, 1f) else 0f

    SurfaceCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenFees) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(brand.accentSoft), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = brand.accentInk, modifier = Modifier.size(18.dp))
                    }
                    Column {
                        Text("Term Fee Collection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = brand.ink)
                        Text("Collected ${formatCurrency(collected, currency)} of ${formatCurrency(expected, currency)}", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                    }
                }
                if (overdue > 0.0) StatusBadge("overdue")
            }
            ProgressRow(
                label = "Collection rate",
                value = collected,
                max = expected.coerceAtLeast(1.0),
                valueLabel = "${(fraction * 100f).roundToInt()}%",
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Outstanding: ${formatCurrency(outstanding, currency)}", style = MaterialTheme.typography.labelMedium, color = brand.muted)
                Text("Open Fees ->", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = brand.accentInk)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherPortalSection(
    classes: List<JsonObject>,
    onOpenAttendance: () -> Unit,
    onOpenClassRollCall: (String) -> Unit,
    onOpenHomework: () -> Unit,
    onOpenSubjectTests: () -> Unit,
    onOpenOfficialResults: () -> Unit,
    onOpenIntelligence: () -> Unit,
    onOpenMaterials: () -> Unit,
) {
    val brand = MaterialTheme.brand
    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("TEACHER COCKPIT", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold, color = brand.accentInk)
                    Text("Your assigned classes & daily tools", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = brand.ink)
                }
                StatusBadge("${classes.size} classes")
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickChip("Assign Homework", onClick = onOpenHomework)
                QuickChip("Subject Tests", onClick = onOpenSubjectTests)
                QuickChip("Study Materials", onClick = onOpenMaterials)
                QuickChip("Official Results", onClick = onOpenOfficialResults)
                QuickChip("AI Performance", onClick = onOpenIntelligence)
            }

            if (classes.isNotEmpty()) {
                HorizontalDivider(color = brand.line)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    classes.forEach { cls ->
                        val classId = cls.str("id")
                        val grade = cls.str("grade")
                        val section = cls.str("section")
                        val isClassTeacher = cls.boolVal("is_class_teacher") == true
                        val subjects = cls.arrObjects("subjects")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(brand.surfaceMuted)
                                .border(1.dp, brand.line, RoundedCornerShape(12.dp))
                                .clickable(enabled = classId.isNotBlank()) {
                                    if (isClassTeacher) onOpenClassRollCall(classId) else onOpenAttendance()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Grade $grade · Section $section", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = brand.ink)
                                val subjectNames = subjects.mapNotNull { it.str("name").takeIf(String::isNotBlank) }.joinToString(", ")
                                Text(
                                    text = buildString {
                                        append(if (isClassTeacher) "Class teacher" else "Subject teacher")
                                        if (subjectNames.isNotBlank()) append(" · $subjectNames")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = if (isClassTeacher) "Take Roll Call ->" else "Subject only",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isClassTeacher) brand.accentInk else brand.muted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AcademicOverviewCard(
    analytics: JsonObject,
    onOpenResults: () -> Unit,
) {
    val academics = analytics.obj("academics")
    val academicRows = analytics.arrObjects("academics")
    val attRows = analytics.arrObjects("attendance")
    val avgPct = academics?.doubleVal("average_percentage")
        ?: academics?.doubleVal("averagePercentage")
        ?: academics?.doubleVal("avg_score")
        ?: academicRows.mapNotNull { it.doubleVal("percentage") }.takeIf { it.isNotEmpty() }?.average()
    val examCount = academics?.intVal("exam_count") ?: academics?.intVal("exams_published") ?: academicRows.size
    val topSubject = academics?.str("top_subject").orEmpty().ifBlank { academics?.str("subject_name").orEmpty() }
        .ifBlank { academicRows.maxByOrNull { it.doubleVal("percentage") ?: 0.0 }?.str("subject").orEmpty() }
    if (avgPct == null && examCount == 0 && topSubject.isBlank() && attRows.isEmpty()) return

    val brand = MaterialTheme.brand
    SurfaceCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenResults) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ACADEMIC PULSE", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, color = brand.muted, fontWeight = FontWeight.Bold)
                    Text(
                        text = avgPct?.let { "${it.roundToInt()}% average" } ?: "$examCount assessments",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.ink,
                    )
                    if (topSubject.isNotBlank()) {
                        Text("Top subject: $topSubject", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                    }
                }
                StatusBadge("Intelligence ->")
            }
            if (academicRows.isNotEmpty()) {
                HorizontalDivider(color = brand.line)
                academicRows.take(3).forEach { row ->
                    val subj = row.str("subject").ifBlank { row.str("grade") }
                    val pct = row.doubleVal("percentage")?.roundToInt()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${row.str("grade")} ${row.str("section")} · $subj".trim(), style = MaterialTheme.typography.bodySmall, color = brand.muted)
                        pct?.let { Text("$it%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = brand.ink) }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingEventsCard(
    events: List<JsonObject>,
    onOpenCalendar: () -> Unit,
) {
    val brand = MaterialTheme.brand
    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = brand.accentInk, modifier = Modifier.size(18.dp))
                    Text("Upcoming events", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = brand.ink)
                }
                Text("Calendar ->", style = MaterialTheme.typography.labelMedium, color = brand.accentInk, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onOpenCalendar))
            }
            events.take(4).forEachIndexed { idx, ev ->
                if (idx > 0) HorizontalDivider(color = brand.line)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ev.str("title").ifBlank { ev.str("name").ifBlank { "School event" } }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = brand.ink)
                        val desc = ev.str("start_date").ifBlank { ev.str("event_date").ifBlank { ev.str("starts_at").ifBlank { ev.str("on_date") } } }
                        if (desc.isNotBlank()) Text(desc.take(10), style = MaterialTheme.typography.bodySmall, color = brand.muted)
                    }
                    val cat = ev.str("kind").ifBlank { ev.str("category") }
                    if (cat.isNotBlank()) StatusBadge(cat)
                }
            }
        }
    }
}

@Composable
private fun NoticeboardCard(
    notices: List<JsonObject>,
    onViewAll: () -> Unit,
) {
    val brand = MaterialTheme.brand
    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = brand.ink, modifier = Modifier.size(18.dp))
                    Text("School noticeboard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = brand.ink)
                }
                Text("View all ->", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = brand.accentInk, modifier = Modifier.clickable(onClick = onViewAll))
            }

            if (notices.isEmpty()) {
                Text("No active notices published yet.", style = MaterialTheme.typography.bodyMedium, color = brand.muted)
            } else {
                notices.take(4).forEachIndexed { idx, notice ->
                    if (idx > 0) HorizontalDivider(color = brand.line)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val isInboxItem = notice["payload"] != null || notice.str("kind").isNotBlank()
                        val formatted = if (isInboxItem) formatNotificationContent(notice) else null
                        val titleText = formatted?.title ?: notice.str("title").ifBlank { "Announcement" }
                        val bodyText = formatted?.body ?: notice.str("body")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(titleText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = brand.ink, modifier = Modifier.weight(1f))
                            val audience = notice.str("audience").ifBlank { notice.str("kind").pretty() }
                            if (audience.isNotBlank()) StatusBadge(audience)
                        }
                        if (bodyText.isNotBlank()) Text(bodyText, style = MaterialTheme.typography.bodySmall, color = brand.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val published = notice.str("published_at").ifBlank { notice.str("created_at") }
                        if (published.isNotBlank()) Text(published.take(10), style = MaterialTheme.typography.labelSmall, color = brand.muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentArrivalsCard(
    container: AppContainer,
    recent: List<JsonObject>,
    onViewAll: () -> Unit,
) {
    val brand = MaterialTheme.brand
    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Today's attendance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = brand.ink)
                Text("Open roster ->", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = brand.accentInk, modifier = Modifier.clickable(onClick = onViewAll))
            }
            if (recent.isEmpty()) {
                Text("No student arrivals recorded yet today.", style = MaterialTheme.typography.bodyMedium, color = brand.muted)
            } else {
                recent.take(6).forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider(color = brand.line)
                    val first = row.str("first_name")
                    val last = row.str("last_name")
                    val fullName = "$first $last".trim().ifBlank { row.str("student_code").ifBlank { "Student" } }
                    val studentId = row.str("student_id").ifBlank { row.str("id") }
                    val photoRev = row.str("profile_photo_id").ifBlank { row.str("photo_revision") }.ifBlank { row.str("photo_updated_at") }.ifBlank { null }
                    val code = row.str("student_code")
                    val status = row.str("attendance_status").ifBlank { row.str("status").ifBlank { "pending" } }
                    val arrival = row.str("first_arrival_at")
                    val needsReview = row.boolVal("needs_review") == true

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PersonAvatar(container = container, kind = "student", personId = studentId, name = fullName, revision = photoRev, size = 36.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = brand.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val sub = listOfNotNull(
                                code.takeIf { it.isNotBlank() },
                                arrival.takeIf { it.length >= 16 }?.substring(11, 16) ?: arrival.takeIf { it.isNotBlank() },
                                if (needsReview) "Needs review" else null,
                            ).joinToString(" · ")
                            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = if (needsReview) brand.warningInk else brand.muted)
                        }
                        StatusBadge(status)
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitalStudentPassCard(
    container: AppContainer,
    studentId: String?,
    studentName: String,
    studentCode: String,
    photoRevision: String?,
    classLabel: String,
    schoolName: String,
    todayStatus: String,
    movementStatus: String,
    maskedCardNumber: String,
    onTapPass: () -> Unit,
    onShowQr: () -> Unit,
) {
    val brand = MaterialTheme.brand
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(brand.inverse, brand.inverseRaised)))
            .clickable(onClick = onTapPass)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Badge, contentDescription = null, tint = brand.accent, modifier = Modifier.size(18.dp))
                Text("DIGITAL STUDENT PASS", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.9.sp, fontWeight = FontWeight.Bold, color = brand.accent)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusBadge(todayStatus)
                IconButton(onClick = onShowQr, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = "Show QR pass", tint = brand.accent, modifier = Modifier.size(20.dp))
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PersonAvatar(container = container, kind = "student", personId = studentId, name = studentName, revision = photoRevision, size = 48.dp)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(studentName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = brand.inverseInk)
                Text(
                    text = listOfNotNull(classLabel.takeIf { it.isNotBlank() }, studentCode.takeIf { it.isNotBlank() }?.let { "ID $it" }).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = brand.inverseMuted,
                )
            }
        }

        HorizontalDivider(color = brand.inverseLine)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(schoolName, style = MaterialTheme.typography.labelMedium, color = brand.inverseMuted)
                if (maskedCardNumber.isNotBlank()) {
                    Text("Card $maskedCardNumber", style = MaterialTheme.typography.labelSmall, color = brand.inverseMuted.copy(alpha = 0.8f))
                }
            }
            if (movementStatus.isNotBlank()) {
                Surface(color = brand.accent.copy(alpha = 0.16f), shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = movementStatus.replace('_', ' ').uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = brand.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PassQrDialog(
    studentName: String,
    qrPayload: String,
    cardNumber: String,
    onDismiss: () -> Unit,
) {
    val bmp = remember(qrPayload) { generateQrBitmap(qrPayload, 420) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Digital Student Pass · $studentName") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (bmp != null) {
                    Surface(color = Color.White, shape = RoundedCornerShape(14.dp)) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "Student Pass QR", modifier = Modifier.padding(12.dp).size(190.dp))
                    }
                }
                if (cardNumber.isNotBlank()) {
                    Text("NFC UID ${maskCardUid(cardNumber)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.brand.muted)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun StudentPortalActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlight: Boolean,
    onClick: () -> Unit,
) {
    val brand = MaterialTheme.brand
    Surface(
        color = if (highlight) brand.accent else brand.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (highlight) brand.accentActive else brand.line),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (highlight) brand.onAccent.copy(alpha = 0.12f) else brand.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = if (highlight) brand.onAccent else brand.accentInk, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (highlight) brand.onAccent else brand.ink)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (highlight) brand.onAccent.copy(alpha = 0.78f) else brand.muted)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = if (highlight) brand.onAccent else brand.muted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun QuickChip(label: String, onClick: () -> Unit) {
    val brand = MaterialTheme.brand
    Surface(
        color = brand.surfaceMuted,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, brand.line),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = brand.ink, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.brand.muted)
    }
}

private fun maskCardUid(raw: String): String {
    val clean = raw.trim()
    if (clean.length <= 4) return clean
    return "•••• " + clean.takeLast(4)
}

private fun extractFirstName(me: Me): String {
    val raw = me.fullName.takeIf { it.isNotBlank() } ?: me.email.substringBefore('@')
    return raw.trim().substringBefore(' ').ifBlank { "there" }
}

private fun roleDisplayName(role: String): String = when (role.lowercase(Locale.US)) {
    "school_admin" -> "School Admin"
    "principal" -> "Principal"
    "teacher" -> "Teacher"
    "finance_staff" -> "Finance Staff"
    "parent" -> "Parent"
    "student" -> "Student"
    else -> role.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun formatCurrency(amount: Double, currency: String): String {
    return runCatching {
        val fmt = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        fmt.currency = java.util.Currency.getInstance(currency.uppercase(Locale.US))
        fmt.maximumFractionDigits = 0
        fmt.format(amount)
    }.getOrElse { "$currency ${amount.roundToInt()}" }
}

private fun JsonObject.str(key: String): String = (this[key] as? JsonPrimitive)?.contentOrNull ?: ""
private fun JsonObject.intVal(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull
private fun JsonObject.doubleVal(key: String): Double? = (this[key] as? JsonPrimitive)?.doubleOrNull
private fun JsonObject.boolVal(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
private fun JsonObject.arr(key: String): JsonArray = (this[key] as? JsonArray) ?: JsonArray(emptyList())
private fun JsonObject.arrObjects(key: String): List<JsonObject> = arr(key).mapNotNull { it as? JsonObject }
