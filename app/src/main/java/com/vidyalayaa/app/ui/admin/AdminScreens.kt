package com.vidyalayaa.app.ui.admin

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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.BuildConfig
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.state.AppViewModel
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.relativeTime
import com.vidyalayaa.app.util.roleLabel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

@Composable
fun MembersScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var members by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            val res = container.repo.members()
            val obj = res as? JsonObject
            members = obj?.objects("data") ?: emptyList()
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PageHeading(title = "School Members", subtitle = "Staff, teachers and leadership accounts")
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
                members.isEmpty() -> EmptyState(title = "No members found", subtitle = "There are no member accounts enrolled.")
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                        items(members) { item ->
                            val name = item.string("full_name") ?: item.string("name") ?: "Member"
                            val email = item.string("email").orEmpty()
                            val role = item.string("role") ?: "member"
                            val status = item.string("status") ?: "ACTIVE"

                            SurfaceCard {
                                Row(
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (email.isNotBlank()) {
                                            Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(role.roleLabel(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    StatusBadge(status = status)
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
fun InvitationsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var invitations by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            invitations = container.repo.invitations()
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PageHeading(title = "Invitations", subtitle = "Sent and pending account invitations")
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
                invitations.isEmpty() -> EmptyState(title = "No pending invitations", subtitle = "All sent invitations have been accepted or expired.")
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                        items(invitations) { inv ->
                            val email = inv.string("email") ?: "Invited user"
                            val role = inv.string("role") ?: "member"
                            val status = inv.string("status") ?: "PENDING"
                            val date = inv.string("created_at")

                            SurfaceCard {
                                Row(
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(email, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("Invited as: ${role.roleLabel()}", style = MaterialTheme.typography.bodySmall)
                                        if (!date.isNullOrBlank()) {
                                            Text(relativeTime(date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                        }
                                    }
                                    StatusBadge(status = status)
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
fun DevicesScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var devices by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            val res = container.api.get("/devices")
            val obj = res as? JsonObject
            devices = obj?.objects("data") ?: emptyList()
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PageHeading(title = "Hardware Devices", subtitle = "NFC Attendance & Scanner Terminals")
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
                devices.isEmpty() -> EmptyState(title = "No devices configured", subtitle = "No NFC attendance terminals have been enrolled yet.")
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                        items(devices) { dev ->
                            val label = dev.string("name") ?: dev.string("device_code") ?: "Device"
                            val isOnline = dev.bool("online") == true
                            val status = if (isOnline) "ONLINE" else (dev.string("status") ?: "OFFLINE")
                            val lastPing = dev.string("last_seen_at") ?: dev.string("last_ping_at") ?: dev.string("updated_at")
                            val location = dev.string("location_name")

                            SurfaceCard {
                                Row(
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (!location.isNullOrBlank()) {
                                            Text("Location: $location", style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (!lastPing.isNullOrBlank()) {
                                            Text("Last ping: ${relativeTime(lastPing)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    StatusBadge(status = status)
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
fun ReportsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var data by remember { mutableStateOf<JsonObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            data = container.repo.reports()
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PageHeading(title = "School Reports", subtitle = "Attendance, fee summaries and academic audits")
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
                else -> {
                    SurfaceCard {
                        Column(Modifier.padding(16.dp)) {
                            Text("Summary Reports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text("Real-time aggregated statistics and exports generated from verified school records.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    SurfaceCard(modifier = Modifier.clickable { nav.navigate("attendance") }) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Attendance Analysis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Daily and monthly class-wise attendance rates", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    SurfaceCard(modifier = Modifier.clickable { nav.navigate("fees") }) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Fee Collection Report", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Paid, pending, and overdue student dues", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    SurfaceCard(modifier = Modifier.clickable { nav.navigate("results") }) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Examination Results Report", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Class averages and performance distributions", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CorrectionsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var corrections by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            val res = container.repo.corrections()
            corrections = res.objects("data").ifEmpty { res.objects("corrections") }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PageHeading(title = "Attendance Corrections", subtitle = "Staff and parent adjustment requests")
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
                corrections.isEmpty() -> EmptyState(title = "No pending corrections", subtitle = "All attendance correction requests have been reviewed.")
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                        items(corrections) { item ->
                            val student = listOfNotNull(item.nonBlank("first_name"), item.nonBlank("last_name")).joinToString(" ")
                                .ifBlank { item.string("student_code") ?: item.string("student_name") ?: "Student" }
                            val date = item.string("attendance_date") ?: item.string("date")
                            val reason = item.string("reason").orEmpty()
                            val status = item.string("status") ?: "PENDING"

                            SurfaceCard {
                                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(student, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        StatusBadge(status = status)
                                    }
                                    if (!date.isNullOrBlank()) {
                                        Text("Date: ${formatDate(date)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (reason.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text("Reason: $reason", style = MaterialTheme.typography.bodyMedium)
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
fun AuditScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var auditLogs by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            val res = container.repo.audit()
            auditLogs = res.objects("data").ifEmpty { res.objects("audit") }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PageHeading(title = "Audit History", subtitle = "Security log of administrative changes")
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
                auditLogs.isEmpty() -> EmptyState(title = "No audit entries", subtitle = "There is no recorded audit history.")
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                        items(auditLogs) { log ->
                            val action = log.string("action") ?: "UPDATE"
                            val actor = log.string("actor_type") ?: log.string("actor_name") ?: "System"
                            val entity = listOfNotNull(log.nonBlank("entity_type"), log.nonBlank("entity_id")).joinToString(" #").ifBlank { "Record" }
                            val time = log.string("occurred_at") ?: log.string("created_at")

                            SurfaceCard {
                                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(action, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (!time.isNullOrBlank()) {
                                            Text(relativeTime(time), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text("By: $actor", style = MaterialTheme.typography.bodySmall)
                                    Text("Entity: $entity", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
fun SchoolInfoScreen(container: AppContainer, me: Me, nav: NavHostController) {
    var schoolData by remember { mutableStateOf<JsonObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            schoolData = container.repo.schoolProfile()
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PageHeading(title = "School Profile", subtitle = "Official institutional information")
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
                else -> {
                    val root = schoolData ?: JsonObject(emptyMap())
                    val details = root.obj("details") ?: root
                    val name = root.string("name") ?: me.school?.schoolName ?: "School Name"
                    val address = details.string("address") ?: root.string("address").orEmpty()
                    val phone = details.string("phone") ?: root.string("phone").orEmpty()
                    val email = details.string("email") ?: root.string("email").orEmpty()
                    val timezone = root.string("timezone") ?: me.school?.timezone ?: "UTC"

                    SurfaceCard {
                        Column(Modifier.padding(16.dp)) {
                            Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            if (address.isNotBlank()) Text("Address: $address", style = MaterialTheme.typography.bodyMedium)
                            if (phone.isNotBlank()) Text("Phone: $phone", style = MaterialTheme.typography.bodyMedium)
                            if (email.isNotBlank()) Text("Email: $email", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(6.dp))
                            Text("Timezone: $timezone", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

// SettingsScreen, ProfileScreen, SecurityScreen, SupportScreen, AccountSettingsScreen, and
// SchoolExportsScreen are defined in AccountSecurityScreens.kt within this package.
