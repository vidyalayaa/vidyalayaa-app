package com.vidyalayaa.app.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Grading
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Task
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.Membership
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
import com.vidyalayaa.app.ui.components.SUPPORT_EMAIL
import com.vidyalayaa.app.ui.components.SupportContactDialog
import com.vidyalayaa.app.ui.components.ThemeToggleButton
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.ui.admin.SecurityScreen
import com.vidyalayaa.app.ui.admin.SettingsScreen
import com.vidyalayaa.app.ui.admin.SupportScreen
import com.vidyalayaa.app.ui.attendance.AttendanceCalendarScreen
import com.vidyalayaa.app.ui.attendance.AttendanceClassScreen
import com.vidyalayaa.app.ui.attendance.AttendanceScreen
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
import com.vidyalayaa.app.ui.theme.Lime
import com.vidyalayaa.app.ui.theme.LimeDark
import com.vidyalayaa.app.ui.timetable.CalendarScreen
import com.vidyalayaa.app.ui.timetable.TimetableScreen
import com.vidyalayaa.app.util.initials
import com.vidyalayaa.app.util.roleLabel
import kotlinx.coroutines.launch

data class MenuEntry(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val permission: String? = null,
    val feature: String? = null,
)

data class BottomEntry(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private fun Me.can(permission: String?): Boolean =
    permission == null || (school?.permissions?.contains(permission) == true)

private fun Me.featureOn(feature: String?): Boolean =
    feature == null || features[feature] != false

private fun Me.isLeadership(): Boolean =
    role == "school_admin" || role == "principal"

private fun Me.isPlatformOnly(): Boolean = isSuperAdmin && school == null

private fun staffMenu(me: Me): List<MenuEntry> {
    val all = mutableListOf<MenuEntry>()
    all += MenuEntry("home", "Overview", Icons.Filled.Home)
    if (me.role == "teacher") {
        all += MenuEntry("attendance", "My classes", Icons.Filled.FactCheck, "classrooms.read")
    } else {
        all += MenuEntry("resource/students", "Students", Icons.Filled.Groups, "students.read")
        all += MenuEntry("resource/parents", "Parents", Icons.Filled.FamilyRestroom, "parents.read")
        all += MenuEntry("resource/student_parents", "Family links", Icons.Filled.FamilyRestroom, "parents.read")
        all += MenuEntry("resource/teachers", "School staff", Icons.Filled.Badge, "teachers.read")
    }
    if (me.role != "teacher") {
        all += MenuEntry("attendance", "Attendance", Icons.Filled.CheckCircle, "attendance.read")
    }
    all += MenuEntry("calendar", "Calendar", Icons.Filled.CalendarMonth, "calendar.read")
    all += MenuEntry("resource/classes", "Academics", Icons.Filled.Book, "academics.read")
    all += MenuEntry("resource/assignments", "Homework", Icons.Filled.Task, "assignments.read", "assignments")
    if (me.role != "teacher") {
        all += MenuEntry("resource/marks", "Results", Icons.Filled.Grading, "marks.read")
    }
    all += MenuEntry("timetable", "Timetable", Icons.Filled.Event, "timetable.read", "timetable")
    if (me.role == "teacher" || me.isLeadership()) {
        all += MenuEntry("intelligence", "Academic intelligence", Icons.Filled.Assessment, "marks.read")
    }
    if (me.role != "teacher") {
        all += MenuEntry("fees", "Fees", Icons.Filled.Payments, "fees.read")
        all += MenuEntry("devices", "NFC devices", Icons.Filled.Devices, "devices.read", "nfc_attendance")
        all += MenuEntry("reports", "Reports", Icons.Filled.Folder, "reports.export")
    }
    all += MenuEntry("resource/announcements", "Announcements", Icons.Filled.Email, "announcements.read")
    all += MenuEntry("notifications", "Notifications", Icons.Filled.Notifications, "notifications.read")
    if (me.role != "teacher") {
        all += MenuEntry("corrections", "Corrections", Icons.Filled.FactCheck, "attendance.read")
    }
    if (me.can("users.manage")) {
        all += MenuEntry("members", "Members", Icons.Filled.VerifiedUser, "users.manage")
    }
    if (me.can("audit.read")) {
        all += MenuEntry("audit", "Audit history", Icons.Filled.Layers, "audit.read")
    }
    if (me.can("users.manage")) {
        all += MenuEntry("support", "Support", Icons.Filled.SupportAgent, "users.manage")
    }
    return all
}

private fun parentMenu(me: Me): List<MenuEntry> = listOf(
    MenuEntry("parent", "My children", Icons.Filled.Face),
    MenuEntry("homework", "Homework & diary", Icons.Filled.Task),
    MenuEntry("notifications", "Notifications", Icons.Filled.Notifications),
    MenuEntry("profile", "Profile", Icons.Filled.Person),
)

private fun studentMenu(me: Me): List<MenuEntry> = listOf(
    MenuEntry("student", "My learning", Icons.Filled.School),
    MenuEntry("homework", "Homework", Icons.Filled.Task),
    MenuEntry("materials", "Study materials", Icons.Filled.Book),
    MenuEntry("notifications", "Notifications", Icons.Filled.Notifications),
    MenuEntry("profile", "Profile", Icons.Filled.Person),
)

@Composable
fun SchoolShell(
    container: AppContainer,
    vm: AppViewModel,
    me: Me,
    offline: Boolean,
    pendingRoute: String?,
    onRouteConsumed: () -> Unit,
    onOpenExplore: () -> Unit = {},
) {
    if (me.isPlatformOnly()) {
        PlatformShell(container, vm, me, offline, pendingRoute, onRouteConsumed)
        return
    }
    val nav = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val themeMode by vm.themeMode.collectAsState()
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    val role = me.role.orEmpty()
    val parent = role == "parent"
    val student = role == "student"
    val isAdminOrPrincipal = role == "school_admin" || role == "principal"
    val menu = when {
        parent -> parentMenu(me)
        student -> studentMenu(me)
        else -> staffMenu(me).filter { me.can(it.permission) && me.featureOn(it.feature) }
    }
    val bottom = when {
        parent -> listOf(
            BottomEntry("parent", "Children", Icons.Filled.Face),
            BottomEntry("homework", "Homework", Icons.Filled.Task),
            BottomEntry("notifications", "Alerts", Icons.Filled.Notifications),
            BottomEntry("settings", "Settings", Icons.Filled.Settings),
            BottomEntry("__more", "More", Icons.Filled.MoreHoriz),
        )
        student -> listOf(
            BottomEntry("home", "Overview", Icons.Filled.Home),
            BottomEntry("student", "Learning", Icons.Filled.School),
            BottomEntry("homework", "Homework", Icons.Filled.Task),
            BottomEntry("results", "Results", Icons.Filled.Grading),
            BottomEntry("__more", "More", Icons.Filled.MoreHoriz),
        )
        role == "teacher" -> listOf(
            BottomEntry("home", "Overview", Icons.Filled.Home),
            BottomEntry("attendance", "Classes", Icons.Filled.FactCheck),
            BottomEntry("resource/assignments", "Homework", Icons.Filled.Task),
            BottomEntry("timetable", "Timetable", Icons.Filled.Event),
            BottomEntry("__more", "More", Icons.Filled.MoreHoriz),
        )
        role == "finance_staff" -> listOf(
            BottomEntry("home", "Overview", Icons.Filled.Home),
            BottomEntry("fees", "Fees", Icons.Filled.Payments),
            BottomEntry("reports", "Reports", Icons.Filled.Folder),
            BottomEntry("notifications", "Alerts", Icons.Filled.Notifications),
            BottomEntry("__more", "More", Icons.Filled.MoreHoriz),
        )
        else -> listOf(
            BottomEntry("home", "Overview", Icons.Filled.Home),
            BottomEntry("resource/students", "Students", Icons.Filled.Groups),
            BottomEntry("attendance", "Attendance", Icons.Filled.CheckCircle),
            BottomEntry("resource/marks", "Results", Icons.Filled.Grading),
            BottomEntry("__more", "More", Icons.Filled.MoreHoriz),
        )
    }

    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    LaunchedEffect(pendingRoute) {
        val route = pendingRoute ?: return@LaunchedEffect
        val target = when {
            route.startsWith("r/") -> route.removePrefix("r/").let { "resource/$it" }
            route.startsWith("platform") -> route
            route.startsWith("parent/children/") -> route
            route.isBlank() -> "home"
            else -> route.removePrefix("/")
        }
        runCatching { nav.navigate(target) }
        onRouteConsumed()
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign out of Vidyalayaa?") },
            text = { Text("You can sign back in anytime directly inside the app.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        vm.signOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.brand.dangerInk,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showSupportDialog) {
        SupportContactDialog(
            onDismiss = { showSupportDialog = false },
            onOpenSupportRequests = if (isAdminOrPrincipal) {
                {
                    showSupportDialog = false
                    nav.navigate("support")
                }
            } else null,
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.brand.surface,
                modifier = Modifier.fillMaxWidth(0.86f),
            ) {
                DrawerHeader(me = me, onSwitch = { id -> vm.selectSchool(id); scope.launch { drawerState.close() } })
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.brand.line)
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
                    menu.forEach { entry ->
                        NavigationDrawerItem(
                            label = { Text(entry.label) },
                            icon = { Icon(entry.icon, contentDescription = null) },
                            selected = currentRoute == entry.route,
                            onClick = {
                                scope.launch { drawerState.close() }
                                nav.navigate(entry.route) {
                                    launchSingleTop = true
                                    popUpTo(nav.graph.startDestinationId) { saveState = false }
                                }
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = MaterialTheme.brand.accentSoft,
                                selectedTextColor = MaterialTheme.brand.accentInk,
                            ),
                        )
                    }
                    if (isAdminOrPrincipal) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.brand.line)
                        NavigationDrawerItem(
                            label = { Text("School information") },
                            icon = { Icon(Icons.Filled.School, contentDescription = null) },
                            selected = currentRoute == "school-info",
                            onClick = { scope.launch { drawerState.close() }; nav.navigate("school-info") },
                            modifier = Modifier.padding(horizontal = 10.dp),
                            shape = RoundedCornerShape(12.dp),
                        )
                        NavigationDrawerItem(
                            label = { Text("School exports") },
                            icon = { Icon(Icons.Filled.Download, contentDescription = null) },
                            selected = currentRoute == "exports",
                            onClick = { scope.launch { drawerState.close() }; nav.navigate("exports") },
                            modifier = Modifier.padding(horizontal = 10.dp),
                            shape = RoundedCornerShape(12.dp),
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.brand.line)
                    NavigationDrawerItem(
                        label = { Text("Profile & account") },
                        icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        selected = currentRoute == "profile",
                        onClick = { scope.launch { drawerState.close() }; nav.navigate("profile") },
                        modifier = Modifier.padding(horizontal = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Account settings") },
                        icon = { Icon(Icons.Filled.Key, contentDescription = null) },
                        selected = currentRoute == "account",
                        onClick = { scope.launch { drawerState.close() }; nav.navigate("account") },
                        modifier = Modifier.padding(horizontal = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Security & sessions") },
                        icon = { Icon(Icons.Filled.VerifiedUser, contentDescription = null) },
                        selected = currentRoute == "security",
                        onClick = { scope.launch { drawerState.close() }; nav.navigate("security") },
                        modifier = Modifier.padding(horizontal = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Settings") },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        selected = currentRoute == "settings",
                        onClick = { scope.launch { drawerState.close() }; nav.navigate("settings") },
                        modifier = Modifier.padding(horizontal = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text("Explore Vidyalayaa") },
                        icon = { Icon(Icons.Filled.Explore, contentDescription = null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenExplore()
                        },
                        modifier = Modifier.padding(horizontal = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                    )

                    // Website-parity sidebar support card ("A little help goes a long way.")
                    Surface(
                        color = MaterialTheme.brand.surfaceMuted,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "A little help goes a long way.",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.brand.ink,
                            )
                            Text(
                                text = SUPPORT_EMAIL,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.brand.muted,
                            )
                            OutlinedButton(
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    showSupportDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                            ) {
                                Text("Let's talk ->")
                            }
                        }
                    }

                    NavigationDrawerItem(
                        label = { Text("Sign out") },
                        icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showSignOutConfirm = true
                        },
                        modifier = Modifier.padding(horizontal = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            }
        },
    ) {
        Scaffold(
            containerColor = MaterialTheme.brand.canvas,
            topBar = {
                TopBar(
                    me = me,
                    offline = offline,
                    themeMode = themeMode,
                    onThemeChange = { vm.setThemeMode(it) },
                    onMenu = { scope.launch { drawerState.open() } },
                    onNotifications = { nav.navigate("notifications") },
                    onProfile = { nav.navigate("profile") },
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    bottom.forEach { entry ->
                        NavigationBarItem(
                            selected = currentRoute == entry.route,
                            onClick = {
                                if (entry.route == "__more") {
                                    scope.launch { drawerState.open() }
                                } else {
                                    nav.navigate(entry.route) {
                                        launchSingleTop = true
                                        popUpTo(nav.graph.startDestinationId) { saveState = true }
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(entry.icon, contentDescription = entry.label) },
                            label = { Text(entry.label, maxLines = 1) },
                        )
                    }
                }
            },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding),
            ) {
                AppNavHost(container, vm, me, nav)
            }
        }
    }
}

@Composable
private fun DrawerHeader(me: Me, onSwitch: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 18.dp, vertical = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).background(Lime, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    me.fullName.initials(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(me.fullName.ifBlank { "Vidyalayaa user" }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    me.role?.roleLabel() ?: me.platformRole?.roleLabel() ?: "No role",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.School, contentDescription = null, tint = LimeDark, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            me.school?.schoolName ?: "Select school",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            me.school?.timezone ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (me.memberships.size > 1) {
                        TextButton(onClick = { expanded = true }) { Text("Switch") }
                    }
                }
                if (me.memberships.size > 1) {
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        me.memberships.forEach { membership: Membership ->
                            DropdownMenuItem(
                                text = { Text("${membership.schoolName} · ${membership.role.roleLabel()}") },
                                onClick = { expanded = false; onSwitch(membership.schoolId) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    me: Me,
    offline: Boolean,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    onMenu: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
) {
    Surface(color = MaterialTheme.brand.surface, tonalElevation = 0.dp) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onMenu) { Icon(Icons.Filled.Menu, contentDescription = "Menu") }
                Column(Modifier.weight(1f)) {
                    Text(
                        me.school?.schoolName ?: "Vidyalayaa",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.brand.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        (me.role ?: me.platformRole).orEmpty().roleLabel() +
                            if (offline) " · Offline" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (offline) MaterialTheme.brand.dangerInk else MaterialTheme.brand.muted,
                    )
                }
                ThemeToggleButton(
                    themeMode = themeMode,
                    onChangeTheme = onThemeChange,
                    tint = MaterialTheme.brand.muted,
                )
                IconButton(onClick = onNotifications) {
                    Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                }
                IconButton(onClick = onProfile) {
                    Box(
                        Modifier.size(34.dp).background(MaterialTheme.brand.accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            me.fullName.initials(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.brand.onAccent,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.brand.line)
            if (offline) {
                Box(
                    Modifier.fillMaxWidth().background(MaterialTheme.brand.dangerSoft)
                        .padding(vertical = 4.dp),
                ) {
                    Text(
                        "You're offline — showing saved data",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.brand.dangerInk,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppNavHost(
    container: AppContainer,
    vm: AppViewModel,
    me: Me,
    nav: NavHostController,
) {
    val parent = me.role == "parent"
    val start = if (parent) "parent" else "home"
    NavHost(navController = nav, startDestination = start) {
        composable("home") { HomeScreen(container, me, nav) }
        composable("parent") { ParentHomeScreen(container, me, nav) }
        composable("student") { StudentLearningScreen(container, me, nav) }
        composable(
            "resource/{resource}",
            arguments = listOf(navArgument("resource") { type = NavType.StringType }),
        ) { entry ->
            val resource = entry.arguments?.getString("resource").orEmpty()
            ResourceListScreen(container, me, resource, nav)
        }
        composable(
            "resource-detail/{resource}/{id}",
            arguments = listOf(
                navArgument("resource") { type = NavType.StringType },
                navArgument("id") { type = NavType.StringType },
            ),
        ) { entry ->
            val resource = entry.arguments?.getString("resource").orEmpty()
            val id = entry.arguments?.getString("id").orEmpty()
            ResourceDetailScreen(container, me, resource, id, nav)
        }
        composable("attendance") { AttendanceScreen(container, me, nav) }
        composable(
            "attendance/class/{classId}",
            arguments = listOf(navArgument("classId") { type = NavType.StringType }),
        ) { entry ->
            AttendanceClassScreen(
                container,
                me,
                entry.arguments?.getString("classId").orEmpty(),
                nav,
            )
        }
        composable("attendance-calendar") { AttendanceCalendarScreen(container, me, nav) }
        composable("results") { ResultsScreen(container, me, nav) }
        composable(
            "result-student/{examId}/{studentId}",
            arguments = listOf(
                navArgument("examId") { type = NavType.StringType },
                navArgument("studentId") { type = NavType.StringType },
            ),
        ) { entry ->
            ResultStudentScreen(
                container,
                entry.arguments?.getString("examId").orEmpty(),
                entry.arguments?.getString("studentId").orEmpty(),
                nav,
            )
        }
        composable("intelligence") { IntelligenceScreen(container, me, nav) }
        composable("fees") { FeesScreen(container, me, nav) }
        composable(
            "fee-student/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entry ->
            FeeStudentScreen(container, me, entry.arguments?.getString("id").orEmpty(), nav)
        }
        composable("timetable") { TimetableScreen(container, me, nav) }
        composable("calendar") { CalendarScreen(container, me, nav) }
        composable("homework") { HomeworkScreen(container, me, nav) }
        composable("materials") { MaterialsScreen(container, me, nav) }
        composable("notifications") { NotificationsScreen(container, me, nav) }
        composable("members") { MembersScreen(container, me, nav) }
        composable("invitations") { InvitationsScreen(container, me, nav) }
        composable("reports") { ReportsScreen(container, me, nav) }
        composable("corrections") { CorrectionsScreen(container, me, nav) }
        composable("devices") { DevicesScreen(container, me, nav) }
        composable("audit") { AuditScreen(container, me, nav) }
        composable("support") { SupportScreen(container, me, nav) }
        composable("profile") { ProfileScreen(container, vm, me, nav) }
        composable("account") { AccountSettingsScreen(container, vm, me, nav) }
        composable("settings") { SettingsScreen(container, vm, me, nav) }
        composable("security") { SecurityScreen(container, me, nav) }
        composable("exports") { SchoolExportsScreen(container, me, nav) }
        composable("school-info") { SchoolInfoScreen(container, me, nav) }
        composable(
            "parent-section/{childId}/{section}",
            arguments = listOf(
                navArgument("childId") { type = NavType.StringType },
                navArgument("section") { type = NavType.StringType },
            ),
        ) { entry ->
            ParentSectionScreen(
                container,
                me,
                entry.arguments?.getString("childId").orEmpty(),
                entry.arguments?.getString("section").orEmpty(),
                nav,
            )
        }
        composable(
            "platform/{section}",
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
    pendingRoute: String?,
    onRouteConsumed: () -> Unit,
) {
    val nav = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val entries = listOf(
        MenuEntry("platform/health", "Overview", Icons.Filled.Home),
        MenuEntry("platform/schools", "Schools", Icons.Filled.School),
        MenuEntry("platform/devices", "Device inventory", Icons.Filled.Devices),
        MenuEntry("platform/plans", "Plans", Icons.Filled.Layers),
        MenuEntry("platform/support-grants", "Support access", Icons.Filled.VerifiedUser),
        MenuEntry("platform/support-requests", "Support requests", Icons.Filled.SupportAgent),
        MenuEntry("platform/notices", "Platform notices", Icons.Filled.Notifications),
        MenuEntry("platform/audit", "Audit history", Icons.Filled.Layers),
        MenuEntry("platform/organizations", "Campus groups", Icons.Filled.Groups),
        MenuEntry("platform/usage", "Usage", Icons.Filled.Assessment),
        MenuEntry("platform/offboarding", "School closure", Icons.Filled.Folder),
    )
    val backStack by nav.currentBackStackEntryAsState()
    LaunchedEffect(pendingRoute) {
        val route = pendingRoute ?: return@LaunchedEffect
        runCatching { nav.navigate(if (route.startsWith("platform")) route else "platform/health") }
        onRouteConsumed()
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(Modifier.fillMaxWidth(0.86f)) {
                DrawerHeader(me, onSwitch = {})
                Divider(Modifier.padding(vertical = 8.dp))
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
                    entries.forEach { entry ->
                        NavigationDrawerItem(
                            label = { Text(entry.label) },
                            icon = { Icon(entry.icon, contentDescription = null) },
                            selected = backStack?.destination?.route == entry.route,
                            onClick = {
                                scope.launch { drawerState.close() }
                                nav.navigate(entry.route) { launchSingleTop = true }
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp),
                            shape = RoundedCornerShape(12.dp),
                        )
                    }
                    Divider(Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text("Sign out") },
                        icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                        selected = false,
                        onClick = { vm.signOut() },
                        modifier = Modifier.padding(horizontal = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TrendTopBar("Vidyalayaa platform", "Super Admin", offline, { scope.launch { drawerState.open() } })
            },
        ) { padding ->
            Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
                NavHost(navController = nav, startDestination = "platform/health") {
                    composable(
                        "platform/{section}",
                        arguments = listOf(navArgument("section") { type = NavType.StringType }),
                    ) { entry ->
                        PlatformScreen(container, me, entry.arguments?.getString("section").orEmpty(), nav)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendTopBar(
    title: String,
    subtitle: String,
    offline: Boolean,
    onMenu: () -> Unit,
) {
    Surface(color = MaterialTheme.brand.surface) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMenu) { Icon(Icons.Filled.Menu, contentDescription = "Menu") }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        subtitle + if (offline) " · Offline" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
