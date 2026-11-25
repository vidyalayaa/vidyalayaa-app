package com.vidyalayaa.app.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.ui.components.BarChart
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.ProgressRow
import com.vidyalayaa.app.ui.components.StatTile
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.fees.FeesScreen
import com.vidyalayaa.app.ui.theme.brand
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var bundle by remember { mutableStateOf<HomeBundle?>(null) }

    LaunchedEffect(me.school, me.role, refreshKey) {
        loading = true
        error = null
        try {
            val loaded = coroutineScope {
                val dashJob = async { container.repo.dashboard() }
                val analyticsJob = async {
                    runCatching { container.repo.analyticsOverview() }.getOrNull()
                }
                val feesJob = async {
                    if (isPrincipalOrAdmin) {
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
                        runCatching { container.repo.corrections(mapOf("status" to "pending")) }
                            .map { it.arr("data").size }
                            .getOrDefault(0)
                    } else 0
                }
                val eventsJob = async {
                    runCatching { container.repo.calendarEvents(emptyMap()) }
                        .map { it.arrObjects("data") }
                        .getOrElse { emptyList() }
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
                    IconButton(onClick = { refreshKey++ }) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Refresh dashboard",
                            tint = MaterialTheme.brand.muted,
                        )
                    }
                },
            )
        }

        if (loading && bundle == null) {
            item { InlineLoading() }
            return@LazyColumn
        }

        if (error != null && bundle == null) {
            item {
                ErrorState(
                    error = error ?: "Unable to load dashboard.",
                    onRetry = { refreshKey++ },
                )
            }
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

        if (isPrincipalOrAdmin) {
            current.analytics?.let { analytics ->
                item {
                    AcademicOverviewCard(
                        analytics = analytics,
                        onOpenResults = { nav.navigate("results") },
                    )
                }
            }

            if (current.events.isNotEmpty()) {
                item {
                    UpcomingEventsCard(
                        events = current.events,
                        onOpenNotifications = { nav.navigate("notifications") },
                    )
                }
            }

            item {
                AdminActionStrip(
                    pendingCorrections = current.pendingCorrections,
                    onMarkAttendance = { nav.navigate("attendance") },
                    onReviewCorrections = { nav.navigate("corrections") },
                    onPostNotice = { nav.navigate("notifications") },
                    onOpenFees = { nav.navigate("fees") },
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
                    onOpenMarks = { nav.navigate("results") },
                    onOpenTimetable = { nav.navigate("timetable") },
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
                canManageDevices = isPrincipalOrAdmin,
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
                                Text(
                                    text = "Attendance overview",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.brand.ink,
                                )
                                Text(
                                    text = "Present vs enrolled over recent school days",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.brand.muted,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LegendDot("Present", MaterialTheme.brand.accentActive)
                                LegendDot("Total", MaterialTheme.brand.lineStrong)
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
                onViewAll = { nav.navigate("notifications") },
            )
        }

        item {
            RecentArrivalsCard(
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
    var refreshKey by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedChildId by remember { mutableStateOf<String?>(null) }
    var bundle by remember { mutableStateOf<ParentBundle?>(null) }

    LaunchedEffect(me.school, selectedChildId, refreshKey) {
        loading = true
        error = null
        try {
            val fam = container.repo.familyProfile()
            val children = fam.arrObjects("children")
            val activeId = selectedChildId?.takeIf { id -> children.any { it.str("id") == id } }
                ?: children.firstOrNull()?.str("id")
            if (activeId != selectedChildId) {
                selectedChildId = activeId
            }

            val loaded = coroutineScope {
                val ovJob = async {
                    if (activeId != null) runCatching { container.repo.studentOverview(activeId) }.getOrNull() else null
                }
                val anJob = async {
                    if (activeId != null) runCatching { container.repo.analyticsOverview(activeId) }.getOrNull() else null
                }
                val evJob = async {
                    runCatching { container.repo.calendarEvents(emptyMap()) }.map { it.arrObjects("data") }.getOrElse { emptyList() }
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

        val current = bundle ?: return@LazyColumn
        val children = current.children
        val activeChild = children.firstOrNull { it.str("id") == selectedChildId } ?: children.firstOrNull()
        val childId = activeChild?.str("id").orEmpty()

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
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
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
                                .clickable { selectedChildId = id }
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

        val ov = current.overview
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
            val todayStatus = todayAtt?.str("status").orEmpty().ifBlank { "not_marked" }
            val movement = todayAtt?.str("movement_status").orEmpty()

            DigitalStudentPassCard(
                studentName = studentName,
                studentCode = studentCode,
                classLabel = gradeSec,
                schoolName = schoolName,
                todayStatus = todayStatus,
                movementStatus = movement,
                cardNumber = cardObj?.str("card_uid").orEmpty(),
            )
        }

        item {
            val presentDays = summaryAtt?.intVal("present") ?: 0
            val totalDays = (summaryAtt?.intVal("total") ?: 0).coerceAtLeast(presentDays)
            val attPct = if (totalDays > 0) ((presentDays * 100f) / totalDays).roundToInt() else 0

            val outstanding = feeSummary?.doubleVal("outstanding") ?: 0.0
            val overdue = feeSummary?.doubleVal("overdue") ?: 0.0
            val expected = feeSummary?.doubleVal("expected") ?: 0.0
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
                            Text(
                                text = "30-DAY ATTENDANCE",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.brand.muted,
                                fontWeight = FontWeight.Bold,
                            )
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
                            Text(
                                text = "FEE STATEMENT",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.brand.muted,
                                fontWeight = FontWeight.Bold,
                            )
                            StatusBadge(
                                status = if (overdue > 0.0) "overdue" else if (outstanding <= 0.0) "paid" else "due",
                            )
                        }
                        Text(
                            text = formatCurrency(outstanding, currency),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (overdue > 0.0) MaterialTheme.brand.dangerInk else MaterialTheme.brand.ink,
                        )
                        Text(
                            text = "Outstanding balance of ${formatCurrency(expected, currency)} total",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.brand.muted,
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "STUDENT WORKSPACE",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.brand.muted,
                    fontWeight = FontWeight.Bold,
                )
                val shortcuts = listOf(
                    Triple("Attendance", Icons.Rounded.FactCheck, "parent-section/$childId/attendance"),
                    Triple("Homework", Icons.AutoMirrored.Rounded.Assignment, "parent-section/$childId/homework"),
                    Triple("Results & Marks", Icons.Rounded.AutoStories, "parent-section/$childId/results"),
                    Triple("Timetable", Icons.Rounded.Schedule, "parent-section/$childId/timetable"),
                    Triple("Fees & Receipts", Icons.Rounded.ReceiptLong, "parent-section/$childId/fees"),
                    Triple("Circulars", Icons.Rounded.Notifications, "notifications"),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.brand.accentSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(icon, contentDescription = null, tint = MaterialTheme.brand.accentInk, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.brand.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        current.analytics?.let { analytics ->
            item {
                AcademicOverviewCard(
                    analytics = analytics,
                    onOpenResults = { nav.navigate("parent-section/$childId/results") },
                )
            }
        }

        if (current.events.isNotEmpty()) {
            item {
                UpcomingEventsCard(
                    events = current.events,
                    onOpenNotifications = { nav.navigate("notifications") },
                )
            }
        }

        if (current.notices.isNotEmpty()) {
            item {
                NoticeboardCard(
                    notices = current.notices,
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

    LaunchedEffect(me.school, me.id, refreshKey) {
        loading = true
        error = null
        try {
            coroutineScope {
                val profJob = async { runCatching { container.repo.studentProfile() }.getOrNull() }
                val acadJob = async { runCatching { container.repo.studentAcademics() }.getOrNull() }
                val anJob = async { runCatching { container.repo.analyticsOverview() }.getOrNull() }
                val noJob = async {
                    runCatching { container.repo.notifications(emptyMap()) }.map { it.arrObjects("data") }.getOrElse { emptyList() }
                }
                val evJob = async {
                    runCatching { container.repo.calendarEvents(emptyMap()) }.map { it.arrObjects("data") }.getOrElse { emptyList() }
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
                subtitle = "Your classes, attendance pass, homework tasks, and exam marks.",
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

        val studentObj = profile?.obj("student") ?: profile?.obj("data") ?: profile
        val enrollmentObj = profile?.obj("enrollment") ?: academics?.obj("enrollment")
        val cardObj = profile?.obj("card")
        val todayAtt = profile?.obj("attendance")?.obj("today")

        item {
            val fullName = "${studentObj?.str("first_name").orEmpty()} ${studentObj?.str("last_name").orEmpty()}".trim()
                .ifBlank { me.fullName.ifBlank { firstName } }
            val grade = enrollmentObj?.str("grade").orEmpty().ifBlank { studentObj?.str("grade").orEmpty() }
            val section = enrollmentObj?.str("section").orEmpty().ifBlank { studentObj?.str("section").orEmpty() }
            val gradeSec = listOfNotNull(
                grade.takeIf { it.isNotBlank() }?.let { "Grade $it" },
                section.takeIf { it.isNotBlank() }?.let { "Sec $it" },
            ).joinToString(" · ").ifBlank { "Student Account" }
            DigitalStudentPassCard(
                studentName = fullName,
                studentCode = studentObj?.str("student_code").orEmpty(),
                classLabel = gradeSec,
                schoolName = schoolName,
                todayStatus = todayAtt?.str("status").orEmpty().ifBlank { "active" },
                movementStatus = todayAtt?.str("movement_status").orEmpty(),
                cardNumber = cardObj?.str("card_uid").orEmpty(),
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudentPortalActionCard(
                    title = "View my profile",
                    subtitle = "Personal details, ID card, and attendance summary",
                    icon = Icons.Rounded.Person,
                    highlight = true,
                    onClick = { nav.navigate("student") },
                )
                StudentPortalActionCard(
                    title = "My Homework & Tasks",
                    subtitle = "Open assigned classwork, due dates, and submissions",
                    icon = Icons.AutoMirrored.Rounded.Assignment,
                    highlight = false,
                    onClick = { nav.navigate("homework") },
                )
                StudentPortalActionCard(
                    title = "Recent Results & Marks",
                    subtitle = "Review published report cards and subject scores",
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
                    onOpenNotifications = { nav.navigate("notifications") },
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
            .background(
                Brush.linearGradient(listOf(brand.accent, brand.accentActive)),
            )
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = brand.onAccent.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = schoolName.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = brand.onAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "Welcome back, $firstName",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = brand.onAccent,
                )
                Text(
                    text = if (totalStudents > 0) {
                        "$present of $totalStudents students are checked in for today's session."
                    } else {
                        "Your campus operations, roll call, and notices are synced here."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = brand.onAccent.copy(alpha = 0.82f),
                )
                Button(
                    onClick = onPrimaryClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = brand.onAccent,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(primaryLabel, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            CampusBuildingIllustration(
                inkColor = brand.onAccent,
                modifier = Modifier.size(84.dp),
            )
        }
    }
}

@Composable
private fun CampusBuildingIllustration(
    inkColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseInk = inkColor.copy(alpha = 0.22f)
        val strongInk = inkColor.copy(alpha = 0.72f)

        drawRoundRect(
            color = baseInk,
            topLeft = Offset(w * 0.22f, h * 0.26f),
            size = Size(w * 0.56f, h * 0.68f),
            cornerRadius = CornerRadius(10f, 10f),
        )
        drawRoundRect(
            color = baseInk,
            topLeft = Offset(w * 0.04f, h * 0.44f),
            size = Size(w * 0.2f, h * 0.50f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = baseInk,
            topLeft = Offset(w * 0.76f, h * 0.44f),
            size = Size(w * 0.2f, h * 0.50f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawLine(
            color = strongInk,
            start = Offset(w * 0.5f, h * 0.06f),
            end = Offset(w * 0.5f, h * 0.26f),
            strokeWidth = 3f,
        )
        drawCircle(
            color = strongInk,
            radius = w * 0.055f,
            center = Offset(w * 0.5f, h * 0.43f),
        )
        drawRoundRect(
            color = strongInk,
            topLeft = Offset(w * 0.41f, h * 0.64f),
            size = Size(w * 0.18f, h * 0.30f),
            cornerRadius = CornerRadius(8f, 8f),
        )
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
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radarRing",
    ).value

    Surface(
        color = brand.inverse,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (canManageDevices) Modifier.clickable(onClick = onOpenDevices) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (online > 0 || total == 0) brand.accent else Color(0xFFF5B759)),
                    )
                    Text(
                        text = "CONNECTION & GATES",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.8.sp,
                        color = brand.accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = if (total == 0) "Manual classroom roll call" else "$online of $total gate readers online",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = brand.inverseInk,
                )
                Text(
                    text = if (total == 0) {
                        "Teachers can take class attendance directly inside Vidyalayaa."
                    } else if (pending > 0) {
                        "$pending attendance logs awaiting device sync."
                    } else {
                        "All campus gate terminals synced cleanly."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.inverseInk.copy(alpha = 0.72f),
                )
            }

            Spacer(Modifier.width(12.dp))

            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = size.minDimension / 2f
                    drawCircle(
                        color = brand.accent.copy(alpha = (1f - pulse) * 0.45f),
                        radius = maxRadius * pulse,
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawCircle(
                        color = brand.inverseInk.copy(alpha = 0.14f),
                        radius = maxRadius * 0.72f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(brand.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Sensors,
                        contentDescription = null,
                        tint = brand.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminActionStrip(
    pendingCorrections: Int,
    onMarkAttendance: () -> Unit,
    onReviewCorrections: () -> Unit,
    onPostNotice: () -> Unit,
    onOpenFees: () -> Unit,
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
                Text(
                    text = "ADMIN QUICK ACTIONS",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = brand.muted,
                )
                if (pendingCorrections > 0) {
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
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = brand.warningInk,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "$pendingCorrections correction${if (pendingCorrections == 1) "" else "s"} pending",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = brand.warningInk,
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickChip("Roll Call", onClick = onMarkAttendance)
                QuickChip("Fee Ledger", onClick = onOpenFees)
                QuickChip("Corrections", onClick = onReviewCorrections)
                QuickChip("Circulars", onClick = onPostNotice)
                QuickChip("Invite Staff", onClick = onInviteMember)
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

    SurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpenFees,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(brand.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = brand.accentInk,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Term Fee Collection",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.ink,
                        )
                        Text(
                            text = "Collected ${formatCurrency(collected, currency)} of ${formatCurrency(expected, currency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.muted,
                        )
                    }
                }
                if (overdue > 0.0) {
                    StatusBadge("overdue")
                }
            }

            ProgressRow(
                label = "Collection rate",
                value = collected,
                max = expected.coerceAtLeast(1.0),
                valueLabel = "${(fraction * 100f).roundToInt()}%",
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Outstanding: ${formatCurrency(outstanding, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = brand.muted,
                )
                Text(
                    text = "Open Fees ->",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = brand.accentInk,
                )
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
    onOpenMarks: () -> Unit,
    onOpenTimetable: () -> Unit,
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
                    Text(
                        text = "TEACHER COCKPIT",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold,
                        color = brand.accentInk,
                    )
                    Text(
                        text = "Your assigned classes & daily tools",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.ink,
                    )
                }
                StatusBadge("${classes.size} classes")
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickChip("Mark Roll Call", onClick = onOpenAttendance)
                QuickChip("Assign Homework", onClick = onOpenHomework)
                QuickChip("Enter Marks", onClick = onOpenMarks)
                QuickChip("Timetable", onClick = onOpenTimetable)
            }

            if (classes.isNotEmpty()) {
                HorizontalDivider(color = brand.line)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    classes.forEach { cls ->
                        val classId = cls.str("id")
                        val grade = cls.str("grade")
                        val section = cls.str("section")
                        val isClassTeacher = cls.boolVal("is_class_teacher") == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(brand.surfaceMuted)
                                .border(1.dp, brand.line, RoundedCornerShape(12.dp))
                                .clickable(enabled = classId.isNotBlank()) { onOpenClassRollCall(classId) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = "Grade $grade · Section $section",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = brand.ink,
                                )
                                Text(
                                    text = if (isClassTeacher) "Class teacher · Full roll-call access" else "Subject teacher · View roster",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.muted,
                                )
                            }
                            Text(
                                text = if (isClassTeacher) "Take Roll Call ->" else "Open ->",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = brand.accentInk,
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
    val academics = analytics.obj("academics") ?: return
    val avgPct = academics.doubleVal("average_percentage")
        ?: academics.doubleVal("averagePercentage")
        ?: academics.doubleVal("avg_score")
    val examCount = academics.intVal("exam_count") ?: academics.intVal("exams_published") ?: 0
    val topSubject = academics.str("top_subject").ifBlank { academics.str("subject_name") }
    if (avgPct == null && examCount == 0 && topSubject.isBlank()) return

    val brand = MaterialTheme.brand
    SurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpenResults,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "ACADEMIC PULSE",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    color = brand.muted,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = avgPct?.let { "${it.roundToInt()}% term average" } ?: "$examCount published assessments",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = brand.ink,
                )
                if (topSubject.isNotBlank()) {
                    Text(
                        text = "Leading subject: $topSubject",
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.muted,
                    )
                }
            }
            StatusBadge("Results ->")
        }
    }
}

@Composable
private fun UpcomingEventsCard(
    events: List<JsonObject>,
    onOpenNotifications: () -> Unit,
) {
    val brand = MaterialTheme.brand
    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = brand.accentInk, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Upcoming events",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.ink,
                    )
                }
                Text(
                    text = "Calendar",
                    style = MaterialTheme.typography.labelMedium,
                    color = brand.accentInk,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onOpenNotifications),
                )
            }
            events.take(3).forEachIndexed { idx, ev ->
                if (idx > 0) HorizontalDivider(color = brand.line)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ev.str("title").ifBlank { ev.str("name").ifBlank { "School event" } },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = brand.ink,
                        )
                        val desc = ev.str("event_date").ifBlank { ev.str("starts_at").ifBlank { ev.str("date") } }
                        if (desc.isNotBlank()) {
                            Text(
                                text = desc.take(10),
                                style = MaterialTheme.typography.bodySmall,
                                color = brand.muted,
                            )
                        }
                    }
                    val cat = ev.str("category").ifBlank { ev.str("event_type") }
                    if (cat.isNotBlank()) {
                        StatusBadge(cat)
                    }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = brand.ink, modifier = Modifier.size(18.dp))
                    Text(
                        text = "School noticeboard",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.ink,
                    )
                }
                Text(
                    text = "View all",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = brand.accentInk,
                    modifier = Modifier.clickable(onClick = onViewAll),
                )
            }

            if (notices.isEmpty()) {
                Text(
                    text = "No active notices published yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = brand.muted,
                )
            } else {
                notices.take(4).forEachIndexed { idx, notice ->
                    if (idx > 0) HorizontalDivider(color = brand.line)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = notice.str("title").ifBlank { "Announcement" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = brand.ink,
                                modifier = Modifier.weight(1f),
                            )
                            val audience = notice.str("audience")
                            if (audience.isNotBlank()) {
                                StatusBadge(audience)
                            }
                        }
                        val body = notice.str("body")
                        if (body.isNotBlank()) {
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodySmall,
                                color = brand.muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val published = notice.str("published_at").ifBlank { notice.str("created_at") }
                        if (published.isNotBlank()) {
                            Text(
                                text = published.take(10),
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.muted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentArrivalsCard(
    recent: List<JsonObject>,
    onViewAll: () -> Unit,
) {
    val brand = MaterialTheme.brand
    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Today's attendance",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = brand.ink,
                )
                Text(
                    text = "Open roster",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = brand.accentInk,
                    modifier = Modifier.clickable(onClick = onViewAll),
                )
            }

            if (recent.isEmpty()) {
                Text(
                    text = "No student arrivals recorded yet today.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = brand.muted,
                )
            } else {
                recent.take(6).forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider(color = brand.line)
                    val first = row.str("first_name")
                    val last = row.str("last_name")
                    val fullName = "$first $last".trim().ifBlank { row.str("student_code").ifBlank { "Student" } }
                    val code = row.str("student_code")
                    val status = row.str("attendance_status").ifBlank { row.str("status").ifBlank { "pending" } }
                    val arrival = row.str("first_arrival_at")
                    val needsReview = row.boolVal("needs_review") == true

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(brand.surfaceMuted)
                                .border(1.dp, brand.line, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = fullName.take(1).uppercase(Locale.US),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = brand.ink,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fullName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = brand.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = listOfNotNull(
                                code.takeIf { it.isNotBlank() },
                                arrival.takeIf { it.length >= 16 }?.substring(11, 16) ?: arrival.takeIf { it.isNotBlank() },
                                if (needsReview) "Needs review" else null,
                            ).joinToString(" · ")
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (needsReview) brand.warningInk else brand.muted,
                                )
                            }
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
    studentName: String,
    studentCode: String,
    classLabel: String,
    schoolName: String,
    todayStatus: String,
    movementStatus: String,
    cardNumber: String,
) {
    val brand = MaterialTheme.brand
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(listOf(brand.inverse, Color(0xFF111710))),
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Badge, contentDescription = null, tint = brand.accent, modifier = Modifier.size(18.dp))
                Text(
                    text = "DIGITAL STUDENT PASS",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.9.sp,
                    fontWeight = FontWeight.Bold,
                    color = brand.accent,
                )
            }
            StatusBadge(todayStatus)
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = studentName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = brand.inverseInk,
            )
            Text(
                text = listOfNotNull(
                    classLabel.takeIf { it.isNotBlank() },
                    studentCode.takeIf { it.isNotBlank() }?.let { "ID $it" },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = brand.inverseInk.copy(alpha = 0.78f),
            )
        }

        HorizontalDivider(color = brand.inverseInk.copy(alpha = 0.14f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = schoolName,
                    style = MaterialTheme.typography.labelMedium,
                    color = brand.inverseInk.copy(alpha = 0.76f),
                )
                if (cardNumber.isNotBlank()) {
                    Text(
                        text = "Card $cardNumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.inverseInk.copy(alpha = 0.56f),
                    )
                }
            }
            if (movementStatus.isNotBlank()) {
                Surface(
                    color = brand.accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp),
                ) {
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (highlight) brand.onAccent.copy(alpha = 0.12f) else brand.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (highlight) brand.onAccent else brand.accentInk,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (highlight) brand.onAccent else brand.ink,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (highlight) brand.onAccent.copy(alpha = 0.78f) else brand.muted,
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = if (highlight) brand.onAccent else brand.muted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun QuickChip(
    label: String,
    onClick: () -> Unit,
) {
    val brand = MaterialTheme.brand
    Surface(
        color = brand.surfaceMuted,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, brand.line),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = brand.ink,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.brand.muted,
        )
    }
}

private fun extractFirstName(me: Me): String {
    val raw = me.fullName.takeIf { it.isNotBlank() }
        ?: me.email.substringBefore('@')
    return raw.trim().substringBefore(' ').ifBlank { "there" }
}

private fun roleDisplayName(role: String): String = when (role.lowercase(Locale.US)) {
    "school_admin" -> "School Admin"
    "principal" -> "Principal"
    "teacher" -> "Teacher"
    "finance_staff" -> "Finance Staff"
    "parent" -> "Parent"
    "student" -> "Student"
    "staff" -> "Staff"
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

private fun JsonObject.str(key: String): String =
    (this[key] as? JsonPrimitive)?.contentOrNull ?: ""

private fun JsonObject.intVal(key: String): Int? =
    (this[key] as? JsonPrimitive)?.intOrNull

private fun JsonObject.doubleVal(key: String): Double? =
    (this[key] as? JsonPrimitive)?.doubleOrNull

private fun JsonObject.boolVal(key: String): Boolean? =
    (this[key] as? JsonPrimitive)?.booleanOrNull

private fun JsonObject.obj(key: String): JsonObject? =
    this[key] as? JsonObject

private fun JsonObject.arr(key: String): JsonArray =
    (this[key] as? JsonArray) ?: JsonArray(emptyList())

private fun JsonObject.arrObjects(key: String): List<JsonObject> =
    arr(key).mapNotNull { it as? JsonObject }
