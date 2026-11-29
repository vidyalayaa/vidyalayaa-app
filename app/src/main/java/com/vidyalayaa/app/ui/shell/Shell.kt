package com.vidyalayaa.app.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Domain
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.push.NotificationBus
import com.vidyalayaa.app.push.syncNotifications
import com.vidyalayaa.app.ui.academics.AcademicYearsScreen
import com.vidyalayaa.app.ui.academics.AcademicsScreen
import com.vidyalayaa.app.ui.academics.TeacherAssessmentsScreen
import com.vidyalayaa.app.ui.academics.TeacherRosterScreen
import com.vidyalayaa.app.ui.admin.AccountSettingsScreen
import com.vidyalayaa.app.ui.admin.AuditScreen
import com.vidyalayaa.app.ui.admin.CorrectionsScreen
import com.vidyalayaa.app.ui.admin.DevicesScreen
import com.vidyalayaa.app.ui.admin.InvitationsScreen
import com.vidyalayaa.app.ui.admin.MembersScreen
import com.vidyalayaa.app.ui.admin.ProfileScreen
import com.vidyalayaa.app.ui.admin.ReportsScreen
import com.vidyalayaa.app.ui.admin.SchoolExportsScreen
import com.vidyalayaa.app.ui.admin.SchoolInfoScreen
import com.vidyalayaa.app.ui.admin.SecurityScreen
import com.vidyalayaa.app.ui.admin.SettingsScreen
import com.vidyalayaa.app.ui.admin.SupportScreen
import com.vidyalayaa.app.ui.attendance.AttendanceCalendarScreen
import com.vidyalayaa.app.ui.attendance.AttendanceClassScreen
import com.vidyalayaa.app.ui.attendance.AttendanceHistoryScreen
import com.vidyalayaa.app.ui.attendance.AttendanceScreen
import com.vidyalayaa.app.ui.components.AskVidyalayaaDialog
import com.vidyalayaa.app.ui.components.BrandMark
import com.vidyalayaa.app.ui.components.PersonAvatar
import com.vidyalayaa.app.ui.components.ThemeToggleButton
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.fees.FeeStudentScreen
import com.vidyalayaa.app.ui.fees.FeesScreen
import com.vidyalayaa.app.ui.home.HomeScreen
import com.vidyalayaa.app.ui.home.ParentHomeScreen
import com.vidyalayaa.app.ui.home.StudentHomeScreen
import com.vidyalayaa.app.ui.homework.HomeworkScreen
import com.vidyalayaa.app.ui.homework.MaterialsScreen
import com.vidyalayaa.app.ui.notifications.NotificationsScreen
import com.vidyalayaa.app.ui.parent.ParentSectionScreen
import com.vidyalayaa.app.ui.platform.PlatformScreen
import com.vidyalayaa.app.ui.resources.ResourceDetailScreen
import com.vidyalayaa.app.ui.resources.ResourceListScreen
import com.vidyalayaa.app.ui.results.IntelligenceScreen
import com.vidyalayaa.app.ui.results.ResultStudentScreen
import com.vidyalayaa.app.ui.results.ResultsScreen
import com.vidyalayaa.app.ui.state.AppViewModel
import com.vidyalayaa.app.ui.student.StudentLearningScreen
import com.vidyalayaa.app.ui.students.StudentDirectoryScreen
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.ui.timetable.CalendarScreen
import com.vidyalayaa.app.ui.timetable.TimetableScreen
import com.vidyalayaa.app.util.formatDateTime
import com.vidyalayaa.app.util.initials
import com.vidyalayaa.app.util.roleLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.util.Locale

internal data class DrawerEntry(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val group: String,
    val badgeCount: Int = 0,
)

internal data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val opensDrawer: Boolean = false,
)

@Composable
fun SchoolShell(
    container: AppContainer,
    vm: AppViewModel,
    me: Me,
    offline: Boolean,
    pendingRoute: String? = null,
    onRouteConsumed: () -> Unit = {},
    forcePlatform: Boolean = false,
    onOpenExplore: () -> Unit = {},
) {
    if (me.isPlatformOnly || forcePlatform) {
        PlatformShell(
            container = container,
            vm = vm,
            me = me,
            offline = offline,
            pendingRoute = pendingRoute,
            onRouteConsumed = onRouteConsumed,
            onExitPlatform = if (!me.isPlatformOnly) ({ vm.setPlatformConsoleMode(false) }) else null,
            onOpenExplore = onOpenExplore,
        )
        return
    }

    val palette = MaterialTheme.brand
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route.orEmpty()

    var unreadCount by remember { mutableIntStateOf(0) }
    val notifTick by NotificationBus.updates.collectAsStateWithLifecycle()
    var activeSupportGrant by remember { mutableStateOf(false) }
    var pendingDeletion by remember { mutableStateOf<JsonObject?>(null) }
    var showDeletionDialog by remember { mutableStateOf(false) }
    var showAskDialog by remember { mutableStateOf(false) }
    var myPhoto by remember { mutableStateOf<JsonObject?>(null) }
    var orgCampuses by remember { mutableStateOf<List<JsonObject>>(emptyList()) }

    val role = me.role.orEmpty().lowercase(Locale.US)
    val isStaffPortal = role in listOf("school_admin", "principal", "teacher", "finance_staff")
    val isAdmin = role == "school_admin"

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    LaunchedEffect(me.id, me.school?.schoolId, currentRoute, notifTick) {
        if (me.school != null && me.can("notifications.read")) {
            runCatching { syncNotifications(container, me, allowSystemBanner = true) }
                .onSuccess { unreadCount = it }
        } else {
            unreadCount = 0
        }
    }

    LaunchedEffect(me.id, me.school?.schoolId, me.can("notifications.read")) {
        if (me.school != null && me.can("notifications.read")) {
            while (isActive) {
                delay(25_000L)
                runCatching { syncNotifications(container, me, allowSystemBanner = true) }
                    .onSuccess { unreadCount = it }
            }
        }
    }

    LaunchedEffect(me.id, me.school?.schoolId, isAdmin) {
        myPhoto = if (me.school != null && role != "parent") {
            container.repo.myPhotoReference()
        } else null
        orgCampuses = if (me.school != null && me.featureOn("multi_campus") && me.can("subscription.read")) {
            runCatching { container.repo.organizationCampuses().objects("data") }.getOrDefault(emptyList())
        } else emptyList()

        if (isAdmin && me.school != null) {
            pendingDeletion = runCatching {
                val res = container.repo.deletionApproval()
                val req = res.objects("requests").firstOrNull {
                    it.string("status") in listOf("PENDING", "PENDING_APPROVAL", "AWAITING_APPROVAL")
                } ?: res.takeIf { it.string("status") in listOf("PENDING", "PENDING_APPROVAL", "AWAITING_APPROVAL") }
                req
            }.getOrNull()
            activeSupportGrant = runCatching {
                container.repo.activeSupportAccess().objects("data").isNotEmpty()
            }.getOrDefault(false)
        } else {
            pendingDeletion = null
            activeSupportGrant = false
        }
    }

    LaunchedEffect(pendingRoute) {
        val target = normalizeRoute(pendingRoute) ?: return@LaunchedEffect
        nav.navigate(target) { launchSingleTop = true }
        onRouteConsumed()
    }

    IdleSessionWarning(
        idleExpiresAt = me.idleExpiresAt,
        onStaySignedIn = {
            vm.reportActivity()
            vm.refreshMe()
        },
        onSignOut = { vm.signOut() },
    )

    if (showAskDialog) {
        AskVidyalayaaDialog(
            container = container,
            me = me,
            nav = nav,
            onDismiss = { showAskDialog = false },
        )
    }

    val deletionObj = pendingDeletion
    if (showDeletionDialog && deletionObj != null) {
        SchoolDeletionApprovalDialog(
            container = container,
            request = deletionObj,
            onDismiss = { showDeletionDialog = false },
            onResolved = {
                showDeletionDialog = false
                pendingDeletion = null
                vm.refreshMe()
            },
        )
    }

    val drawerEntries = remember(me, unreadCount) { buildDrawerEntries(me, unreadCount) }
    val bottomTabs = remember(me) { buildBottomTabs(me) }

    fun navigateTo(route: String) {
        vm.reportActivity()
        nav.navigate(route) { launchSingleTop = true }
        if (!wide) {
            scope.launch { drawerState.close() }
        }
    }

    val drawerBody: @Composable () -> Unit = {
        SchoolDrawerContent(
            me = me,
            campuses = orgCampuses,
            currentRoute = currentRoute,
            entries = drawerEntries,
            wide = wide,
            onNavigate = ::navigateTo,
            onSwitchSchool = { vm.selectSchool(it) },
            onSwitchToPlatform = if (me.isSuperAdmin) ({
                scope.launch {
                    if (!wide) drawerState.close()
                    vm.setPlatformConsoleMode(true)
                }
            }) else null,
            onExplore = {
                scope.launch {
                    if (!wide) drawerState.close()
                    onOpenExplore()
                }
            },
            onSignOut = { vm.signOut() },
        )
    }

    val mainScaffold: @Composable () -> Unit = {
        Scaffold(
            containerColor = palette.canvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ShellTopBar(
                    container = container,
                    myPhoto = myPhoto,
                    title = me.school?.schoolName ?: "Vidyalayaa",
                    subtitle = role.roleLabel(),
                    showMenu = !wide,
                    offline = offline,
                    initials = me.fullName.initials(),
                    themeMode = themeMode,
                    unreadCount = unreadCount,
                    showSearch = me.can("students.read") || me.can("assignments.read"),
                    showAsk = isStaffPortal,
                    onMenu = { scope.launch { drawerState.open() } },
                    onSearch = {
                        when {
                            (role == "school_admin" || role == "principal") && me.can("students.read") -> navigateTo("directory")
                            role == "teacher" && me.can("classrooms.read") -> navigateTo("teacher/roster")
                            me.can("students.read") -> navigateTo("resource/students")
                            me.can("assignments.read") -> navigateTo("materials")
                            else -> showAskDialog = true
                        }
                    },
                    onAsk = { showAskDialog = true },
                    onThemeChange = { vm.setThemeMode(it) },
                    onNotifications = {
                        navigateTo(
                            if (me.can("notifications.read") || me.can("notifications.manage")) "notifications"
                            else "resource/announcements",
                        )
                    },
                    onProfile = { navigateTo(if (role == "student") "student/profile" else "profile") },
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = palette.surface,
                    contentColor = palette.ink,
                    tonalElevation = 0.dp,
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = !tab.opensDrawer && isTabSelected(tab.route, currentRoute)
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab.opensDrawer) {
                                    scope.launch { drawerState.open() }
                                } else {
                                    navigateTo(tab.route)
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(21.dp)) },
                            label = {
                                Text(
                                    tab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.ink,
                                selectedTextColor = palette.ink,
                                indicatorColor = palette.accent.copy(alpha = 0.42f),
                                unselectedIconColor = palette.muted,
                                unselectedTextColor = palette.muted,
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (offline) {
                    ShellBanner(
                        title = "Offline mode active",
                        message = "Showing saved campus data until your connection returns.",
                        bg = palette.warningSoft,
                        ink = palette.warningInk,
                    )
                }
                if (deletionObj != null) {
                    ShellBanner(
                        title = "School deletion approval pending",
                        message = deletionObj.string("reason")?.takeIf { it.isNotBlank() }
                            ?: "Platform operations requested final administrator confirmation.",
                        bg = palette.dangerSoft,
                        ink = palette.dangerInk,
                        actionLabel = "Review",
                        onAction = { showDeletionDialog = true },
                    )
                }
                if (activeSupportGrant) {
                    ShellBanner(
                        title = "Support access active",
                        message = "A Vidyalayaa engineer currently has time-limited support access.",
                        bg = palette.accentSoft,
                        ink = palette.accentInk,
                        actionLabel = "Manage",
                        onAction = { navigateTo("support") },
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AppNavHost(
                        container = container,
                        vm = vm,
                        me = me,
                        nav = nav,
                    )
                }
            }
        }
    }

    if (wide) {
        PermanentNavigationDrawer(
            drawerContent = {
                PermanentDrawerSheet(
                    modifier = Modifier.width(284.dp),
                    drawerContainerColor = palette.surface,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                ) {
                    drawerBody()
                }
            },
            content = mainScaffold,
        )
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.width(292.dp),
                    drawerContainerColor = palette.surface,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                ) {
                    drawerBody()
                }
            },
            content = mainScaffold,
        )
    }
}

@Composable
private fun ShellTopBar(
    container: AppContainer,
    myPhoto: JsonObject?,
    title: String,
    subtitle: String,
    showMenu: Boolean,
    offline: Boolean,
    initials: String,
    themeMode: String,
    unreadCount: Int,
    showSearch: Boolean,
    showAsk: Boolean,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    onAsk: () -> Unit,
    onThemeChange: (String) -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
) {
    val palette = MaterialTheme.brand
    Surface(
        color = palette.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showMenu) {
                    IconButton(onClick = onMenu) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Open menu", tint = palette.ink)
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (offline) "$subtitle • Offline" else subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (offline) palette.warningInk else palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showSearch) {
                    IconButton(onClick = onSearch, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search directory", tint = palette.ink)
                    }
                }
                if (showAsk) {
                    IconButton(onClick = onAsk, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Ask Vidyalayaa", tint = palette.accentInk)
                    }
                }
                ThemeToggleButton(themeMode = themeMode, onChangeTheme = onThemeChange)
                IconButton(onClick = onNotifications, modifier = Modifier.size(40.dp)) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(containerColor = palette.dangerInk, contentColor = Color.White) {
                                    Text(if (unreadCount > 99) "99+" else unreadCount.toString(), fontSize = 9.sp)
                                }
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = palette.ink)
                    }
                }
                Spacer(Modifier.width(2.dp))
                val pKind = myPhoto?.nonBlank("kind")
                val pId = myPhoto?.nonBlank("id")
                val pRev = myPhoto?.nonBlank("photo_id")
                if (!pKind.isNullOrBlank() && !pId.isNullOrBlank() && !pRev.isNullOrBlank()) {
                    Box(modifier = Modifier.clip(CircleShape).clickable(onClick = onProfile)) {
                        PersonAvatar(
                            container = container,
                            kind = pKind,
                            personId = pId,
                            name = title,
                            revision = pRev,
                            size = 36.dp,
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = palette.accent,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onProfile),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                initials,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.onAccent,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
            }
            HorizontalDivider(color = palette.line, thickness = 1.dp)
        }
    }
}

@Composable
private fun SchoolDrawerContent(
    me: Me,
    campuses: List<JsonObject>,
    currentRoute: String,
    entries: List<DrawerEntry>,
    wide: Boolean,
    onNavigate: (String) -> Unit,
    onSwitchSchool: (String) -> Unit,
    onSwitchToPlatform: (() -> Unit)?,
    onExplore: () -> Unit,
    onSignOut: () -> Unit,
) {
    val palette = MaterialTheme.brand
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        DrawerHeader(me = me, campuses = campuses, onSwitch = onSwitchSchool)
        if (onSwitchToPlatform != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.accentSoft,
                border = BorderStroke(1.dp, palette.accentInk.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .clickable(onClick = onSwitchToPlatform),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.SwapHoriz, null, tint = palette.accentInk, modifier = Modifier.size(18.dp))
                    Text(
                        "Switch to Platform Console",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentInk,
                    )
                }
            }
        }
        HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp))

        val grouped = entries.groupBy { it.group }
        grouped.forEach { (group, items) ->
            Text(
                text = group.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            )
            items.forEach { entry ->
                val selected = isTabSelected(entry.route, currentRoute)
                NavigationDrawerItem(
                    selected = selected,
                    onClick = { onNavigate(entry.route) },
                    icon = { Icon(entry.icon, null, modifier = Modifier.size(20.dp)) },
                    label = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(entry.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (entry.badgeCount > 0) {
                                Surface(shape = CircleShape, color = palette.dangerInk) {
                                    Text(
                                        entry.badgeCount.toString(),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = palette.accent.copy(alpha = 0.28f),
                        selectedIconColor = palette.ink,
                        selectedTextColor = palette.ink,
                        unselectedIconColor = palette.muted,
                        unselectedTextColor = palette.ink,
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp),
                )
            }
        }

        HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp))
        NavigationDrawerItem(
            selected = false,
            onClick = onExplore,
            icon = { Icon(Icons.Rounded.Explore, null, modifier = Modifier.size(20.dp)) },
            label = { Text("Explore Vidyalayaa") },
            colors = NavigationDrawerItemDefaults.colors(
                unselectedIconColor = palette.muted,
                unselectedTextColor = palette.ink,
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp),
        )
        NavigationDrawerItem(
            selected = false,
            onClick = onSignOut,
            icon = { Icon(Icons.AutoMirrored.Rounded.ExitToApp, null, tint = palette.dangerInk, modifier = Modifier.size(20.dp)) },
            label = { Text("Sign out", color = palette.dangerInk, fontWeight = FontWeight.Medium) },
            colors = NavigationDrawerItemDefaults.colors(
                unselectedIconColor = palette.dangerInk,
                unselectedTextColor = palette.dangerInk,
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp),
        )
        if (!wide) {
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DrawerHeader(
    me: Me,
    campuses: List<JsonObject> = emptyList(),
    onSwitch: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    var expanded by remember { mutableStateOf(false) }
    val switchableSchools = remember(me.memberships, campuses) {
        val seen = linkedMapOf<String, Triple<String, String, String>>()
        me.memberships.forEach { m ->
            seen[m.schoolId] = Triple(m.schoolId, m.schoolName, m.role)
        }
        campuses.forEach { c ->
            val sid = c.string("school_id").orEmpty()
            val sname = c.nonBlank("school_name") ?: sid
            val r = c.nonBlank("role") ?: "school_admin"
            if (sid.isNotBlank() && sid !in seen) {
                seen[sid] = Triple(sid, sname, r)
            }
        }
        seen.values.toList()
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BrandMark(size = 34.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "vidyalayaa.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.ink,
                )
                Text(
                    me.fullName.ifBlank { me.email },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.surfaceMuted,
            border = BorderStroke(1.dp, palette.line),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = switchableSchools.size > 1) { expanded = true },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        me.school?.schoolName ?: "Platform Console",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        me.role.orEmpty().ifBlank { me.platformRole.orEmpty() }.roleLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentInk,
                    )
                }
                if (switchableSchools.size > 1) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Switch school", tint = palette.muted)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                switchableSchools.forEach { (sid, sname, r) ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(sname, fontWeight = FontWeight.SemiBold)
                                Text(r.roleLabel(), style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                        },
                        onClick = {
                            expanded = false
                            if (sid != me.school?.schoolId) onSwitch(sid)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShellBanner(
    title: String,
    message: String,
    bg: Color,
    ink: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(color = bg, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.WarningAmber, null, tint = ink, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ink)
                Text(message, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.9f), maxLines = 2)
            }
            if (actionLabel != null && onAction != null) {
                OutlinedButton(
                    onClick = onAction,
                    border = BorderStroke(1.dp, ink.copy(alpha = 0.45f)),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelMedium, color = ink)
                }
            }
        }
    }
}

@Composable
private fun SchoolDeletionApprovalDialog(
    container: AppContainer,
    request: JsonObject,
    onDismiss: () -> Unit,
    onResolved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val jobId = request.string("id").orEmpty()
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit(approve: Boolean) {
        scope.launch {
            busy = true
            error = null
            try {
                if (approve) {
                    val factor = container.auth.loadFactors().firstOrNull { it.verified }
                        ?: error("Verify with an authenticator app first to approve permanent school deletion.")
                    val challenge = container.auth.challengeMfa(factor.id)
                    container.auth.verifyMfa(factor.id, challenge, code)
                }
                container.repo.respondDeletionApproval(
                    jobId,
                    buildJsonObject { put("decision", if (approve) "APPROVE" else "DECLINE") },
                )
                onResolved()
            } catch (t: Throwable) {
                error = t.friendlyMessage()
            } finally {
                busy = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Confirm school deletion request", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Platform administration initiated offboarding/deletion for this school. Approving starts permanent data purging after the cooling-off window; declining cancels the request.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
                request.string("reason")?.takeIf { it.isNotBlank() }?.let { reason ->
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.surfaceMuted) {
                        Text(reason, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.filter(Char::isDigit).take(6); error = null },
                    label = { Text("6-digit authenticator code (required to approve)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = palette.dangerInk)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { submit(true) },
                enabled = !busy && code.length == 6 && jobId.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.dangerInk, contentColor = Color.White),
            ) {
                Text(if (busy) "Working…" else "Approve deletion")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onDismiss, enabled = !busy) { Text("Close") }
                OutlinedButton(onClick = { submit(false) }, enabled = !busy && jobId.isNotBlank()) {
                    Text("Decline", color = palette.ink)
                }
            }
        },
    )
}

@Composable
private fun IdleSessionWarning(
    idleExpiresAt: String?,
    onStaySignedIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val deadlineMs = remember(idleExpiresAt) {
        idleExpiresAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
    }
    var remainingSec by remember(deadlineMs) { mutableIntStateOf(Int.MAX_VALUE) }

    LaunchedEffect(deadlineMs) {
        if (deadlineMs == null) {
            remainingSec = Int.MAX_VALUE
            return@LaunchedEffect
        }
        while (true) {
            val left = ((deadlineMs - System.currentTimeMillis()) / 1000L).toInt()
            remainingSec = left
            if (left <= 0) {
                onSignOut()
                break
            }
            delay(1000L)
        }
    }

    if (deadlineMs != null && remainingSec in 1..60) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Session timing out", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "For your account security, this session will sign out automatically in ${remainingSec}s unless you choose to stay signed in.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                )
            },
            confirmButton = {
                Button(
                    onClick = onStaySignedIn,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                    Text("Stay signed in", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onSignOut) { Text("Sign out now", color = palette.dangerInk) }
            },
        )
    }
}

@Composable
private fun AppNavHost(
    container: AppContainer,
    vm: AppViewModel,
    me: Me,
    nav: NavHostController,
) {
    NavHost(navController = nav, startDestination = "home") {
        composable("home") { HomeScreen(container, me, nav) }
        composable("parent") { ParentHomeScreen(container, me, nav) }
        composable("student") { StudentLearningScreen(container, me, nav, initialTab = "learning") }
        composable("student/learning") { StudentLearningScreen(container, me, nav, initialTab = "learning") }
        composable("student/academics") { StudentLearningScreen(container, me, nav, initialTab = "learning") }
        composable("student/profile") { StudentLearningScreen(container, me, nav, initialTab = "profile") }
        composable("student/results") { ResultsScreen(container, me, nav) }
        composable("student-home") { StudentHomeScreen(container, me, nav) }

        composable("directory") { StudentDirectoryScreen(container, me, nav) }
        composable("academics") { AcademicsScreen(container, me, nav) }
        composable("academic-years") { AcademicYearsScreen(container, me, nav) }
        composable("teacher/roster") { TeacherRosterScreen(container, me, nav) }
        composable(
            route = "teacher/assessments/{kind}",
            arguments = listOf(navArgument("kind") { type = NavType.StringType }),
        ) { entry ->
            val kind = entry.arguments?.getString("kind").orEmpty().ifBlank { "SUBJECT_TEST" }
            TeacherAssessmentsScreen(container, me, kind, nav)
        }
        composable("subject-tests") { TeacherAssessmentsScreen(container, me, "SUBJECT_TEST", nav) }
        composable("official-results") {
            if (me.role.equals("teacher", ignoreCase = true)) {
                TeacherAssessmentsScreen(container, me, "OFFICIAL", nav)
            } else {
                ResultsScreen(container, me, nav)
            }
        }

        composable("attendance") { AttendanceScreen(container, me, nav) }
        composable("attendance-calendar") { AttendanceCalendarScreen(container, me, nav) }
        composable("attendance-history") { AttendanceHistoryScreen(container, me, nav) }
        composable(
            route = "attendance/class/{classId}",
            arguments = listOf(navArgument("classId") { type = NavType.StringType }),
        ) { entry ->
            AttendanceClassScreen(container, me, entry.arguments?.getString("classId").orEmpty(), nav)
        }

        composable("calendar") { CalendarScreen(container, me, nav) }
        composable("timetable") { TimetableScreen(container, me, nav) }
        composable("homework") { HomeworkScreen(container, me, nav) }
        composable("materials") { MaterialsScreen(container, me, nav) }
        composable("results") { ResultsScreen(container, me, nav) }
        composable(
            route = "result-student/{examId}/{studentId}",
            arguments = listOf(
                navArgument("examId") { type = NavType.StringType },
                navArgument("studentId") { type = NavType.StringType },
            ),
        ) { entry ->
            ResultStudentScreen(
                container = container,
                me = me,
                examId = entry.arguments?.getString("examId").orEmpty(),
                studentId = entry.arguments?.getString("studentId").orEmpty(),
                nav = nav,
            )
        }
        composable("intelligence") { IntelligenceScreen(container, me, nav) }
        composable("fees") { FeesScreen(container, me, nav) }
        composable(
            route = "fee-student/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entry ->
            FeeStudentScreen(container, me, entry.arguments?.getString("id").orEmpty(), nav)
        }
        composable("notifications") { NotificationsScreen(container, me, nav) }

        composable(
            route = "parent-section/{childId}/{section}",
            arguments = listOf(
                navArgument("childId") { type = NavType.StringType },
                navArgument("section") { type = NavType.StringType },
            ),
        ) { entry ->
            ParentSectionScreen(
                container = container,
                me = me,
                childId = entry.arguments?.getString("childId").orEmpty(),
                section = entry.arguments?.getString("section").orEmpty(),
                nav = nav,
            )
        }

        composable(
            route = "resource/{resource}",
            arguments = listOf(navArgument("resource") { type = NavType.StringType }),
        ) { entry ->
            ResourceListScreen(container, me, entry.arguments?.getString("resource").orEmpty(), nav)
        }
        composable(
            route = "resource/{resource}/{id}",
            arguments = listOf(
                navArgument("resource") { type = NavType.StringType },
                navArgument("id") { type = NavType.StringType },
            ),
        ) { entry ->
            ResourceDetailScreen(
                container = container,
                me = me,
                resource = entry.arguments?.getString("resource").orEmpty(),
                id = entry.arguments?.getString("id").orEmpty(),
                nav = nav,
            )
        }

        composable("members") { MembersScreen(container, me, nav) }
        composable("invitations") { InvitationsScreen(container, me, nav) }
        composable("corrections") { CorrectionsScreen(container, me, nav) }
        composable("devices") { DevicesScreen(container, me, nav) }
        composable("reports") { ReportsScreen(container, me, nav) }
        composable("audit") { AuditScreen(container, me, nav) }
        composable("school-info") { SchoolInfoScreen(container, me, nav) }
        composable("support") { SupportScreen(container, me, nav) }
        composable("exports") { SchoolExportsScreen(container, me, nav) }
        composable("profile") { ProfileScreen(container, vm, me, nav) }
        composable("account") { AccountSettingsScreen(container, vm, me, nav) }
        composable("settings") { SettingsScreen(container, vm, me, nav) }
        composable("security") { SecurityScreen(container, me, nav) }
        composable(
            route = "platform/{section}",
            arguments = listOf(navArgument("section") { type = NavType.StringType }),
        ) { entry ->
            PlatformScreen(container, me, entry.arguments?.getString("section").orEmpty(), nav)
        }
    }
}

@Composable
private fun PlatformShell(
    container: AppContainer,
    vm: AppViewModel,
    me: Me,
    offline: Boolean,
    pendingRoute: String? = null,
    onRouteConsumed: () -> Unit = {},
    onExitPlatform: (() -> Unit)? = null,
    onOpenExplore: () -> Unit = {},
) {
    val palette = MaterialTheme.brand
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route.orEmpty()
    val activeSection = if (currentRoute == "platform/{section}") {
        backStack?.arguments?.getString("section").orEmpty().ifBlank { "health" }
    } else {
        currentRoute
    }

    if (onExitPlatform != null) {
        BackHandler(enabled = !drawerState.isOpen && nav.previousBackStackEntry == null) {
            onExitPlatform()
        }
    }
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    LaunchedEffect(pendingRoute) {
        val target = normalizeRoute(pendingRoute) ?: return@LaunchedEffect
        val dest = if (target.startsWith("platform/") || target in setOf("account", "security", "settings", "profile")) {
            target
        } else {
            "platform/health"
        }
        nav.navigate(dest) { launchSingleTop = true }
        onRouteConsumed()
    }

    IdleSessionWarning(
        idleExpiresAt = me.idleExpiresAt,
        onStaySignedIn = {
            vm.reportActivity()
            vm.refreshMe()
        },
        onSignOut = { vm.signOut() },
    )

    val sections = remember {
        listOf(
            DrawerEntry("platform/health", "Platform Overview", Icons.Rounded.HealthAndSafety, "Operations"),
            DrawerEntry("platform/schools", "Schools", Icons.Rounded.School, "Tenants"),
            DrawerEntry("platform/organizations", "Organizations", Icons.Rounded.Business, "Tenants"),
            DrawerEntry("platform/plans", "Subscription Plans", Icons.Rounded.ReceiptLong, "Tenants"),
            DrawerEntry("platform/usage", "Tenant Usage", Icons.Rounded.BarChart, "Operations"),
            DrawerEntry("platform/devices", "Provisioned Devices", Icons.Rounded.Sensors, "Hardware"),
            DrawerEntry("platform/firmware", "Firmware Releases", Icons.Rounded.SystemUpdateAlt, "Hardware"),
            DrawerEntry("platform/notifications", "Platform Broadcasts", Icons.Rounded.Notifications, "Operations"),
            DrawerEntry("platform/support-requests", "Support Tickets", Icons.Rounded.SupportAgent, "Support"),
            DrawerEntry("platform/support-grants", "Support Grants", Icons.Rounded.VerifiedUser, "Support"),
            DrawerEntry("platform/offboarding", "School Offboarding", Icons.Rounded.DeleteForever, "Governance"),
            DrawerEntry("platform/audit", "Platform Audit Log", Icons.Rounded.Policy, "Governance"),
            DrawerEntry("account", "Account Settings", Icons.Rounded.ManageAccounts, "Account"),
            DrawerEntry("security", "Security & 2FA", Icons.Rounded.Security, "Account"),
            DrawerEntry("settings", "App Preferences", Icons.Rounded.Settings, "Account"),
        )
    }

    fun navigateTo(route: String) {
        vm.reportActivity()
        nav.navigate(route) { launchSingleTop = true }
        if (!wide) scope.launch { drawerState.close() }
    }

    val drawerContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BrandMark(size = 34.dp)
                    Column {
                        Text("vidyalayaa.", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = palette.ink)
                        Text("Platform Operations", style = MaterialTheme.typography.labelSmall, color = palette.accentInk, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(me.fullName.ifBlank { me.email }, style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
            if (onExitPlatform != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accentInk.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .clickable {
                            scope.launch {
                                if (!wide) drawerState.close()
                                onExitPlatform()
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, null, tint = palette.accentInk, modifier = Modifier.size(18.dp))
                        Text(
                            "Switch to school workspace",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentInk,
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp))
            sections.groupBy { it.group }.forEach { (group, entries) ->
                Text(
                    group.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
                entries.forEach { entry ->
                    val selected = currentRoute == entry.route ||
                        (entry.route.startsWith("platform/") && activeSection == entry.route.removePrefix("platform/"))
                    NavigationDrawerItem(
                        selected = selected,
                        onClick = { navigateTo(entry.route) },
                        icon = { Icon(entry.icon, null, modifier = Modifier.size(20.dp)) },
                        label = { Text(entry.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = palette.accent.copy(alpha = 0.28f),
                            selectedIconColor = palette.ink,
                            selectedTextColor = palette.ink,
                            unselectedIconColor = palette.muted,
                            unselectedTextColor = palette.ink,
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp),
                    )
                }
            }
            HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 8.dp))
            NavigationDrawerItem(
                selected = false,
                onClick = onOpenExplore,
                icon = { Icon(Icons.Rounded.Explore, null, modifier = Modifier.size(20.dp)) },
                label = { Text("Explore Vidyalayaa") },
                colors = NavigationDrawerItemDefaults.colors(unselectedIconColor = palette.muted, unselectedTextColor = palette.ink),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp),
            )
            NavigationDrawerItem(
                selected = false,
                onClick = { vm.signOut() },
                icon = { Icon(Icons.AutoMirrored.Rounded.ExitToApp, null, tint = palette.dangerInk, modifier = Modifier.size(20.dp)) },
                label = { Text("Sign out", color = palette.dangerInk, fontWeight = FontWeight.Medium) },
                colors = NavigationDrawerItemDefaults.colors(unselectedIconColor = palette.dangerInk, unselectedTextColor = palette.dangerInk),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    val platformScaffold: @Composable () -> Unit = {
        Scaffold(
            containerColor = palette.canvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                ShellTopBar(
                    container = container,
                    myPhoto = null,
                    title = "Platform Console",
                    subtitle = if (me.school != null) "Super Admin • ${me.school.schoolName}" else "Super Admin",
                    showMenu = !wide,
                    offline = offline,
                    initials = me.fullName.initials(),
                    themeMode = themeMode,
                    unreadCount = 0,
                    showSearch = false,
                    showAsk = false,
                    onMenu = { scope.launch { drawerState.open() } },
                    onSearch = {},
                    onAsk = {},
                    onThemeChange = { vm.setThemeMode(it) },
                    onNotifications = { navigateTo("platform/notifications") },
                    onProfile = { navigateTo("account") },
                )
            },
            bottomBar = {
                NavigationBar(containerColor = palette.surface, contentColor = palette.ink, tonalElevation = 0.dp) {
                    val tabs = listOf(
                        BottomTab("platform/health", "Overview", Icons.Rounded.HealthAndSafety),
                        BottomTab("platform/schools", "Schools", Icons.Rounded.School),
                        BottomTab("platform/devices", "Devices", Icons.Rounded.Sensors),
                        BottomTab("platform/support-requests", "Support", Icons.Rounded.SupportAgent),
                        BottomTab("_drawer", "More", Icons.Rounded.MoreHoriz, opensDrawer = true),
                    )
                    tabs.forEach { tab ->
                        val selected = !tab.opensDrawer && (
                            currentRoute == tab.route ||
                                (tab.route.startsWith("platform/") && activeSection == tab.route.removePrefix("platform/"))
                            )
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab.opensDrawer) scope.launch { drawerState.open() }
                                else navigateTo(tab.route)
                            },
                            icon = { Icon(tab.icon, tab.label, modifier = Modifier.size(21.dp)) },
                            label = { Text(tab.label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.ink,
                                selectedTextColor = palette.ink,
                                indicatorColor = palette.accent.copy(alpha = 0.42f),
                                unselectedIconColor = palette.muted,
                                unselectedTextColor = palette.muted,
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (offline) {
                    ShellBanner(
                        title = "Offline mode active",
                        message = "Some platform actions require live connectivity.",
                        bg = palette.warningSoft,
                        ink = palette.warningInk,
                    )
                }
                NavHost(navController = nav, startDestination = "platform/health", modifier = Modifier.weight(1f)) {
                    composable(
                        route = "platform/{section}",
                        arguments = listOf(navArgument("section") { type = NavType.StringType }),
                    ) { entry ->
                        PlatformScreen(container, me, entry.arguments?.getString("section").orEmpty().ifBlank { "health" }, nav)
                    }
                    composable("profile") { ProfileScreen(container, vm, me, nav) }
                    composable("account") { AccountSettingsScreen(container, vm, me, nav) }
                    composable("security") { SecurityScreen(container, me, nav) }
                    composable("settings") { SettingsScreen(container, vm, me, nav) }
                }
            }
        }
    }

    if (wide) {
        PermanentNavigationDrawer(
            drawerContent = {
                PermanentDrawerSheet(
                    modifier = Modifier.width(284.dp),
                    drawerContainerColor = palette.surface,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                ) { drawerContent() }
            },
            content = platformScaffold,
        )
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.width(292.dp),
                    drawerContainerColor = palette.surface,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                ) { drawerContent() }
            },
            content = platformScaffold,
        )
    }
}

internal fun buildBottomTabs(me: Me): List<BottomTab> {
    val role = me.role.orEmpty().lowercase(Locale.US)
    if (role == "student") {
        val tabs = mutableListOf(BottomTab("home", "Overview", Icons.Rounded.Home))
        tabs += BottomTab("student/learning", "Learning", Icons.Rounded.AutoStories)
        if (me.can("assignments.read")) tabs += BottomTab("homework", "Homework", Icons.AutoMirrored.Rounded.Assignment)
        if (me.can("marks.read")) tabs += BottomTab("results", "Results", Icons.AutoMirrored.Rounded.FactCheck)
        tabs += BottomTab("_drawer", "More", Icons.Rounded.MoreHoriz, opensDrawer = true)
        return tabs.take(5)
    }
    if (role == "parent") {
        val tabs = mutableListOf(BottomTab("home", "Overview", Icons.Rounded.Home))
        if (me.can("calendar.read")) tabs += BottomTab("calendar", "Calendar", Icons.Rounded.CalendarMonth)
        if (me.can("notifications.read")) tabs += BottomTab("notifications", "Alerts", Icons.Rounded.Notifications)
        tabs += BottomTab("settings", "Settings", Icons.Rounded.Settings)
        tabs += BottomTab("_drawer", "More", Icons.Rounded.MoreHoriz, opensDrawer = true)
        return tabs.take(5)
    }
    val tabs = mutableListOf(BottomTab("home", "Overview", Icons.Rounded.Home))
    when (role) {
        "finance_staff" -> {
            if (me.can("fees.read")) tabs += BottomTab("fees", "Fees", Icons.Rounded.AccountBalanceWallet)
            if (me.can("notifications.read")) tabs += BottomTab("notifications", "Alerts", Icons.Rounded.Notifications)
            if (me.can("reports.export")) tabs += BottomTab("reports", "Reports", Icons.Rounded.Assessment)
        }
        else -> {
            if (me.can("attendance.read")) {
                tabs += BottomTab("attendance", "Attendance", Icons.Rounded.Schedule)
            }
            when {
                me.isLeadership && me.can("students.read") -> tabs += BottomTab("directory", "Students", Icons.Rounded.School)
                role == "teacher" && me.can("classrooms.read") ->
                    tabs += BottomTab("teacher/roster", "Classes", Icons.Rounded.Class)
                me.can("marks.read") ->
                    tabs += BottomTab("results", "Results", Icons.AutoMirrored.Rounded.FactCheck)
            }
            when {
                role == "teacher" && me.can("assignments.read") ->
                    tabs += BottomTab("homework", "Homework", Icons.AutoMirrored.Rounded.Assignment)
                me.can("fees.read") ->
                    tabs += BottomTab("fees", "Fees", Icons.Rounded.AccountBalanceWallet)
                me.can("marks.read") && role != "teacher" && tabs.none { it.route == "results" } ->
                    tabs += BottomTab("results", "Results", Icons.AutoMirrored.Rounded.FactCheck)
                me.can("marks.read") && role == "teacher" ->
                    tabs += BottomTab("teacher/assessments/SUBJECT_TEST", "Marks", Icons.AutoMirrored.Rounded.FactCheck)
                me.can("notifications.read") ->
                    tabs += BottomTab("notifications", "Alerts", Icons.Rounded.Notifications)
            }
        }
    }
    tabs += BottomTab("_drawer", "More", Icons.Rounded.MoreHoriz, opensDrawer = true)
    return tabs.distinctBy { it.route }.take(5)
}

internal fun buildDrawerEntries(me: Me, unreadCount: Int): List<DrawerEntry> {
    val role = me.role.orEmpty().lowercase(Locale.US)
    val list = mutableListOf<DrawerEntry>()

    list += DrawerEntry("home", "Overview", Icons.Rounded.Home, "Core")

    if (role == "student") {
        list += DrawerEntry("student/learning", "Learning & Subjects", Icons.Rounded.AutoStories, "Learning")
        if (me.can("assignments.read")) list += DrawerEntry("homework", "Homework Diary", Icons.AutoMirrored.Rounded.Assignment, "Learning")
        if (me.can("assignments.read")) list += DrawerEntry("materials", "Study Materials", Icons.Rounded.CloudDownload, "Learning")
        if (me.can("timetable.read") && me.featureOn("timetable")) list += DrawerEntry("timetable", "Timetable", Icons.Rounded.Schedule, "Schedule")
        if (me.can("calendar.read")) list += DrawerEntry("calendar", "Academic Calendar", Icons.Rounded.CalendarMonth, "Schedule")
        if (me.can("marks.read")) list += DrawerEntry("results", "Examinations & Results", Icons.AutoMirrored.Rounded.FactCheck, "Learning")
        if (me.can("attendance.read")) {
            list += DrawerEntry("attendance-calendar", "My Attendance Calendar", Icons.Rounded.EditCalendar, "Attendance")
        }
        if (me.can("fees.read")) list += DrawerEntry("fees", "Fees & Receipts", Icons.Rounded.AccountBalanceWallet, "Finance")
        if (me.can("notifications.read")) list += DrawerEntry("notifications", "Notifications", Icons.Rounded.Notifications, "Updates", badgeCount = unreadCount)
        if (me.can("announcements.read")) list += DrawerEntry("resource/announcements", "Announcements", Icons.Rounded.Campaign, "Updates")
        list += DrawerEntry("student/profile", "Student Profile", Icons.Rounded.Person, "Account")
    } else if (role == "parent") {
        if (me.can("calendar.read")) list += DrawerEntry("calendar", "Academic Calendar", Icons.Rounded.CalendarMonth, "Campus")
        if (me.can("notifications.read")) list += DrawerEntry("notifications", "Notifications", Icons.Rounded.Notifications, "Campus", badgeCount = unreadCount)
        if (me.can("announcements.read")) list += DrawerEntry("resource/announcements", "Announcements", Icons.Rounded.Campaign, "Campus")
    } else {
        // Staff / Admin / Principal / Teacher / Finance Staff
        if (me.can("students.read")) {
            if (me.isLeadership) {
                list += DrawerEntry("directory", "Student Directory", Icons.Rounded.School, "People")
            } else {
                list += DrawerEntry("resource/students", "Students", Icons.Rounded.School, "People")
            }
        }
        if (role != "teacher" && me.can("parents.read")) list += DrawerEntry("resource/parents", "Parents", Icons.Rounded.Groups, "People")
        if (role != "teacher" && me.can("teachers.read")) list += DrawerEntry("resource/teachers", "Teachers & Staff", Icons.Rounded.Badge, "People")

        if (me.can("attendance.read")) {
            list += DrawerEntry("attendance", "Attendance Register", Icons.Rounded.Schedule, "Attendance")
            list += DrawerEntry("attendance-history", "Tap & Check-in History", Icons.Rounded.History, "Attendance")
            list += DrawerEntry("attendance-calendar", "Attendance Calendar", Icons.Rounded.EditCalendar, "Attendance")
        }
        if (me.can("attendance.correct_approve")) {
            list += DrawerEntry("corrections", "Correction Requests", Icons.Rounded.Rule, "Attendance")
        }

        if (role == "teacher") {
            if (me.can("classrooms.read")) {
                list += DrawerEntry("teacher/roster", "My Assigned Classes", Icons.Rounded.Class, "Academics")
            }
            if (me.can("marks.write") || me.can("assessments.write")) {
                list += DrawerEntry("teacher/assessments/SUBJECT_TEST", "Subject Tests & Marks", Icons.AutoMirrored.Rounded.FactCheck, "Academics")
                list += DrawerEntry("teacher/assessments/OFFICIAL", "Official Exam Marks", Icons.AutoMirrored.Rounded.FactCheck, "Academics")
            }
        } else {
            if (me.can("academics.read")) {
                list += DrawerEntry("academics", "Academics & Curriculum", Icons.Rounded.AutoStories, "Academics")
            }
            if (me.isLeadership && me.can("academics.read")) {
                list += DrawerEntry("academic-years", "Academic Years", Icons.Rounded.Domain, "Academics")
            }
            if (me.can("academics.read")) {
                list += DrawerEntry("resource/classes", "Classes & Sections", Icons.Rounded.Apartment, "Academics")
                list += DrawerEntry("resource/subjects", "Subjects", Icons.Rounded.Info, "Academics")
            }
        }
        if (me.can("timetable.read") && me.featureOn("timetable")) list += DrawerEntry("timetable", "Timetable", Icons.Rounded.Schedule, "Academics")
        if (me.can("calendar.read")) list += DrawerEntry("calendar", "Academic Calendar", Icons.Rounded.CalendarMonth, "Academics")
        if (me.can("assignments.read")) {
            list += DrawerEntry("homework", "Homework Diary", Icons.AutoMirrored.Rounded.Assignment, "Academics")
            list += DrawerEntry("materials", "Study Materials", Icons.Rounded.CloudDownload, "Academics")
        }
        if (role != "teacher" && me.can("marks.read")) {
            list += DrawerEntry("resource/exams", "Examinations", Icons.Rounded.Assessment, "Results")
            list += DrawerEntry("results", "Results & Analytics", Icons.Rounded.Analytics, "Results")
        }
        if (me.can("marks.read")) {
            list += DrawerEntry("intelligence", "Academic Intelligence", Icons.Rounded.Psychology, "Results")
        }

        if (me.can("fees.read")) {
            list += DrawerEntry("fees", "Fees & Transport", Icons.Rounded.AccountBalanceWallet, "Finance")
        }

        if (me.can("notifications.read")) {
            list += DrawerEntry("notifications", "Notifications", Icons.Rounded.Notifications, "Communication", badgeCount = unreadCount)
        }
        if (me.can("announcements.read")) {
            list += DrawerEntry("resource/announcements", "Announcements", Icons.Rounded.Campaign, "Communication")
        }

        if (me.can("cards.read") && me.featureOn("nfc_attendance")) {
            list += DrawerEntry("resource/nfc_cards", "NFC ID Cards", Icons.Rounded.CreditCard, "Hardware & Rules")
        }
        if (me.can("devices.read") && me.featureOn("nfc_attendance")) {
            list += DrawerEntry("devices", "Devices & Gate Readers", Icons.Rounded.Sensors, "Hardware & Rules")
            list += DrawerEntry("resource/device_locations", "Campus Locations", Icons.Rounded.Place, "Hardware & Rules")
        }
        if (me.can("rules.read") && me.featureOn("nfc_attendance")) {
            list += DrawerEntry("resource/attendance_rule_versions", "Attendance Rules", Icons.Rounded.Rule, "Hardware & Rules")
        }

        if (me.can("users.manage")) {
            list += DrawerEntry("members", "Members & Roles", Icons.Rounded.People, "Administration")
            list += DrawerEntry("invitations", "Pending Invitations", Icons.Rounded.MailOutline, "Administration")
        }
        if (me.can("reports.export")) list += DrawerEntry("reports", "Reports", Icons.Rounded.Assessment, "Administration")
        if (me.can("school.manage")) list += DrawerEntry("exports", "Data Exports & Offboarding", Icons.Rounded.CloudDownload, "Administration")
        if (me.can("audit.read")) list += DrawerEntry("audit", "Audit Log", Icons.Rounded.Policy, "Administration")
        if (me.can("users.manage")) list += DrawerEntry("support", "Support & Access Grants", Icons.Rounded.SupportAgent, "Administration")
    }

    if (me.school != null) {
        list += DrawerEntry("school-info", "School Profile", Icons.Rounded.Info, if (role == "student" || role == "parent") "Campus" else "Administration")
    }
    list += DrawerEntry("profile", "My Profile", Icons.Rounded.AccountCircle, "Account")
    list += DrawerEntry("account", "Account Settings", Icons.Rounded.ManageAccounts, "Account")
    list += DrawerEntry("security", "Security & 2FA", Icons.Rounded.Shield, "Account")
    list += DrawerEntry("settings", "Preferences & About", Icons.Rounded.Settings, "Account")
    return list
}

private fun isTabSelected(tabRoute: String, currentRoute: String): Boolean {
    if (tabRoute == currentRoute) return true
    if (tabRoute == "student/learning" && currentRoute in setOf("student", "student/academics")) return true
    if (tabRoute == "results" && currentRoute in setOf("official-results", "student/results")) return true
    if (tabRoute == "attendance" && currentRoute == "attendance/class/{classId}") return true
    return false
}

internal fun normalizeRoute(raw: String?): String? {
    val clean = raw?.trim()?.removePrefix("/") ?: return null
    if (clean.isBlank()) return null
    return when (clean) {
        "notices", "alerts" -> "notifications"
        "students" -> "directory"
        else -> clean
    }
}
