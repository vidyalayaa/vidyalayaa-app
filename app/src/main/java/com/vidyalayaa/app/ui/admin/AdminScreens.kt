package com.vidyalayaa.app.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.bool
import com.vidyalayaa.app.data.model.int
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.ui.components.AuthorizedImage
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InfoRow
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.PersonAvatar
import com.vidyalayaa.app.ui.components.PhotoEditorDialog
import com.vidyalayaa.app.ui.components.SectionTitle
import com.vidyalayaa.app.ui.components.ShowDatePickerDialog
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.resources.SelectField
import com.vidyalayaa.app.ui.students.StudentProfileDialog
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.ui.timetable.TimingFormDialog
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatDateTime
import com.vidyalayaa.app.util.pretty
import com.vidyalayaa.app.util.relativeTime
import com.vidyalayaa.app.util.roleLabel
import com.vidyalayaa.app.util.todayIso
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.LocalDate

private val MEMBER_CATEGORIES = listOf(
    "staff" to "School Staff",
    "parents" to "Parents",
    "students" to "Students",
)

private val CATEGORY_ROLES = mapOf(
    "staff" to listOf("school_admin", "principal", "teacher", "finance_staff"),
    "parents" to listOf("parent"),
    "students" to listOf("student"),
)

@Composable
fun MembersScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val isAdmin = me.school?.role == "school_admin"

    var category by remember { mutableStateOf("staff") }
    var search by remember { mutableStateOf("") }
    var staffRoleFilter by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("") }
    var counts by remember { mutableStateOf<JsonObject?>(null) }
    var members by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var invitations by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    var showInviteDialog by remember { mutableStateOf(false) }
    var editMembership by remember { mutableStateOf<JsonObject?>(null) }
    var viewStaffId by remember { mutableStateOf<String?>(null) }
    var viewStudentId by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(category, search, staffRoleFilter, statusFilter, refresh) {
        if (search.isNotBlank()) delay(250)
        loading = true
        error = null
        try {
            counts = runCatching { container.repo.memberCounts() }.getOrNull()
            val q = buildMap {
                put("category", category)
                put("page_size", "50")
                if (search.isNotBlank()) put("search", search.trim())
                if (category == "staff" && staffRoleFilter.isNotBlank()) put("role", staffRoleFilter)
                if (statusFilter.isNotBlank()) put("status", statusFilter)
            }
            members = container.api.get("/memberships", q).jsonObject.objects("data")
            invitations = runCatching {
                container.api.get("/invitations", q).jsonObject.objects("data")
            }.getOrDefault(emptyList())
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
            if (isAdmin || me.can("users.manage")) {
                ExtendedFloatingActionButton(
                    onClick = { showInviteDialog = true },
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    icon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
                    text = { Text("Invite member") },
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
                title = "Members & invitations",
                subtitle = "Manage school access for staff, parents, and students.",
            )
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MEMBER_CATEGORIES.forEach { (k, lbl) ->
                        val c = counts?.int(k)
                        FilterChip(
                            selected = category == k,
                            onClick = { category = k; staffRoleFilter = "" },
                            label = { Text(if (c != null) "$lbl ($c)" else lbl) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accent, selectedLabelColor = palette.onAccent),
                        )
                    }
                }

                SurfaceCard {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search name or email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (category == "staff") {
                            Box(Modifier.weight(1f)) {
                                val roles = listOf("") + (CATEGORY_ROLES["staff"] ?: emptyList())
                                SelectField(
                                    label = "Staff role",
                                    value = staffRoleFilter,
                                    options = roles,
                                    labels = roles.associateWith { if (it.isBlank()) "All roles" else it.roleLabel() },
                                    onChange = { staffRoleFilter = it },
                                )
                            }
                        }
                        Box(Modifier.weight(1f)) {
                            val statuses = listOf("", "ACTIVE", "INVITED", "SUSPENDED", "REMOVED")
                            SelectField(
                                label = "Status",
                                value = statusFilter,
                                options = statuses,
                                labels = statuses.associateWith { if (it.isBlank()) "All statuses" else it.pretty() },
                                onChange = { statusFilter = it },
                            )
                        }
                    }
                }

                notice?.let {
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.accentSoft, modifier = Modifier.fillMaxWidth()) {
                        Text(it, modifier = Modifier.padding(12.dp), color = palette.accentInk, style = MaterialTheme.typography.bodySmall)
                    }
                }

                when {
                    loading -> InlineLoading()
                    error != null -> ErrorState(error!!, offline) { refresh++ }
                    members.isEmpty() -> EmptyState("No matching memberships", "Try a different search, category, or status.")
                    else -> {
                        SectionTitle("Memberships (${members.size})")
                        members.forEach { m ->
                            val mid = m.string("id").orEmpty()
                            val pid = m.string("profile_id")
                            val name = m.nonBlank("full_name") ?: m.nonBlank("name") ?: "Member"
                            val email = m.nonBlank("email").orEmpty()
                            val mRole = m.nonBlank("role") ?: "member"
                            val mStatus = m.nonBlank("status") ?: "ACTIVE"

                            SurfaceCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (category != "parents") {
                                        PersonAvatar(
                                            container = container,
                                            kind = if (category == "staff") "staff" else "student",
                                            personId = pid ?: mid,
                                            name = name,
                                            revision = m.nonBlank("profile_photo_id"),
                                            size = 40.dp,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(name, style = MaterialTheme.typography.titleMedium)
                                        if (email.isNotBlank()) Text(email, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                        Text(mRole.roleLabel(), style = MaterialTheme.typography.labelSmall, color = palette.accentInk)
                                    }
                                    StatusBadge(mStatus.pretty(), positive = mStatus == "ACTIVE")
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (pid != null && category != "parents" && isAdmin) {
                                        OutlinedButton(onClick = {
                                            if (category == "staff") viewStaffId = pid else viewStudentId = pid
                                        }) { Text("Manage profile") }
                                    } else if (pid == null && category == "staff" && mStatus == "ACTIVE" && isAdmin && me.can("teachers.write")) {
                                        OutlinedButton(
                                            enabled = !busy,
                                            onClick = {
                                                busy = true
                                                scope.launch {
                                                    runCatching { container.repo.createStaffProfileFromMembership(mid) }
                                                        .onSuccess { res ->
                                                            notice = "Staff profile linked."
                                                            refresh++
                                                            res.string("id")?.let { viewStaffId = it }
                                                        }
                                                        .onFailure { notice = it.friendlyMessage() }
                                                    busy = false
                                                }
                                            },
                                        ) { Text("Link staff profile") }
                                    }
                                    if (mStatus != "INVITED") {
                                        OutlinedButton(onClick = { editMembership = m }) { Text("Edit") }
                                    }
                                }
                            }
                        }
                    }
                }

                if (invitations.isNotEmpty()) {
                    SectionTitle("Invitations (${invitations.size})")
                    invitations.forEach { inv ->
                        val iid = inv.string("id").orEmpty()
                        val st = inv.nonBlank("status") ?: "PENDING"
                        SurfaceCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(inv.nonBlank("full_name") ?: inv.nonBlank("email") ?: "Invited member", style = MaterialTheme.typography.titleSmall)
                                    Text("${inv.nonBlank("email") ?: ""} · ${(inv.nonBlank("role") ?: "").roleLabel()}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                    inv.nonBlank("created_at")?.let { Text(relativeTime(it), style = MaterialTheme.typography.labelSmall, color = palette.muted) }
                                }
                                StatusBadge(st.pretty(), positive = st == "ACCEPTED")
                            }
                            if (st in listOf("PENDING", "READY") && iid.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        enabled = !busy,
                                        onClick = {
                                            busy = true
                                            scope.launch {
                                                runCatching { container.repo.resendInvitation(iid) }
                                                    .onSuccess { notice = "Invitation resent."; refresh++ }
                                                    .onFailure { notice = it.friendlyMessage() }
                                                busy = false
                                            }
                                        },
                                    ) { Text("Resend") }
                                    TextButton(
                                        enabled = !busy,
                                        onClick = {
                                            busy = true
                                            scope.launch {
                                                runCatching { container.repo.cancelInvitation(iid) }
                                                    .onSuccess { notice = "Invitation cancelled."; refresh++ }
                                                    .onFailure { notice = it.friendlyMessage() }
                                                busy = false
                                            }
                                        },
                                    ) { Text("Cancel", color = palette.dangerInk) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInviteDialog) {
        InviteMemberDialog(
            container = container,
            category = category,
            onDismiss = { showInviteDialog = false },
            onInvited = { msg -> showInviteDialog = false; notice = msg; refresh++ },
        )
    }

    editMembership?.let { m ->
        EditMembershipDialog(
            container = container,
            membership = m,
            onDismiss = { editMembership = null },
            onSaved = { editMembership = null; notice = "Membership updated."; refresh++ },
        )
    }

    viewStaffId?.let { sid ->
        StaffProfileManageDialog(
            container = container,
            staffId = sid,
            onDismiss = { viewStaffId = null },
            onUpdated = { refresh++ },
        )
    }

    viewStudentId?.let { sid ->
        StudentProfileDialog(
            container = container,
            me = me,
            studentId = sid,
            onDismiss = { viewStudentId = null },
            onUpdated = { refresh++ },
        )
    }
}

@Composable
private fun InviteMemberDialog(
    container: AppContainer,
    category: String,
    onDismiss: () -> Unit,
    onInvited: (String) -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val eligibleRoles = CATEGORY_ROLES[category] ?: listOf("teacher")
    var role by remember { mutableStateOf(eligibleRoles.first()) }
    var search by remember { mutableStateOf("") }
    var candidates by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selectedId by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(role, search) {
        loading = true
        runCatching { container.repo.invitationCandidates(role, search.trim()) }
            .onSuccess { candidates = it.objects("data") }
            .onFailure { error = it.friendlyMessage() }
        loading = false
    }

    val chosen = candidates.firstOrNull { it.string("id") == selectedId }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Invite an existing school member") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select an existing school record. Acceptance links the account to that exact record.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                SelectField(
                    label = "Role",
                    value = role,
                    options = eligibleRoles,
                    labels = eligibleRoles.associateWith { it.roleLabel() },
                    onChange = { role = it; selectedId = "" },
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Filter candidates") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (loading) InlineLoading()
                else if (candidates.isEmpty()) Text("No matching eligible records with email addresses found.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                else {
                    candidates.take(25).forEach { c ->
                        val cid = c.string("id").orEmpty()
                        val selected = cid == selectedId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) palette.accentSoft else palette.surfaceMuted,
                            border = BorderStroke(1.dp, if (selected) palette.accentInk else palette.line),
                            modifier = Modifier.fillMaxWidth().clickable { selectedId = cid },
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(c.nonBlank("full_name") ?: "Record", style = MaterialTheme.typography.titleSmall)
                                Text(c.nonBlank("email") ?: "No email", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                        }
                    }
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && chosen != null,
                onClick = {
                    val rec = chosen ?: return@Button
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            container.repo.createInvitation(
                                buildJsonObject {
                                    put("role", role)
                                    put("record_id", rec.string("id").orEmpty())
                                    put("email", rec.string("email").orEmpty())
                                    put("full_name", rec.string("full_name").orEmpty())
                                },
                            )
                        }.onSuccess { res ->
                            val obj = res as? JsonObject
                            val msg = when {
                                obj?.nonBlank("status") == "READY" -> "Account can sign in and accept the invitation immediately."
                                obj?.bool("email_sent") == false -> "Invitation already pending."
                                else -> "Setup email sent. Account will link on acceptance."
                            }
                            onInvited(msg)
                        }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Sending…" else "Send invitation") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun EditMembershipDialog(
    container: AppContainer,
    membership: JsonObject,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var role by remember { mutableStateOf(membership.nonBlank("role") ?: "teacher") }
    var status by remember { mutableStateOf(membership.nonBlank("status") ?: "ACTIVE") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Update membership") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(membership.nonBlank("full_name") ?: membership.nonBlank("email") ?: "Member", style = MaterialTheme.typography.titleSmall)
                SelectField(
                    label = "Role",
                    value = role,
                    options = listOf("school_admin", "principal", "teacher", "finance_staff", "parent", "student"),
                    labels = listOf("school_admin", "principal", "teacher", "finance_staff", "parent", "student").associateWith { it.roleLabel() },
                    onChange = { role = it },
                )
                SelectField("Status", status, listOf("ACTIVE", "SUSPENDED", "REMOVED"), onChange = { status = it })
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
                            container.repo.updateMember(
                                membership.string("id").orEmpty(),
                                buildJsonObject {
                                    put("role", role)
                                    put("status", status)
                                },
                            )
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun StaffProfileManageDialog(
    container: AppContainer,
    staffId: String,
    onDismiss: () -> Unit,
    onUpdated: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var staff by remember { mutableStateOf<JsonObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var showPhoto by remember { mutableStateOf(false) }
    var editDetails by remember { mutableStateOf(false) }

    var designation by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var qualification by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(staffId, refresh) {
        loading = true
        runCatching { container.repo.staffProfile(staffId) }
            .onSuccess { obj ->
                staff = obj
                val d = obj.obj("details") ?: JsonObject(emptyMap())
                designation = d.nonBlank("designation").orEmpty()
                department = d.nonBlank("department").orEmpty()
                qualification = d.nonBlank("qualification").orEmpty()
                contactPhone = d.nonBlank("contact_phone").orEmpty()
            }
        loading = false
    }

    val s = staff
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = { Text(s?.nonBlank("full_name") ?: "Staff Profile") },
        text = {
            if (loading) InlineLoading()
            else if (s == null) EmptyState("Staff record unlinked")
            else Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PersonAvatar(container, "staff", staffId, s.nonBlank("full_name") ?: "Staff", s.nonBlank("photo_id"), size = 54.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(s.nonBlank("staff_code") ?: "", style = MaterialTheme.typography.titleSmall)
                        Text(s.nonBlank("staff_role")?.roleLabel() ?: "", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showPhoto = true }, modifier = Modifier.weight(1f)) { Text("Manage photo") }
                    OutlinedButton(onClick = { editDetails = !editDetails }, modifier = Modifier.weight(1f)) {
                        Text(if (editDetails) "View details" else "Edit details")
                    }
                }
                if (editDetails) {
                    LabeledField("Designation", designation, { designation = it })
                    LabeledField("Department", department, { department = it })
                    LabeledField("Qualification", qualification, { qualification = it })
                    LabeledField("Contact number", contactPhone, { contactPhone = it })
                    Button(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                runCatching {
                                    container.repo.updateStaffProfile(
                                        staffId,
                                        buildJsonObject {
                                            if (designation.isNotBlank()) put("designation", designation.trim())
                                            if (department.isNotBlank()) put("department", department.trim())
                                            if (qualification.isNotBlank()) put("qualification", qualification.trim())
                                            if (contactPhone.isNotBlank()) put("contact_phone", contactPhone.trim())
                                        },
                                    )
                                }.onSuccess { editDetails = false; refresh++; onUpdated() }
                                busy = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (busy) "Saving…" else "Save profile") }
                } else {
                    InfoRow("Designation", designation.ifBlank { "—" })
                    InfoRow("Department", department.ifBlank { "—" })
                    InfoRow("Qualification", qualification.ifBlank { "—" })
                    InfoRow("Contact phone", contactPhone.ifBlank { "—" })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )

    if (showPhoto && s != null) {
        PhotoEditorDialog(
            container = container,
            kind = "staff",
            personId = staffId,
            personName = s.nonBlank("full_name") ?: "Staff",
            hasPhoto = !s.nonBlank("photo_id").isNullOrBlank(),
            currentPhotoId = s.nonBlank("photo_id"),
            onDismiss = { showPhoto = false },
            onSaved = { showPhoto = false; refresh++; onUpdated() },
        )
    }
}

@Composable
fun InvitationsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var invitations by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }
    var showInvite by remember { mutableStateOf(false) }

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
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showInvite = true },
                containerColor = palette.accent,
                contentColor = palette.onAccent,
                icon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
                text = { Text("Invite") },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = 88.dp)) {
            PageHeading("Invitations", "Sent and pending account invitations")
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                notice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }
                when {
                    loading -> InlineLoading()
                    error != null -> ErrorState(error!!, offline) { refresh++ }
                    invitations.isEmpty() -> EmptyState("No pending invitations", "All sent invitations have been accepted or expired.")
                    else -> invitations.forEach { inv ->
                        val iid = inv.string("id").orEmpty()
                        val status = inv.nonBlank("status") ?: "PENDING"
                        SurfaceCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(inv.nonBlank("email") ?: "Invited user", style = MaterialTheme.typography.titleMedium)
                                    Text("Invited as ${(inv.nonBlank("role") ?: "member").roleLabel()}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                    inv.nonBlank("created_at")?.let { Text(relativeTime(it), style = MaterialTheme.typography.labelSmall, color = palette.muted) }
                                }
                                StatusBadge(status.pretty(), positive = status == "ACCEPTED")
                            }
                            if (status in listOf("PENDING", "READY") && iid.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { scope.launch { runCatching { container.repo.resendInvitation(iid) }.onSuccess { notice = "Resent."; refresh++ } } }) { Text("Resend") }
                                    TextButton(onClick = { scope.launch { runCatching { container.repo.cancelInvitation(iid) }.onSuccess { notice = "Cancelled."; refresh++ } } }) { Text("Cancel", color = palette.dangerInk) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInvite) {
        InviteMemberDialog(container, "staff", { showInvite = false }) { msg -> showInvite = false; notice = msg; refresh++ }
    }
}

@Composable
fun CorrectionsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val canApprove = me.can("attendance.correct_approve")

    var statusFilter by remember { mutableStateOf("") }
    var reviewableOnly by remember { mutableStateOf(false) }
    var corrections by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var deciding by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusFilter, reviewableOnly, refresh) {
        loading = true
        error = null
        try {
            val q = buildMap {
                put("page_size", "50")
                if (statusFilter.isNotBlank()) put("status", statusFilter)
                if (reviewableOnly) put("reviewable", "1")
            }
            val res = container.api.get("/corrections", q).jsonObject
            corrections = res.objects("data").ifEmpty { res.objects("corrections") }
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("Attendance Corrections", "A reason, a review, and a clear audit trail.")
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (me.can("attendance.correct_request")) {
                OutlinedButton(onClick = { nav.navigate("attendance") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Request from daily register")
                }
            }
            SurfaceCard {
                val statuses = listOf("", "REQUESTED", "APPLIED", "REJECTED", "APPROVED", "CANCELLED")
                SelectField(
                    label = "Status",
                    value = statusFilter,
                    options = statuses,
                    labels = statuses.associateWith { if (it.isBlank()) "All statuses" else it.pretty() },
                    onChange = { statusFilter = it },
                )
                if (canApprove) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = reviewableOnly, onCheckedChange = { reviewableOnly = it })
                        Text("Only requests from other people", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            notice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }

            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error!!, offline) { refresh++ }
                corrections.isEmpty() -> EmptyState("No correction requests", "No requests match your filters.")
                else -> corrections.forEach { item ->
                    val cid = item.string("id").orEmpty()
                    val student = listOfNotNull(item.nonBlank("first_name"), item.nonBlank("last_name")).joinToString(" ")
                        .ifBlank { item.nonBlank("student_code") ?: item.nonBlank("student_name") ?: "Student" }
                    val st = item.nonBlank("status") ?: "PENDING"
                    val isMine = item.string("requested_by") == me.id

                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(student, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    listOfNotNull(
                                        item.nonBlank("student_code"),
                                        formatDate(item.nonBlank("attendance_date") ?: item.nonBlank("date")),
                                        item.nonBlank("current_status")?.let { "Current: ${it.pretty()}" },
                                        item.nonBlank("requested_status")?.let { "Requested: ${it.pretty()}" },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted,
                                )
                            }
                            StatusBadge(st.pretty(), positive = st in listOf("APPROVED", "APPLIED"))
                        }
                        item.nonBlank("reason")?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                        if (st == "REQUESTED" && isMine) {
                            Spacer(Modifier.height(6.dp))
                            Text("Another approver must review your request.", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                        } else if (st == "REQUESTED" && !isMine && canApprove && cid.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    enabled = !deciding,
                                    onClick = {
                                        deciding = true
                                        scope.launch {
                                            runCatching { container.repo.correctionDecision(cid, false) }
                                                .onSuccess { notice = "Correction rejected."; refresh++ }
                                                .onFailure { error = it.friendlyMessage() }
                                            deciding = false
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reject")
                                }
                                Button(
                                    enabled = !deciding,
                                    onClick = {
                                        deciding = true
                                        scope.launch {
                                            runCatching { container.repo.correctionDecision(cid, true) }
                                                .onSuccess { notice = "Correction approved."; refresh++ }
                                                .onFailure { error = it.friendlyMessage() }
                                            deciding = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Approve")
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
    val palette = MaterialTheme.brand
    val canManage = me.can("devices.manage")
    val canRead = me.can("devices.read")

    var devices by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var locations by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }

    var showClaim by remember { mutableStateOf(false) }
    var managingDevice by remember { mutableStateOf<JsonObject?>(null) }
    var configDevice by remember { mutableStateOf<JsonObject?>(null) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            devices = container.api.get("/devices").jsonObject.objects("data")
            locations = runCatching { container.repo.lookup("device_locations") }.getOrDefault(emptyList())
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
            if (canManage) {
                ExtendedFloatingActionButton(
                    onClick = { showClaim = true },
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Claim device") },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = 88.dp)) {
            PageHeading(
                title = "Your connected campus.",
                subtitle = "A live view of the readers that keep your school in sync.",
                action = {
                    TextButton(onClick = { nav.navigate("resource/device_locations") }) { Text("Locations") }
                },
            )
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = palette.accentSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Manage network settings, heartbeat tuning & reader locations here. (Initial ESP32 USB serial Wi-Fi flashing uses the desktop web browser; use this Android device directly to scan/issue NFC cards.)",
                        modifier = Modifier.padding(12.dp),
                        color = palette.accentInk,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                notice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }

                when {
                    loading -> InlineLoading()
                    error != null -> ErrorState(error!!, offline) { refresh++ }
                    devices.isEmpty() -> EmptyState("No devices configured", "Claim a pre-provisioned NFC reader above.")
                    else -> devices.forEach { dev ->
                        val online = dev.bool("online") == true
                        val status = if (online) "ONLINE" else if (dev.nonBlank("status") == "ACTIVE") "OFFLINE" else (dev.nonBlank("status") ?: "OFFLINE")
                        SurfaceCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Radio, contentDescription = null, tint = palette.accentInk)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(dev.nonBlank("name") ?: "Reader", style = MaterialTheme.typography.titleMedium)
                                    Text("${dev.nonBlank("device_code") ?: ""} · ${dev.nonBlank("location_name") ?: "No location"}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                }
                                StatusBadge(status.pretty(), positive = online)
                            }
                            Spacer(Modifier.height(8.dp))
                            InfoRow("Last seen", dev.nonBlank("last_seen_at")?.let { relativeTime(it) } ?: "Never")
                            InfoRow("Pending events", (dev.int("pending_event_count") ?: 0).toString())
                            InfoRow("Reader / clock", "${dev.nonBlank("reader_status") ?: "—"} / ${dev.nonBlank("rtc_status") ?: "—"}")
                            InfoRow("Firmware", dev.nonBlank("firmware_version") ?: "Not reported")
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (canManage) {
                                    OutlinedButton(onClick = { managingDevice = dev }, modifier = Modifier.weight(1f)) { Text("Manage") }
                                }
                                if (canRead) {
                                    OutlinedButton(onClick = { configDevice = dev }, modifier = Modifier.weight(1f)) { Text("Settings") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClaim) {
        ClaimDeviceDialog(container, locations, { showClaim = false }) { showClaim = false; notice = "Device claimed."; refresh++ }
    }
    managingDevice?.let { dev ->
        ManageDeviceDialog(container, dev, locations, { managingDevice = null }) { managingDevice = null; notice = "Device updated."; refresh++ }
    }
    configDevice?.let { dev ->
        DeviceConfigurationDialog(container, dev, canManage, { configDevice = null }) { configDevice = null; notice = "Configuration saved."; refresh++ }
    }
}

@Composable
private fun ClaimDeviceDialog(
    container: AppContainer,
    locations: List<JsonObject>,
    onDismiss: () -> Unit,
    onClaimed: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var deviceCode by remember { mutableStateOf("") }
    var claimCode by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var locationId by remember { mutableStateOf(locations.firstOrNull()?.string("id").orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Claim an NFC reader") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Device code *", deviceCode, { deviceCode = it })
                LabeledField("Claim code *", claimCode, { claimCode = it })
                LabeledField("Friendly name *", name, { name = it })
                SelectField(
                    label = "Location",
                    value = locationId,
                    options = listOf("") + locations.mapNotNull { it.string("id") },
                    labels = mapOf("" to "Unassigned") + locations.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Location") },
                    onChange = { locationId = it },
                )
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && deviceCode.isNotBlank() && claimCode.isNotBlank() && name.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.claimDevice(
                                buildJsonObject {
                                    put("device_code", deviceCode.trim())
                                    put("claim_code", claimCode.trim())
                                    put("name", name.trim())
                                    if (locationId.isNotBlank()) put("location_id", locationId)
                                },
                            )
                        }.onSuccess { onClaimed() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Claiming…" else "Claim device") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ManageDeviceDialog(
    container: AppContainer,
    device: JsonObject,
    locations: List<JsonObject>,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(device.nonBlank("name").orEmpty()) }
    var locationId by remember { mutableStateOf(device.string("location_id").orEmpty()) }
    var status by remember { mutableStateOf(device.nonBlank("status") ?: "ACTIVE") }
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Manage ${device.nonBlank("name") ?: "device"}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Device name", name, { name = it })
                SelectField(
                    label = "Location",
                    value = locationId,
                    options = listOf("") + locations.mapNotNull { it.string("id") },
                    labels = mapOf("" to "Unassigned") + locations.associate { (it.string("id") ?: "") to (it.nonBlank("name") ?: "Location") },
                    onChange = { locationId = it },
                )
                SelectField("Status", status, listOf("ACTIVE", "DISABLED", "REVOKED"), onChange = { status = it })
                LabeledField("Audit reason *", reason, { reason = it }, singleLine = false)
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && name.isNotBlank() && reason.trim().length >= 3,
                onClick = {
                    busy = true
                    scope.launch {
                        runCatching {
                            container.repo.updateDevice(
                                device.string("id").orEmpty(),
                                buildJsonObject {
                                    put("name", name.trim())
                                    if (locationId.isNotBlank()) put("location_id", locationId)
                                    put("status", status)
                                    put("reason", reason.trim())
                                },
                            )
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save changes") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun DeviceConfigurationDialog(
    container: AppContainer,
    device: JsonObject,
    canManage: Boolean,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val devId = device.string("id").orEmpty()
    val cfg = device.obj("config") ?: JsonObject(emptyMap())
    val fb = cfg.obj("feedback") ?: JsonObject(emptyMap())

    var heartbeat by remember { mutableStateOf((cfg.int("heartbeat_interval_s") ?: 60).toString()) }
    var batchEvents by remember { mutableStateOf((cfg.int("batch_max_events") ?: 50).toString()) }
    var debounce by remember { mutableStateOf((cfg.int("tap_debounce_ms") ?: 1500).toString()) }
    var led by remember { mutableStateOf((fb.int("led_brightness") ?: 80).toString()) }
    var buzzer by remember { mutableStateOf(fb.bool("buzzer") ?: true) }
    var oled by remember { mutableStateOf(fb.bool("show_result_on_oled") ?: true) }
    var reason by remember { mutableStateOf("") }
    var history by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(devId) {
        history = runCatching { container.repo.deviceConfigurations(devId).objects("data") }.getOrDefault(emptyList())
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Reader settings · ${device.nonBlank("name") ?: ""}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("Heartbeat interval (30–300 s)", heartbeat, { heartbeat = it }, keyboardType = KeyboardType.Number, enabled = canManage)
                LabeledField("Batch max events (1–50)", batchEvents, { batchEvents = it }, keyboardType = KeyboardType.Number, enabled = canManage)
                LabeledField("Tap debounce (500–10000 ms)", debounce, { debounce = it }, keyboardType = KeyboardType.Number, enabled = canManage)
                LabeledField("LED brightness (%)", led, { led = it }, keyboardType = KeyboardType.Number, enabled = canManage)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = buzzer, onCheckedChange = { buzzer = it }, enabled = canManage)
                    Text("Audible buzzer", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = oled, onCheckedChange = { oled = it }, enabled = canManage)
                    Text("Show result on OLED display", style = MaterialTheme.typography.bodySmall)
                }
                if (canManage) LabeledField("Change reason *", reason, { reason = it })
                if (history.isNotEmpty()) {
                    HorizontalDivider(color = palette.line)
                    Text("Configuration history (${history.size})", style = MaterialTheme.typography.titleSmall)
                    history.take(5).forEach { h ->
                        Text("v${h.int("version") ?: 1} · ${formatDateTime(h.nonBlank("created_at"))} · ${h.nonBlank("reason") ?: ""}", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    }
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            if (canManage) {
                Button(
                    enabled = !busy && reason.trim().length >= 3,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                container.repo.updateDevice(
                                    devId,
                                    buildJsonObject {
                                        put("name", device.nonBlank("name").orEmpty())
                                        device.string("location_id")?.let { put("location_id", it) }
                                        put("status", device.nonBlank("status") ?: "ACTIVE")
                                        put("reason", reason.trim())
                                        put("config", buildJsonObject {
                                            put("heartbeat_interval_s", heartbeat.toIntOrNull()?.coerceIn(30, 300) ?: 60)
                                            put("batch_max_events", batchEvents.toIntOrNull()?.coerceIn(1, 50) ?: 50)
                                            put("batch_max_bytes", cfg.int("batch_max_bytes") ?: 100000)
                                            put("tap_debounce_ms", debounce.toIntOrNull()?.coerceIn(500, 10000) ?: 1500)
                                            put("time_sync_interval_h", cfg.int("time_sync_interval_h") ?: 6)
                                            put("storage_warn_pct", cfg.int("storage_warn_pct") ?: 80)
                                            put("feedback", buildJsonObject {
                                                put("led_brightness", led.toIntOrNull()?.coerceIn(0, 100) ?: 80)
                                                put("buzzer", buzzer)
                                                put("show_result_on_oled", oled)
                                            })
                                        })
                                    },
                                )
                            }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) { Text(if (busy) "Saving…" else "Save tuning") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
fun ReportsScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var reports by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }
    var createKind by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(refresh) {
        loading = true
        error = null
        try {
            reports = container.repo.reports().objects("data")
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    val allowedKinds = listOfNotNull(
        if (me.can("attendance.read")) "ATTENDANCE" else null,
        if (me.can("marks.read")) "ACADEMIC" else null,
        if (me.can("fees.read")) "FEES" else null,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (allowedKinds.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { createKind = allowedKinds.first() },
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Create report") },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = 88.dp)) {
            PageHeading("School reports", "Filter attendance, academic results, and fees to generate private exports.")
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                allowedKinds.forEach { k ->
                    val desc = when (k) {
                        "ATTENDANCE" -> "Daily attendance and movement records."
                        "ACADEMIC" -> "Student marks by exam and subject."
                        else -> "Charges, payments, and balances by fee status."
                    }
                    SurfaceCard(onClick = { createKind = k }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Assessment, contentDescription = null, tint = palette.accentInk)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${k.pretty()} report", style = MaterialTheme.typography.titleMedium)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                            Text("Create ›", color = palette.accentInk, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                notice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }

                SectionTitle("Generated reports (${reports.size})")
                when {
                    loading -> InlineLoading()
                    error != null -> ErrorState(error!!, offline) { refresh++ }
                    reports.isEmpty() -> EmptyState("No reports generated yet", "Create a report above to download PDF or CSV summaries.")
                    else -> reports.forEach { r ->
                        val rid = r.string("id").orEmpty()
                        val st = r.nonBlank("status") ?: "QUEUED"
                        val fmt = r.nonBlank("format") ?: r.obj("parameters")?.nonBlank("format") ?: "PDF"
                        SurfaceCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${(r.nonBlank("kind") ?: "Report").pretty()} report", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${formatDateTime(r.nonBlank("created_at"))} · $fmt" +
                                            (r.nonBlank("date_from")?.let { " · ${formatDate(it)} – ${formatDate(r.nonBlank("date_to"))}" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.muted,
                                    )
                                    r.nonBlank("error_code")?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = palette.dangerInk) }
                                }
                                StatusBadge(st.pretty(), positive = st == "COMPLETED")
                            }
                            if (st == "COMPLETED" && rid.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    enabled = !busy,
                                    onClick = {
                                        busy = true
                                        scope.launch {
                                            runCatching {
                                                val ticket = container.repo.reportDownload(rid)
                                                val url = ticket.nonBlank("url") ?: error("Download URL unavailable.")
                                                val ext = if (fmt == "CSV") "csv" else "pdf"
                                                val mime = if (fmt == "CSV") "text/csv" else "application/pdf"
                                                container.files.downloadAndOpen(container.api, url, "vidyalayaa-report.$ext", mime)
                                                notice = "Downloaded $ext report."
                                            }.onFailure { error = it.friendlyMessage() }
                                            busy = false
                                        }
                                    },
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Download $fmt")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    createKind?.let { initialKind ->
        CreateSchoolReportDialog(
            container = container,
            initialKind = initialKind,
            allowedKinds = allowedKinds,
            csvAllowed = me.featureOn("advanced_reporting"),
            onDismiss = { createKind = null },
            onCreated = { createKind = null; notice = "Report job queued."; refresh++ },
        )
    }
}

@Composable
private fun CreateSchoolReportDialog(
    container: AppContainer,
    initialKind: String,
    allowedKinds: List<String>,
    csvAllowed: Boolean,
    onDismiss: () -> Unit,
    onCreated: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf(initialKind) }
    var classId by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("PDF") }
    var from by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1).toString()) }
    var to by remember { mutableStateOf(todayIso()) }
    var classes by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var pickFor by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        classes = runCatching { container.repo.classes() }.getOrDefault(emptyList())
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Create a school report") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectField("Report type", kind, allowedKinds, onChange = { kind = it })
                if (classes.isNotEmpty()) {
                    SelectField(
                        label = "Class filter (optional)",
                        value = classId,
                        options = listOf("") + classes.mapNotNull { it.string("id") },
                        labels = mapOf("" to "All classes") + classes.associate {
                            (it.string("id") ?: "") to "Class ${it.nonBlank("grade") ?: ""} · ${it.nonBlank("section") ?: ""}"
                        },
                        onChange = { classId = it },
                    )
                }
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
                                    put("kind", kind)
                                    if (classId.isNotBlank()) put("class_id", classId)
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
fun AuditScreen(container: AppContainer, me: Me, nav: NavHostController) {
    val palette = MaterialTheme.brand
    var auditLogs by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var total by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var inspectLog by remember { mutableStateOf<JsonObject?>(null) }

    LaunchedEffect(page, refresh) {
        loading = true
        error = null
        try {
            val res = container.api.get("/audit", mapOf("page" to page.toString(), "page_size" to "30")).jsonObject
            auditLogs = res.objects("data").ifEmpty { res.objects("audit") }
            total = res.int("total") ?: auditLogs.size
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading("A record you can rely on.", "Append-only history of important school activity.")
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error!!, offline) { refresh++ }
                auditLogs.isEmpty() -> EmptyState("No audit entries", "There is no recorded audit history.")
                else -> {
                    auditLogs.forEach { log ->
                        val action = log.nonBlank("action") ?: "UPDATE"
                        val actor = log.nonBlank("actor_type") ?: log.nonBlank("actor_name") ?: "System"
                        val entity = listOfNotNull(log.nonBlank("entity_type"), log.nonBlank("entity_id")).joinToString(" #")
                        val time = log.nonBlank("occurred_at") ?: log.nonBlank("created_at")

                        SurfaceCard(onClick = { inspectLog = log }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(action, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                time?.let { Text(relativeTime(it), style = MaterialTheme.typography.labelSmall, color = palette.muted) }
                            }
                            Text("By $actor · ${entity.ifBlank { "Record" }}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        OutlinedButton(enabled = page > 1, onClick = { page-- }) { Text("Previous") }
                        Text("Page $page · $total entries", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(enabled = page * 30 < total, onClick = { page++ }) { Text("Next") }
                    }
                }
            }
        }
    }

    inspectLog?.let { log ->
        AlertDialog(
            onDismissRequest = { inspectLog = null },
            containerColor = palette.surface,
            title = { Text(log.nonBlank("action") ?: "Audit Entry") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoRow("Actor", log.nonBlank("actor_type") ?: log.nonBlank("actor_id") ?: "—")
                    InfoRow("Entity", "${log.nonBlank("entity_type") ?: ""} ${log.nonBlank("entity_id") ?: ""}")
                    InfoRow("Time", formatDateTime(log.nonBlank("occurred_at") ?: log.nonBlank("created_at")))
                    val detailJson = log.obj("after_state")?.toString()
                        ?: log.obj("changes")?.toString()
                        ?: log.toString()
                    Surface(shape = RoundedCornerShape(10.dp), color = palette.surfaceMuted, modifier = Modifier.fillMaxWidth()) {
                        Text(detailJson, modifier = Modifier.padding(10.dp), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { inspectLog = null }) { Text("Close") } },
        )
    }
}

@Composable
fun SchoolInfoScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
    schoolId: String? = null,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<JsonObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }

    var editingProfile by remember { mutableStateOf(false) }
    var editingTimings by remember { mutableStateOf(false) }
    var assetKind by remember { mutableStateOf("LOGO") }
    var busyAsset by remember { mutableStateOf(false) }

    val assetPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            busyAsset = true
            scope.launch {
                runCatching {
                    val (bytes, name, mime) = container.files.readUri(uri, 10L * 1024L * 1024L)
                    container.repo.uploadSchoolAsset(schoolId, assetKind, bytes, name, mime)
                }.onSuccess { notice = "$assetKind uploaded."; refresh++ }
                    .onFailure { error = it.friendlyMessage() }
                busyAsset = false
            }
        }
    }

    LaunchedEffect(schoolId, refresh) {
        loading = true
        error = null
        try {
            profile = container.repo.schoolProfileFull(schoolId)
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        PageHeading(
            title = if (profile?.bool("can_delegate") == true) "School profile" else "School information",
            subtitle = "One school. Every detail, connected.",
            onBack = { nav.popBackStack() },
            action = {
                if (profile?.bool("can_edit") == true) {
                    IconButton(onClick = { editingProfile = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit school profile")
                    }
                }
            },
        )
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            notice?.let { Text(it, color = palette.accentInk, style = MaterialTheme.typography.bodySmall) }
            when {
                loading -> InlineLoading()
                error != null -> ErrorState(error!!, offline) { refresh++ }
                profile != null -> {
                    val p = profile!!
                    val schoolObj = p.obj("school") ?: p
                    val details = p.obj("details") ?: schoolObj
                    val assets = p.objects("assets")
                    val canEdit = p.bool("can_edit") == true
                    val base = if (schoolId.isNullOrBlank()) "/school-profile" else "/platform/schools/$schoolId/profile"
                    val logo = assets.firstOrNull { it.nonBlank("kind") == "LOGO" }
                    val timetableSettings = p.obj("timings") ?: p.obj("timetable")
                    val canManageTimings = p.bool("can_manage_timings") ?: canEdit

                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (logo != null) {
                                AuthorizedImage(
                                    container = container,
                                    apiPath = "$base/assets/${logo.string("id")}/file",
                                    contentDescription = "School logo",
                                    modifier = Modifier.size(64.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(schoolObj.nonBlank("name") ?: me.school?.schoolName ?: "School", style = MaterialTheme.typography.titleLarge)
                                details.nonBlank("tagline")?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.accentInk) }
                                Text("Timezone: ${schoolObj.nonBlank("timezone") ?: me.school?.timezone ?: "Asia/Kolkata"}", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                            }
                        }
                        if (canEdit) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { editingProfile = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                    modifier = Modifier.weight(1f),
                                ) { Text("Edit school profile") }
                                if (canManageTimings && timetableSettings != null) {
                                    OutlinedButton(onClick = { editingTimings = true }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Timings")
                                    }
                                }
                            }
                        }
                    }

                    // 7 Structured Sections matching profile-fields.ts
                    val sections = listOf(
                        "School identity" to listOf("motto" to "Motto", "about" to "About", "established_year" to "Established", "school_type" to "School type"),
                        "Address & contact" to listOf("address_line1" to "Address", "city" to "City", "state" to "State", "postal_code" to "Postal code", "country" to "Country", "email" to "Email", "phone" to "Phone", "website" to "Website"),
                        "Principal" to listOf("principal_name" to "Principal name", "principal_email" to "Email", "principal_phone" to "Phone", "principal_qualification" to "Qualifications"),
                        "Affiliation & recognition" to listOf("board" to "Board", "affiliation_number" to "Affiliation #", "recognition_number" to "Recognition #", "recognized_by" to "Authority", "udise_code" to "UDISE code"),
                        "Academics & office hours" to listOf("grades_offered" to "Grades offered", "medium" to "Medium", "academic_pattern" to "Curriculum", "office_hours" to "Office hours", "visiting_hours" to "Visiting hours"),
                        "Facilities & infrastructure" to listOf("infrastructure" to "Infrastructure", "accessibility" to "Accessibility", "transport_information" to "Transport"),
                        "Safety & school policies" to listOf("emergency_phone" to "Emergency phone", "emergency_instructions" to "Emergency instructions"),
                    )
                    sections.forEach { (secTitle, fields) ->
                        SurfaceCard {
                            Text(secTitle, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            fields.forEach { (k, label) ->
                                val v = details.nonBlank(k)
                                if (v != null) InfoRow(label, v)
                            }
                        }
                    }

                    // Assets gallery & upload
                    SurfaceCard {
                        Text("School logo, photos & policy documents (${assets.size})", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        if (canEdit) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.weight(1f)) {
                                    SelectField("Asset type", assetKind, listOf("LOGO", "IMAGE", "POLICY"), onChange = { assetKind = it })
                                }
                                OutlinedButton(
                                    enabled = !busyAsset,
                                    onClick = { assetPicker.launch(arrayOf("image/*", "application/pdf")) },
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (busyAsset) "Uploading…" else "Upload")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        assets.forEach { asset ->
                            val aid = asset.string("id").orEmpty()
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(asset.nonBlank("title") ?: asset.nonBlank("filename") ?: asset.nonBlank("kind") ?: "Asset", style = MaterialTheme.typography.titleSmall)
                                    Text((asset.nonBlank("kind") ?: "").pretty(), style = MaterialTheme.typography.labelSmall, color = palette.muted)
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        runCatching {
                                            val name = asset.nonBlank("title") ?: asset.nonBlank("filename") ?: "school-asset"
                                            val mime = if (name.endsWith(".pdf", true)) "application/pdf" else "image/png"
                                            container.files.downloadAndOpen(container.api, "$base/assets/$aid/file", name, mime)
                                        }
                                    }
                                }) { Icon(Icons.Filled.Download, contentDescription = "Open asset") }
                                if (canEdit && aid.isNotBlank()) {
                                    IconButton(onClick = {
                                        scope.launch {
                                            runCatching { container.repo.deleteSchoolAsset(schoolId, aid) }
                                                .onSuccess { notice = "Asset deleted."; refresh++ }
                                        }
                                    }) { Icon(Icons.Filled.Delete, contentDescription = "Delete asset", tint = palette.dangerInk) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingProfile && profile != null) {
        EditSchoolProfileDialog(
            container = container,
            schoolId = schoolId,
            profile = profile!!,
            onDismiss = { editingProfile = false },
            onSaved = { editingProfile = false; notice = "School profile updated."; refresh++ },
        )
    }

    val timingsConfig = profile?.obj("timings") ?: profile?.obj("timetable")
    if (editingTimings && timingsConfig != null) {
        val base = if (schoolId.isNullOrBlank()) "/school-profile/timings" else "/platform/schools/$schoolId/profile/timings"
        TimingFormDialog(
            container = container,
            initialConfig = timingsConfig,
            endpoint = base,
            onDismiss = { editingTimings = false },
            onSaved = { editingTimings = false; notice = "Timings saved."; refresh++ },
        )
    }
}

@Composable
private fun EditSchoolProfileDialog(
    container: AppContainer,
    schoolId: String?,
    profile: JsonObject,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val details = profile.obj("details") ?: JsonObject(emptyMap())
    val adminOrig = profile.obj("administration")
    val expectedVersion = profile.int("version") ?: 0
    val canDelegate = profile.bool("can_delegate") == true

    var schoolName by remember { mutableStateOf(profile.nonBlank("name").orEmpty()) }
    var timezone by remember { mutableStateOf(profile.nonBlank("timezone") ?: "Asia/Kolkata") }
    var locale by remember { mutableStateOf(if (profile.nonBlank("locale") == "hi-IN") "hi-IN" else "en-IN") }
    var principalEditAuthorized by remember { mutableStateOf(profile.bool("principal_edit_authorized") == true) }
    var facilitiesText by remember {
        mutableStateOf(
            (details["facilities"] as? JsonArray)
                ?.mapNotNull { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull()?.trim()?.takeIf { s -> s.isNotEmpty() } }
                ?.joinToString(", ")
                .orEmpty(),
        )
    }

    val keys = listOf(
        "tagline" to "School tagline",
        "motto" to "Motto",
        "about" to "About the school",
        "established_year" to "Established year",
        "school_type" to "School type",
        "address_line1" to "Street address",
        "address_line2" to "Address line 2",
        "locality" to "Locality",
        "city" to "City",
        "district" to "District",
        "state" to "State",
        "postal_code" to "Postal code",
        "country" to "Country",
        "email" to "School email",
        "phone" to "Official phone",
        "alternate_phone" to "Alternate phone",
        "website" to "Website",
        "principal_name" to "Principal name",
        "principal_email" to "Principal email",
        "principal_phone" to "Principal phone",
        "principal_qualification" to "Principal qualification",
        "board" to "Education board",
        "affiliation_number" to "Affiliation number",
        "recognition_number" to "Recognition number",
        "recognized_by" to "Recognized by",
        "recognition_valid_until" to "Recognition valid until (YYYY-MM-DD)",
        "udise_code" to "UDISE code",
        "grades_offered" to "Grades offered",
        "medium" to "Medium of instruction",
        "academic_pattern" to "Academic pattern",
        "office_hours" to "Office hours",
        "visiting_hours" to "Visiting hours",
        "infrastructure" to "Infrastructure details",
        "accessibility" to "Accessibility",
        "transport_information" to "Transport information",
        "emergency_phone" to "Emergency phone",
        "emergency_instructions" to "Emergency instructions",
        "policies" to "School policies",
    )
    val adminKeys = listOf(
        "management_name" to "Management / trust name",
        "management_contact_name" to "Management contact name",
        "management_email" to "Management email",
        "management_phone" to "Management phone",
        "management_address" to "Management address",
        "internal_emergency_contacts" to "Internal emergency contacts",
        "internal_policies" to "Internal policies",
    )
    var values by remember {
        mutableStateOf(keys.associate { (k, _) -> k to details.nonBlank(k).orEmpty() })
    }
    var adminValues by remember {
        mutableStateOf(adminKeys.associate { (k, _) -> k to adminOrig?.nonBlank(k).orEmpty() })
    }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = palette.surface,
        title = { Text("Edit school profile") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("School name *", schoolName, { schoolName = it })
                LabeledField("Timezone *", timezone, { timezone = it })
                SelectField("Locale", locale, listOf("en-IN", "hi-IN"), labels = mapOf("en-IN" to "English (India)", "hi-IN" to "Hindi (India)"), onChange = { locale = it })
                if (canDelegate) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Allow Principal to edit profile", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = principalEditAuthorized, onCheckedChange = { principalEditAuthorized = it })
                    }
                }
                keys.forEach { (k, lbl) ->
                    LabeledField(lbl, values[k].orEmpty(), { v -> values = values + (k to v) }, singleLine = k !in listOf("about", "infrastructure", "accessibility", "transport_information", "emergency_instructions", "policies"))
                }
                LabeledField("Facilities (comma-separated)", facilitiesText, { facilitiesText = it }, singleLine = false)
                if (adminOrig != null) {
                    HorizontalDivider(color = palette.line)
                    Text("Private administration details", style = MaterialTheme.typography.titleSmall)
                    adminKeys.forEach { (k, lbl) ->
                        LabeledField(lbl, adminValues[k].orEmpty(), { v -> adminValues = adminValues + (k to v) }, singleLine = k !in listOf("management_address", "internal_emergency_contacts", "internal_policies"))
                    }
                }
                error?.let { Text(it, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && schoolName.trim().length >= 2 && timezone.trim().isNotBlank(),
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        runCatching {
                            val facilitiesArray = buildJsonArray {
                                facilitiesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(40).forEach {
                                    add(JsonPrimitive(it.take(100)))
                                }
                            }
                            val body = buildJsonObject {
                                put("expected_version", expectedVersion)
                                put("name", schoolName.trim())
                                put("timezone", timezone.trim())
                                put("locale", locale)
                                put(
                                    "details",
                                    buildJsonObject {
                                        values.forEach { (k, v) -> put(k, v.trim()) }
                                        put("facilities", facilitiesArray)
                                    },
                                )
                                if (adminOrig != null) {
                                    put(
                                        "administration",
                                        buildJsonObject {
                                            adminValues.forEach { (k, v) -> put(k, v.trim()) }
                                        },
                                    )
                                }
                                if (canDelegate) {
                                    put("principal_edit_authorized", principalEditAuthorized)
                                }
                            }
                            container.repo.updateSchoolProfile(schoolId, body)
                        }.onSuccess { onSaved() }.onFailure { error = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) { Text(if (busy) "Saving…" else "Save profile") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
    )
}
