package com.vidyalayaa.app.ui.admin

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vidyalayaa.app.security.APP_LOCK_TIMEOUT_OPTIONS
import com.vidyalayaa.app.security.AppLockAuthMode
import com.vidyalayaa.app.security.NativeBiometricAuthenticator
import com.vidyalayaa.app.ui.legal.LegalDoc
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.BuildConfig
import com.vidyalayaa.app.data.auth.AuthFactor
import com.vidyalayaa.app.data.auth.TotpEnrollment
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.ui.auth.InlineTurnstileChallenge
import com.vidyalayaa.app.ui.auth.generateQrBitmap
import com.vidyalayaa.app.ui.components.EmptyState
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LinkRow
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.SUPPORT_EMAIL
import com.vidyalayaa.app.ui.components.StatusBadge
import com.vidyalayaa.app.ui.components.SupportContactDialog
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.roleLabel
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    container: AppContainer,
    vm: com.vidyalayaa.app.ui.state.AppViewModel,
    me: Me,
    nav: NavHostController,
) {
    val brand = MaterialTheme.brand
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by vm.dynamicColor.collectAsStateWithLifecycle()
    val role = me.role.orEmpty().lowercase(Locale.US)
    val isAdmin = role == "school_admin" || role == "principal"

    var cacheCleared by remember { mutableStateOf(false) }
    var subscription by remember { mutableStateOf<JsonObject?>(null) }
    var showSupportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isAdmin) {
        if (isAdmin) {
            subscription = runCatching { container.repo.subscription() }.getOrNull()
        }
    }

    if (showSupportDialog) {
        SupportContactDialog(
            onDismiss = { showSupportDialog = false },
            onOpenSupportRequests = if (isAdmin) {
                {
                    showSupportDialog = false
                    nav.navigate("support")
                }
            } else null,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(brand.canvas)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PageHeading(
            eyebrow = "SETTINGS",
            title = "Make it your school.",
            subtitle = "Workspace, account credentials, authenticator 2FA, sessions, and theme.",
        )

        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WORKSPACE CONNECTION",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.Bold,
                            color = brand.muted,
                        )
                        Text(
                            text = me.school?.schoolName ?: "Vidyalayaa Workspace",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.ink,
                        )
                    }
                    StatusBadge(me.role.orEmpty().roleLabel(), roleBadge = true)
                }
                Text(
                    text = "Signed in as ${me.email}. Timezone: ${me.school?.timezone ?: "Asia/Kolkata"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.muted,
                )
                if (isAdmin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { nav.navigate("school-info") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("School Info")
                        }
                        OutlinedButton(
                            onClick = { nav.navigate("exports") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("School Exports")
                        }
                    }
                }
            }
        }

        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ACCOUNT & SECURITY",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = brand.muted,
                )
                LinkRow(
                    title = "Account settings",
                    subtitle = "Update email address or password in-app",
                    onClick = { nav.navigate("account") },
                )
                HorizontalDivider(color = brand.line)
                LinkRow(
                    title = "Login sessions",
                    subtitle = "Review active devices, sign out sessions & security events",
                    onClick = { nav.navigate("security") },
                )
            }
        }

        AuthenticatorSetupCard(
            container = container,
            mfaRequired = me.securityMfaRequired,
        )

        AppLockSettingsCard(container = container)

        NotificationPrivacyCard(container = container)

        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "POLICIES & PREFERENCES",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = brand.muted,
                )
                Text(
                    text = "Review Vidyalayaa's legal notices and manage on-device storage preferences in-app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.muted,
                )
                LegalDoc.entries.forEachIndexed { index, doc ->
                    if (index > 0) HorizontalDivider(color = brand.line)
                    LinkRow(
                        title = doc.label,
                        subtitle = doc.eyebrow.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) },
                        onClick = { nav.navigate("legal/${doc.routeKey}") },
                    )
                }
            }
        }

        if (role == "school_admin") {
            SecurityPolicyPanel(container = container)
            RetentionPanel(container = container)
        }

        if (isAdmin && subscription != null) {
            val plan = subscription?.objField("plan") ?: subscription?.objField("data") ?: subscription
            val planName = plan?.strField("name").orEmpty().ifBlank { plan?.strField("plan_name").orEmpty() }.ifBlank { "School Plan" }
            val status = plan?.strField("status").orEmpty().ifBlank { "active" }
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "SCHOOL PLAN",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.Bold,
                            color = brand.muted,
                        )
                        Text(
                            text = planName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.ink,
                        )
                    }
                    StatusBadge(status)
                }
            }
        }

        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "APPEARANCE",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = brand.muted,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("light" to "Light", "dark" to "Dark", "system" to "System").forEach { (mode, label) ->
                        val selected = themeMode == mode
                        Surface(
                            color = if (selected) brand.accent else brand.surfaceMuted,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (selected) brand.accentActive else brand.line),
                            modifier = Modifier.clickable { vm.setThemeMode(mode) },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) brand.onAccent else brand.ink,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                HorizontalDivider(color = brand.line)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dynamic system color",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = brand.ink,
                        )
                        Text(
                            text = "Keep off to preserve Vidyalayaa's signature lime palette",
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.muted,
                        )
                    }
                    Switch(
                        checked = dynamicColor,
                        onCheckedChange = { vm.setDynamicColor(it) },
                    )
                }
            }
        }

        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "STORAGE & BUILD",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = brand.muted,
                )
                Text(
                    text = "Deletes cached offline records and downloads fresh campus state.",
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.muted,
                )
                OutlinedButton(
                    onClick = {
                        vm.clearCache()
                        cacheCleared = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (cacheCleared) "Local cache cleared" else "Clear local cache")
                }
                HorizontalDivider(color = brand.line)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Vidyalayaa Android v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge,
                            color = brand.ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = container.api.baseUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.muted,
                        )
                    }
                    TextButton(onClick = { showSupportDialog = true }) {
                        Text("Support")
                    }
                }
            }
        }
    }
}

@Composable
fun AccountSettingsScreen(
    container: AppContainer,
    vm: com.vidyalayaa.app.ui.state.AppViewModel,
    me: Me,
    nav: NavHostController,
) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf(me.email) }
    var pendingEmail by remember { mutableStateOf("") }
    var hasPassword by remember { mutableStateOf(true) }
    var verifiedTotpFactor by remember { mutableStateOf<AuthFactor?>(null) }

    var newEmail by remember { mutableStateOf("") }
    var emailMfaCode by remember { mutableStateOf("") }
    var emailBusy by remember { mutableStateOf(false) }
    var emailFeedback by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var reauthNonce by remember { mutableStateOf("") }
    var pwMfaCode by remember { mutableStateOf("") }
    var pwBusy by remember { mutableStateOf(false) }
    var pwFeedback by remember { mutableStateOf<String?>(null) }
    var pwError by remember { mutableStateOf<String?>(null) }

    var setupTurnstileToken by remember { mutableStateOf<String?>(null) }
    var setupChallengeKey by remember { mutableIntStateOf(0) }

    suspend fun loadAccountState() {
        loading = true
        runCatching { container.repo.accountCredentials() }.getOrNull()?.let { obj ->
            val current = obj.strField("email")
            if (current.isNotBlank()) email = current
            pendingEmail = obj.strField("pending_email")
            hasPassword = obj.boolField("has_password") ?: true
        }
        val factors = runCatching { container.auth.loadFactors() }.getOrElse { emptyList() }
        verifiedTotpFactor = factors.firstOrNull { it.type == "totp" && it.verified }
        loading = false
    }

    LaunchedEffect(me.email) {
        loadAccountState()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(brand.canvas)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PageHeading(
            eyebrow = "ACCOUNT SETTINGS",
            title = "Email & password",
            subtitle = "Manage your sign-in credentials directly in Vidyalayaa.",
            onBack = { nav.popBackStack() },
        )

        if (loading) {
            InlineLoading()
            return@Column
        }

        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, tint = brand.accentInk, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Email address",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.ink,
                    )
                }
                Text(
                    text = "Current: $email",
                    style = MaterialTheme.typography.bodyMedium,
                    color = brand.ink,
                )
                if (pendingEmail.isNotBlank()) {
                    Surface(
                        color = brand.warningSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Pending change to $pendingEmail. Open your confirmation email link inside Vidyalayaa to finish.",
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.warningInk,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = newEmail,
                    onValueChange = {
                        newEmail = it
                        emailError = null
                    },
                    label = { Text("New email address") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (verifiedTotpFactor != null) {
                    OutlinedTextField(
                        value = emailMfaCode,
                        onValueChange = { emailMfaCode = it.filter(Char::isDigit).take(6) },
                        label = { Text("6-digit authenticator code (required for MFA)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                emailError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = brand.dangerInk)
                }
                emailFeedback?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = brand.successInk)
                }
                Button(
                    onClick = {
                        val trimmed = newEmail.trim()
                        if (!trimmed.contains('@')) {
                            emailError = "Enter a valid email address."
                            return@Button
                        }
                        if (verifiedTotpFactor != null && emailMfaCode.length != 6) {
                            emailError = "Enter the 6-digit code from your authenticator app."
                            return@Button
                        }
                        scope.launch {
                            emailBusy = true
                            emailError = null
                            emailFeedback = null
                            try {
                                val factor = verifiedTotpFactor
                                if (factor != null) {
                                    val chId = container.auth.challengeMfa(factor.id)
                                    container.auth.verifyMfa(factor.id, chId, emailMfaCode)
                                }
                                container.auth.updateEmail(trimmed)
                                newEmail = ""
                                emailMfaCode = ""
                                emailFeedback = "Confirmation link sent to $trimmed."
                                loadAccountState()
                            } catch (t: Throwable) {
                                emailError = t.friendlyMessage()
                            } finally {
                                emailBusy = false
                            }
                        }
                    },
                    enabled = !emailBusy && newEmail.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = brand.accent,
                        contentColor = brand.onAccent,
                    ),
                ) {
                    if (emailBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = brand.onAccent)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Update email", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = brand.accentInk, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (hasPassword) "Change password" else "Set an account password",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.ink,
                    )
                }

                if (!hasPassword) {
                    Text(
                        text = "Your account currently signs in via Google or email verification code. Request a password setup link right here or set a password using a verification code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.muted,
                    )
                    InlineTurnstileChallenge(
                        challengeKey = setupChallengeKey,
                        onToken = { setupTurnstileToken = it },
                    )
                    OutlinedButton(
                        onClick = {
                            val token = setupTurnstileToken
                            if (token.isNullOrBlank()) {
                                pwError = "Complete the security check above first."
                                return@OutlinedButton
                            }
                            scope.launch {
                                pwBusy = true
                                pwError = null
                                pwFeedback = null
                                try {
                                    container.auth.requestPasswordReset(email, token)
                                    pwFeedback = "Password setup email sent to $email. Opening the email link will return inside the app."
                                } catch (t: Throwable) {
                                    pwError = t.friendlyMessage()
                                } finally {
                                    setupTurnstileToken = null
                                    setupChallengeKey++
                                    pwBusy = false
                                }
                            }
                        },
                        enabled = !pwBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Send password setup email")
                    }
                    HorizontalDivider(color = brand.line)
                } else {
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = {
                            currentPassword = it
                            pwError = null
                        },
                        label = { Text("Current password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        pwError = null
                    },
                    label = { Text("New password (at least 8 characters)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        pwError = null
                    },
                    label = { Text("Confirm new password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = reauthNonce,
                        onValueChange = { reauthNonce = it.trim() },
                        label = { Text("Email re-auth code (if requested)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                pwBusy = true
                                pwError = null
                                pwFeedback = null
                                try {
                                    container.auth.reauthenticate()
                                    pwFeedback = "Verification code emailed to $email."
                                } catch (t: Throwable) {
                                    pwError = t.friendlyMessage()
                                } finally {
                                    pwBusy = false
                                }
                            }
                        },
                        enabled = !pwBusy,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Send code")
                    }
                }

                if (verifiedTotpFactor != null) {
                    OutlinedTextField(
                        value = pwMfaCode,
                        onValueChange = { pwMfaCode = it.filter(Char::isDigit).take(6) },
                        label = { Text("6-digit authenticator code (MFA)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                pwError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = brand.dangerInk)
                }
                pwFeedback?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = brand.successInk)
                }

                Button(
                    onClick = {
                        if (newPassword.length < 8) {
                            pwError = "New password must be at least 8 characters."
                            return@Button
                        }
                        if (newPassword != confirmPassword) {
                            pwError = "New passwords do not match."
                            return@Button
                        }
                        if (verifiedTotpFactor != null && pwMfaCode.length != 6) {
                            pwError = "Enter your 6-digit authenticator code."
                            return@Button
                        }
                        scope.launch {
                            pwBusy = true
                            pwError = null
                            pwFeedback = null
                            try {
                                val factor = verifiedTotpFactor
                                if (factor != null) {
                                    val chId = container.auth.challengeMfa(factor.id)
                                    container.auth.verifyMfa(factor.id, chId, pwMfaCode)
                                }
                                container.auth.updatePassword(
                                    newPassword = newPassword,
                                    currentPassword = currentPassword.takeIf { it.isNotBlank() },
                                    nonce = reauthNonce.takeIf { it.isNotBlank() },
                                )
                                currentPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                                reauthNonce = ""
                                pwMfaCode = ""
                                pwFeedback = "Password updated."
                                loadAccountState()
                            } catch (t: Throwable) {
                                pwError = t.friendlyMessage()
                            } finally {
                                pwBusy = false
                            }
                        }
                    },
                    enabled = !pwBusy && newPassword.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = brand.accent,
                        contentColor = brand.onAccent,
                    ),
                ) {
                    Text(if (hasPassword) "Update password" else "Save password", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    container: AppContainer,
    vm: com.vidyalayaa.app.ui.state.AppViewModel,
    me: Me,
    nav: NavHostController,
) {
    val brand = MaterialTheme.brand
    var confirmSignOut by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }

    if (showSupportDialog) {
        SupportContactDialog(onDismiss = { showSupportDialog = false })
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out of Vidyalayaa?") },
            text = { Text("You can sign back in anytime using your email, verification code, or Google account.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmSignOut = false
                        vm.signOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = brand.dangerInk, contentColor = Color.White),
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(brand.canvas)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PageHeading(
            eyebrow = "MY PROFILE",
            title = me.fullName.ifBlank { me.email },
            subtitle = me.email,
        )

        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
            val role = me.role.orEmpty().lowercase(Locale.US)
            val staffRoles = listOf("school_admin", "principal", "teacher", "finance_staff")
            val isStaff = role in staffRoles
            var showPhotoEditor by remember { mutableStateOf(false) }
            var staffProfile by remember { mutableStateOf<JsonObject?>(null) }
            LaunchedEffect(isStaff) {
                if (isStaff) staffProfile = runCatching { container.repo.staffProfile("me") }.getOrNull()
            }
            val personKind = if (isStaff) "staff" else "student"
            val pid = staffProfile?.strField("id")?.takeIf { it.isNotBlank() } ?: me.id
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    com.vidyalayaa.app.ui.components.PersonAvatar(
                        container = container,
                        kind = personKind,
                        personId = pid,
                        name = me.fullName.ifBlank { me.email },
                        revision = staffProfile?.strField("photo_id")?.takeIf { it.isNotBlank() },
                        size = 56.dp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = me.fullName.ifBlank { "Vidyalayaa Member" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.ink,
                        )
                        Text(
                            text = me.school?.schoolName ?: "Platform Workspace",
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.muted,
                        )
                        StatusBadge(status = me.role.orEmpty().roleLabel(), roleBadge = true)
                    }
                    if (isStaff && staffProfile?.strField("id").isNullOrBlank().not()) {
                        OutlinedButton(onClick = { showPhotoEditor = true }) { Text("Photo") }
                    }
                }
                staffProfile?.objField("details")?.let { det ->
                    val summary = listOfNotNull(
                        det.strField("designation").takeIf { it.isNotBlank() },
                        det.strField("department").takeIf { it.isNotBlank() },
                        det.strField("contact_phone").takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (summary.isNotBlank()) {
                        Text(summary, style = MaterialTheme.typography.bodySmall, color = brand.muted)
                    }
                }
            }
            if (showPhotoEditor) {
                com.vidyalayaa.app.ui.components.PhotoEditorDialog(
                    container = container,
                    kind = personKind,
                    personId = pid,
                    personName = me.fullName.ifBlank { me.email },
                    hasPhoto = !staffProfile?.strField("photo_id").isNullOrBlank(),
                    currentPhotoId = staffProfile?.strField("photo_id")?.takeIf { it.isNotBlank() },
                    onDismiss = { showPhotoEditor = false },
                    onSaved = {
                        showPhotoEditor = false
                        vm.refreshMe()
                    },
                )
            }
        }

        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LinkRow(
                    title = "Account settings",
                    subtitle = "Email address, password & re-authentication",
                    onClick = { nav.navigate("account") },
                )
                HorizontalDivider(color = brand.line)
                LinkRow(
                    title = "Security & Login Sessions",
                    subtitle = "Authenticator 2FA, active devices & sign-out controls",
                    onClick = { nav.navigate("security") },
                )
                HorizontalDivider(color = brand.line)
                LinkRow(
                    title = "App Settings",
                    subtitle = "Appearance, cache & school configuration",
                    onClick = { nav.navigate("settings") },
                )
                HorizontalDivider(color = brand.line)
                LinkRow(
                    title = "Help & Support",
                    subtitle = SUPPORT_EMAIL,
                    onClick = {
                        if (me.can("users.manage")) nav.navigate("support") else showSupportDialog = true
                    },
                )
            }
        }

        Button(
            onClick = { confirmSignOut = true },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = brand.dangerInk, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Sign Out", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SecurityScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()

    var refreshKey by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var sessions by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var events by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var actionNotice by remember { mutableStateOf<String?>(null) }
    var busySessionId by remember { mutableStateOf<String?>(null) }
    var endingAll by remember { mutableStateOf(false) }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        try {
            val payload = container.repo.accountSessions()
            sessions = payload.arrObjects("data")
            events = payload.arrObjects("events")
        } catch (t: Throwable) {
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(brand.canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PageHeading(
                eyebrow = "SECURITY",
                title = "Login sessions & 2FA",
                subtitle = "Manage your authenticator app and every active device.",
                onBack = { nav.popBackStack() },
                action = {
                    IconButton(onClick = { refreshKey++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = brand.muted)
                    }
                },
            )
        }

        item {
            AuthenticatorSetupCard(
                container = container,
                mfaRequired = me.securityMfaRequired,
            )
        }

        item {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE LOGIN SESSIONS",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.Bold,
                                color = brand.muted,
                            )
                            Text(
                                text = "${sessions.size} device${if (sessions.size == 1) "" else "s"} connected",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = brand.ink,
                            )
                        }
                        if (sessions.count { it.boolField("is_current") != true } > 0) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        endingAll = true
                                        actionNotice = null
                                        try {
                                            container.repo.endOtherSessions()
                                            actionNotice = "Signed out of all other devices."
                                            refreshKey++
                                        } catch (t: Throwable) {
                                            error = t.friendlyMessage()
                                        } finally {
                                            endingAll = false
                                        }
                                    }
                                },
                                enabled = !endingAll,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("Log out others")
                            }
                        }
                    }

                    actionNotice?.let {
                        Surface(
                            color = brand.successSoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = brand.successInk,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    when {
                        loading && sessions.isEmpty() -> InlineLoading()
                        error != null && sessions.isEmpty() -> ErrorState(error = error!!, onRetry = { refreshKey++ })
                        sessions.isEmpty() -> Text(
                            text = "No tracked login sessions returned.",
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.muted,
                        )
                        else -> {
                            sessions.forEachIndexed { index, session ->
                                if (index > 0) HorizontalDivider(color = brand.line)
                                val id = session.strField("id")
                                val device = session.strField("device").ifBlank { "Device" }
                                val browser = session.strField("browser")
                                val ip = session.strField("ip_address")
                                val location = session.strField("location")
                                val lastActive = session.strField("last_active_at").ifBlank { session.strField("login_at") }
                                val isCurrent = session.boolField("is_current") == true

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isCurrent) brand.accentSoft else brand.surfaceMuted),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.LaptopMac,
                                            contentDescription = null,
                                            tint = if (isCurrent) brand.accentInk else brand.muted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = listOfNotNull(
                                                    device.takeIf { it.isNotBlank() },
                                                    browser.takeIf { it.isNotBlank() },
                                                ).joinToString(" · "),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = brand.ink,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (isCurrent) {
                                                StatusBadge("Current")
                                            }
                                        }
                                        val meta = listOfNotNull(
                                            location.takeIf { it.isNotBlank() },
                                            ip.takeIf { it.isNotBlank() },
                                            lastActive.takeIf { it.isNotBlank() }?.take(16)?.replace('T', ' '),
                                        ).joinToString(" · ")
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = brand.muted,
                                            )
                                        }
                                    }
                                    if (!isCurrent && id.isNotBlank()) {
                                        IconButton(
                                            enabled = busySessionId == null,
                                            onClick = {
                                                scope.launch {
                                                    busySessionId = id
                                                    try {
                                                        container.repo.endSession(id)
                                                        actionNotice = "Ended session."
                                                        refreshKey++
                                                    } catch (t: Throwable) {
                                                        error = t.friendlyMessage()
                                                    } finally {
                                                        busySessionId = null
                                                    }
                                                }
                                            },
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "End session",
                                                tint = brand.dangerInk,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (events.isNotEmpty()) {
            item {
                SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "RECENT SECURITY ACTIVITY",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.Bold,
                            color = brand.muted,
                        )
                        events.take(8).forEachIndexed { idx, ev ->
                            if (idx > 0) HorizontalDivider(color = brand.line)
                            val kind = ev.strField("kind").replace('_', ' ').ifBlank { "Security event" }
                            val createdAt = ev.strField("created_at").take(16).replace('T', ' ')
                            val unfamiliar = ev.boolField("unfamiliar_network") == true
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = kind.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = brand.ink,
                                    )
                                    if (createdAt.isNotBlank()) {
                                        Text(
                                            text = createdAt,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = brand.muted,
                                        )
                                    }
                                }
                                StatusBadge(if (unfamiliar) "Unfamiliar IP" else "Verified")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuthenticatorSetupCard(
    container: AppContainer,
    mfaRequired: Boolean,
) {
    val brand = MaterialTheme.brand
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var factors by remember { mutableStateOf<List<AuthFactor>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var enrollment by remember { mutableStateOf<TotpEnrollment?>(null) }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    suspend fun reloadFactors() {
        loading = true
        factors = runCatching { container.auth.loadFactors() }.getOrElse { emptyList() }
        loading = false
    }

    LaunchedEffect(Unit) { reloadFactors() }

    val verifiedFactors = factors.filter { it.type == "totp" && it.verified }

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
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = brand.accentInk, modifier = Modifier.size(18.dp))
                    Column {
                        Text(
                            text = "Authenticator app (2FA)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.ink,
                        )
                        Text(
                            text = if (mfaRequired) "Required by school security policy" else "Extra verification for sensitive actions",
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.muted,
                        )
                    }
                }
                StatusBadge(
                    status = when {
                        verifiedFactors.isNotEmpty() -> "Enabled"
                        mfaRequired -> "Required"
                        else -> "Optional"
                    },
                )
            }

            if (loading) {
                InlineLoading()
            } else {
                verifiedFactors.forEach { factor ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(brand.surfaceMuted)
                            .border(1.dp, brand.line, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = brand.successInk, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    text = factor.name.ifBlank { "Authenticator App" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = brand.ink,
                                )
                                Text(
                                    text = "Verified TOTP factor",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.muted,
                                )
                            }
                        }
                        if (!mfaRequired || verifiedFactors.size > 1) {
                            TextButton(
                                enabled = !busy,
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        error = null
                                        try {
                                            container.auth.unenrollFactor(factor.id)
                                            statusMessage = "Authenticator removed."
                                            reloadFactors()
                                        } catch (t: Throwable) {
                                            error = t.friendlyMessage()
                                        } finally {
                                            busy = false
                                        }
                                    }
                                },
                            ) {
                                Text("Remove", color = brand.dangerInk)
                            }
                        }
                    }
                }

                val activeEnroll = enrollment
                if (activeEnroll == null && verifiedFactors.isEmpty()) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                busy = true
                                error = null
                                statusMessage = null
                                try {
                                    enrollment = container.auth.enrollTotp()
                                } catch (t: Throwable) {
                                    error = t.friendlyMessage()
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        enabled = !busy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Set up authenticator app")
                    }
                }

                if (activeEnroll != null) {
                    val qrBitmap = remember(activeEnroll.uri) {
                        generateQrBitmap(activeEnroll.uri, 420)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(brand.surfaceMuted)
                            .border(1.dp, brand.line, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Scan QR code in Google Authenticator, 1Password, or Authy",
                            style = MaterialTheme.typography.labelLarge,
                            color = brand.ink,
                        )
                        if (qrBitmap != null) {
                            Surface(color = Color.White, shape = RoundedCornerShape(12.dp)) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Authenticator QR Code",
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(170.dp),
                                )
                            }
                        }
                        if (activeEnroll.secret.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(brand.surface)
                                    .border(1.dp, brand.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Setup key", activeEnroll.secret))
                                        statusMessage = "Setup key copied."
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = activeEnroll.secret,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy key", modifier = Modifier.size(16.dp), tint = brand.muted)
                            }
                        }
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it.filter(Char::isDigit).take(6) },
                            label = { Text("Enter 6-digit verification code") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    enrollment = null
                                    code = ""
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        error = null
                                        try {
                                            val chId = container.auth.challengeMfa(activeEnroll.factorId)
                                            container.auth.verifyMfa(activeEnroll.factorId, chId, code)
                                            enrollment = null
                                            code = ""
                                            statusMessage = "Authenticator enabled."
                                            reloadFactors()
                                        } catch (t: Throwable) {
                                            error = t.friendlyMessage()
                                        } finally {
                                            busy = false
                                        }
                                    }
                                },
                                enabled = !busy && code.length == 6,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Verify & Enable", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = brand.dangerInk)
            }
            statusMessage?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = brand.successInk)
            }
        }
    }
}

@Composable
fun SupportScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
) {
    val brand = MaterialTheme.brand
    val context = LocalContext.current
    val canManageUsers = me.can("users.manage")
    var supportData by remember { mutableStateOf<JsonObject?>(null) }
    var loading by remember { mutableStateOf(canManageUsers) }
    var error by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var showContactDialog by remember { mutableStateOf(false) }

    if (showContactDialog) {
        SupportContactDialog(onDismiss = { showContactDialog = false })
    }

    LaunchedEffect(refresh, canManageUsers) {
        if (!canManageUsers) {
            supportData = null
            loading = false
            error = null
            return@LaunchedEffect
        }
        loading = true
        error = null
        try {
            supportData = container.repo.supportAccess()
        } catch (e: Throwable) {
            offline = e.isOffline()
            error = e.friendlyMessage()
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(brand.canvas)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PageHeading(
            eyebrow = "HELP & SUPPORT",
            title = "A little help goes a long way.",
            subtitle = "Reach Vidyalayaa support or review delegated access grants.",
            onBack = { nav.popBackStack() },
        )

        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(brand.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = brand.accentInk)
                    }
                    Column {
                        Text(
                            text = "Vidyalayaa Support Desk",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.ink,
                        )
                        Text(
                            text = SUPPORT_EMAIL,
                            style = MaterialTheme.typography.bodyMedium,
                            color = brand.accentInk,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                Text(
                    text = "Hours: Monday – Saturday, 8:00 AM – 6:00 PM IST. Contact our support team directly by email without leaving your workflow.",
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.muted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showContactDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                    ) {
                        Text("Contact options", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$SUPPORT_EMAIL")),
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Email support")
                    }
                }
            }
        }

        when {
            loading -> InlineLoading()
            error != null -> ErrorState(error = error!!, offline = offline, onRetry = { refresh++ })
            else -> {
                if (canManageUsers) {
                    var showRequestTicket by remember { mutableStateOf(false) }
                    var ticketSubj by remember { mutableStateOf("") }
                    var ticketCat by remember { mutableStateOf("ACCOUNT") }
                    var ticketDesc by remember { mutableStateOf("") }
                    var ticketBusy by remember { mutableStateOf(false) }
                    var ticketErr by remember { mutableStateOf<String?>(null) }
                    var tickets by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
                    val ticketScope = rememberCoroutineScope()

                    LaunchedEffect(refresh) {
                        tickets = runCatching { container.repo.supportRequests().arrObjects("data") }.getOrDefault(emptyList())
                    }

                    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "SUPPORT TICKETS",
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.muted,
                                )
                                OutlinedButton(onClick = { showRequestTicket = true }) { Text("New request") }
                            }
                            if (tickets.isEmpty()) {
                                Text("No support requests submitted.", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                            } else {
                                tickets.forEachIndexed { idx, t ->
                                    if (idx > 0) HorizontalDivider(color = brand.line)
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(t.strField("subject").ifBlank { "Support Request" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                            StatusBadge(t.strField("status").ifBlank { "OPEN" })
                                        }
                                        t.strField("response").takeIf { it.isNotBlank() }?.let {
                                            Text("Response: $it", style = MaterialTheme.typography.bodySmall, color = brand.accentInk)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showRequestTicket) {
                        AlertDialog(
                            onDismissRequest = { if (!ticketBusy) showRequestTicket = false },
                            containerColor = brand.surface,
                            title = { Text("New support request") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    com.vidyalayaa.app.ui.resources.SelectField("Category", ticketCat, listOf("ACCOUNT", "BILLING", "DEVICE", "OTHER"), onChange = { ticketCat = it })
                                    com.vidyalayaa.app.ui.components.LabeledField("Subject *", ticketSubj, { ticketSubj = it })
                                    com.vidyalayaa.app.ui.components.LabeledField("Description *", ticketDesc, { ticketDesc = it }, singleLine = false)
                                    ticketErr?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = brand.dangerInk) }
                                }
                            },
                            confirmButton = {
                                Button(
                                    enabled = !ticketBusy && ticketSubj.isNotBlank() && ticketDesc.isNotBlank(),
                                    onClick = {
                                        ticketBusy = true
                                        ticketScope.launch {
                                            runCatching {
                                                container.repo.createSupportRequest(
                                                    kotlinx.serialization.json.buildJsonObject {
                                                        put("subject", JsonPrimitive(ticketSubj.trim()))
                                                        put("category", JsonPrimitive(ticketCat))
                                                        put("description", JsonPrimitive(ticketDesc.trim()))
                                                    },
                                                )
                                            }.onSuccess { showRequestTicket = false; ticketSubj = ""; ticketDesc = ""; refresh++ }
                                                .onFailure { ticketErr = it.friendlyMessage() }
                                            ticketBusy = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                                ) { Text(if (ticketBusy) "Submitting…" else "Submit") }
                            },
                            dismissButton = { TextButton(enabled = !ticketBusy, onClick = { showRequestTicket = false }) { Text("Cancel") } },
                        )
                    }

                    val grants = supportData?.arrObjects("data") ?: emptyList()
                    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "SUPPORT ACCESS GRANTS",
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.Bold,
                                color = brand.muted,
                            )
                            Text(
                                text = "Temporary delegated read-only diagnostics requested or approved for your campus.",
                                style = MaterialTheme.typography.bodySmall,
                                color = brand.muted,
                            )
                            if (grants.isEmpty()) {
                                Text(
                                    text = "No support access grants on record.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.muted,
                                )
                            } else {
                                grants.forEachIndexed { idx, grant ->
                                    if (idx > 0) HorizontalDivider(color = brand.line)
                                    val gid = grant.strField("id")
                                    val reason = grant.strField("reason").ifBlank { "Diagnostics" }
                                    val approved = grant.strField("approved_by").isNotBlank()
                                    val revoked = grant.strField("revoked_at").isNotBlank()
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = reason,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = brand.ink,
                                                modifier = Modifier.weight(1f),
                                            )
                                            StatusBadge(if (revoked) "REVOKED" else if (approved) "ACTIVE" else "PENDING")
                                        }
                                        if (!revoked && gid.isNotBlank()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(onClick = { ticketScope.launch { runCatching { container.repo.supportGrantDecision(gid, false) }; refresh++ } }) {
                                                    Text("Revoke")
                                                }
                                                if (!approved) {
                                                    Button(
                                                        onClick = { ticketScope.launch { runCatching { container.repo.supportGrantDecision(gid, true) }; refresh++ } },
                                                        colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                                                    ) { Text("Approve") }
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
        }
    }
}

@Composable
fun SchoolExportsScreen(
    container: AppContainer,
    me: Me,
    nav: NavHostController,
) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()

    var refreshKey by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var exports by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var format by remember { mutableStateOf("csv") }
    var reason by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        try {
            val res = container.repo.exports(1)
            exports = res.arrObjects("data")
        } catch (t: Throwable) {
            error = t.friendlyMessage()
        } finally {
            loading = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(brand.canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PageHeading(
                eyebrow = "OPERATIONS",
                title = "School exports",
                subtitle = "Generate audited CSV or JSON exports of campus records.",
                onBack = { nav.popBackStack() },
                action = {
                    IconButton(onClick = { refreshKey++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = brand.muted)
                    }
                },
            )
        }

        item {
            SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "REQUEST NEW EXPORT",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold,
                        color = brand.muted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("csv" to "CSV Archive", "json" to "JSON Bundle").forEach { (id, label) ->
                            val selected = format == id
                            Surface(
                                color = if (selected) brand.accent else brand.surfaceMuted,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, if (selected) brand.accentActive else brand.line),
                                modifier = Modifier.clickable { format = id },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) brand.onAccent else brand.ink,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Audit reason (e.g. Term archive)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    feedback?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = brand.successInk)
                    }
                    Button(
                        onClick = {
                            if (reason.isBlank()) return@Button
                            scope.launch {
                                submitting = true
                                error = null
                                feedback = null
                                try {
                                    container.repo.createExport(format, reason.trim())
                                    reason = ""
                                    feedback = "Export job queued."
                                    refreshKey++
                                } catch (t: Throwable) {
                                    error = t.friendlyMessage()
                                } finally {
                                    submitting = false
                                }
                            }
                        },
                        enabled = !submitting && reason.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create export", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        when {
            loading && exports.isEmpty() -> item { InlineLoading() }
            error != null && exports.isEmpty() -> item { ErrorState(error = error!!, onRetry = { refreshKey++ }) }
            exports.isEmpty() -> item {
                EmptyState(
                    title = "No exports requested",
                    message = "Create an audited export above to archive attendance, students, or fee data.",
                )
            }
            else -> {
                items(exports) { job ->
                    val jid = job.strField("id")
                    val ready = job.strField("status").equals("COMPLETED", ignoreCase = true)
                    var showFiles by remember { mutableStateOf(false) }
                    SurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = if (ready && jid.isNotBlank()) ({ showFiles = true }) else null,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = job.strField("reason").ifBlank { "School Export" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = brand.ink,
                                )
                                val meta = listOfNotNull(
                                    job.strField("format").uppercase(Locale.US).takeIf { it.isNotBlank() },
                                    job.strField("created_at").take(16).replace('T', ' ').takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(meta, style = MaterialTheme.typography.bodySmall, color = brand.muted)
                                }
                            }
                            StatusBadge(job.strField("status").ifBlank { "pending" })
                        }
                    }
                    if (showFiles) {
                        ExportFilesDialog(container, jid) { showFiles = false }
                    }
                }
            }
        }
        item {
            OffboardingRequestsCard(container = container)
        }
    }
}

@Composable
private fun ExportFilesDialog(container: AppContainer, exportId: String, onDismiss: () -> Unit) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(exportId) {
        loading = true
        runCatching { container.repo.exportFiles(exportId) }
            .onSuccess { obj -> files = obj.arrObjects("files") }
            .onFailure { err = it.friendlyMessage() }
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = brand.surface,
        title = { Text("Export files") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    loading -> InlineLoading()
                    err != null -> ErrorState(err!!) {}
                    files.isEmpty() -> Text("No files listed.", style = MaterialTheme.typography.bodySmall)
                    else -> files.forEach { f ->
                        val fname = f.strField("name").ifBlank { "export-part" }
                        val sha = f.strField("sha256")
                        val url = f.strField("url")
                        SurfaceCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(fname, style = MaterialTheme.typography.titleSmall)
                                    if (sha.isNotBlank()) Text("SHA-256: ${sha.take(16)}…", style = MaterialTheme.typography.labelSmall, color = brand.muted)
                                }
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        runCatching {
                                            val mime = if (fname.endsWith(".csv", true)) "text/csv" else "application/json"
                                            container.files.downloadAndOpen(container.api, url, fname, mime)
                                        }.onFailure { err = it.friendlyMessage() }
                                    }
                                }) { Text("Download") }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun OffboardingRequestsCard(container: AppContainer) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var selected by remember { mutableStateOf<JsonObject?>(null) }
    var policyRef by remember { mutableStateOf("") }
    var approve by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(refresh) {
        rows = runCatching { container.repo.offboardingList().arrObjects("data") }.getOrDefault(emptyList())
    }
    if (rows.isEmpty()) return

    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("SCHOOL CLOSURE REQUESTS", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold, color = brand.muted)
            rows.forEach { r ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.strField("policy_ref").ifBlank { "Offboarding Request" }, style = MaterialTheme.typography.titleSmall)
                        Text("Status: ${r.strField("status")} · Export until ${r.strField("export_until").take(10)}", style = MaterialTheme.typography.bodySmall, color = brand.muted)
                    }
                    if (r.strField("status") in listOf("REQUESTED", "APPROVED") && r.boolField("permanent") != true) {
                        OutlinedButton(onClick = { selected = r; policyRef = r.strField("policy_ref"); approve = false }) { Text("Review") }
                    }
                }
            }
        }
    }

    selected?.let { r ->
        AlertDialog(
            onDismissRequest = { if (!busy) selected = null },
            containerColor = brand.surface,
            title = { Text("School closure decision") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.vidyalayaa.app.ui.components.LabeledField("Policy reference", policyRef, { policyRef = it })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked = approve, onCheckedChange = { approve = it })
                        Text("Approve school closure request", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                container.repo.approveOffboarding(
                                    r.strField("id"),
                                    kotlinx.serialization.json.buildJsonObject {
                                        put("approve", JsonPrimitive(approve))
                                        put("policy_ref", JsonPrimitive(policyRef.trim()))
                                    },
                                )
                            }.onSuccess { selected = null; refresh++ }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                ) { Text("Submit decision") }
            },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Cancel") } },
        )
    }
}

private tailrec fun Context.findFragmentHost(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentHost()
    else -> null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppLockSettingsCard(container: AppContainer) {
    val brand = MaterialTheme.brand
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = remember(context) { context.findFragmentHost() }
    val lockState by container.appLock.state.collectAsStateWithLifecycle()
    var statusError by remember { mutableStateOf<String?>(null) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(Unit) {
        container.appLock.refreshSupport()
    }

    val credentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            statusError = null
            pendingAction?.invoke()
        } else {
            statusError = "Verification cancelled. App Lock settings were not changed."
        }
        pendingAction = null
    }

    fun verifyAndApply(action: () -> Unit) {
        val host = activity ?: run {
            statusError = "Unable to verify device identity."
            return
        }
        statusError = null
        pendingAction = action
        NativeBiometricAuthenticator.authenticate(
            activity = host,
            mode = lockState.authMode,
            title = "Confirm App Lock change",
            subtitle = "Verify your identity to update App Lock settings",
            onSuccess = {
                statusError = null
                action()
                pendingAction = null
            },
            onLaunchDeviceCredentialFallback = { intent ->
                credentialLauncher.launch(intent)
            },
            onError = { msg ->
                statusError = msg
                pendingAction = null
            },
            onCancelled = {
                statusError = "Verification cancelled."
                pendingAction = null
            },
        )
    }

    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "SECURITY & PRIVACY · APP LOCK",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold,
                        color = brand.muted,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "App Lock",
                        style = MaterialTheme.typography.titleSmall,
                        color = brand.ink,
                    )
                    Text(
                        text = if (lockState.support.anySupported) {
                            "Lock Vidyalayaa with biometrics or your phone's screen lock. Keeps your session signed in."
                        } else {
                            "Set up a fingerprint, face unlock, PIN, pattern, or password in Android Settings to use App Lock."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.muted,
                    )
                }
                Switch(
                    checked = lockState.enabled,
                    enabled = lockState.support.anySupported,
                    onCheckedChange = { checked ->
                        verifyAndApply {
                            if (checked && lockState.authMode == AppLockAuthMode.BIOMETRIC_ONLY && !lockState.support.biometricAvailable) {
                                container.appLock.setAuthMode(AppLockAuthMode.DEVICE_CREDENTIAL)
                            }
                            container.appLock.setEnabled(checked)
                        }
                    },
                )
            }

            statusError?.let { msg ->
                Text(msg, style = MaterialTheme.typography.bodySmall, color = brand.dangerInk)
            }

            if (lockState.enabled && lockState.support.anySupported) {
                HorizontalDivider(color = brand.line)

                val supportedModes = buildList {
                    if (lockState.support.biometricAvailable && lockState.support.deviceCredentialAvailable) {
                        add(AppLockAuthMode.BIOMETRIC_AND_CREDENTIAL)
                    }
                    if (lockState.support.biometricAvailable) {
                        add(AppLockAuthMode.BIOMETRIC_ONLY)
                    }
                    if (lockState.support.deviceCredentialAvailable) {
                        add(AppLockAuthMode.DEVICE_CREDENTIAL)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Authentication method",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = brand.ink,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        supportedModes.forEach { mode ->
                            val selected = lockState.authMode == mode
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) brand.accent.copy(alpha = 0.16f) else brand.surface,
                                border = BorderStroke(1.dp, if (selected) brand.accentInk else brand.line),
                                modifier = Modifier.clickable {
                                    if (!selected) {
                                        verifyAndApply { container.appLock.setAuthMode(mode) }
                                    }
                                },
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) brand.accentInk else brand.ink,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Relock timeout",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = brand.ink,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        APP_LOCK_TIMEOUT_OPTIONS.forEach { option ->
                            val selected = lockState.timeoutSeconds == option.seconds
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) brand.accent.copy(alpha = 0.16f) else brand.surface,
                                border = BorderStroke(1.dp, if (selected) brand.accentInk else brand.line),
                                modifier = Modifier.clickable {
                                    if (!selected) {
                                        container.appLock.setTimeoutSeconds(option.seconds)
                                    }
                                },
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) brand.accentInk else brand.ink,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPrivacyCard(container: AppContainer) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var hideDetails by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { container.repo.profilePreferences().boolField("no_names_on_lock_screen") }
            .onSuccess { if (it != null) hideDetails = it }
    }

    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NOTIFICATION PRIVACY", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold, color = brand.muted)
                Spacer(Modifier.height(4.dp))
                Text("Hide school details on lock screen", style = MaterialTheme.typography.titleSmall, color = brand.ink)
                Text("Open Vidyalayaa to read full messages.", style = MaterialTheme.typography.bodySmall, color = brand.muted)
            }
            Switch(
                checked = hideDetails,
                enabled = !busy,
                onCheckedChange = { checked ->
                    busy = true
                    hideDetails = checked
                    scope.launch {
                        runCatching {
                            container.repo.updateProfilePreferences(
                                kotlinx.serialization.json.buildJsonObject { put("no_names_on_lock_screen", JsonPrimitive(checked)) },
                            )
                        }
                        busy = false
                    }
                },
            )
        }
    }
}

@Composable
private fun SecurityPolicyPanel(container: AppContainer) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    val controls = listOf(
        "require_privileged_mfa" to "Require MFA for Admins & Principals",
        "mfa_teachers" to "Require MFA for Teachers",
        "mfa_finance_staff" to "Require MFA for Finance Staff",
        "step_up_sensitive" to "Require step-up verification for sensitive changes",
        "student_login_enabled" to "Allow student login",
        "parent_login_enabled" to "Allow parent login",
        "new_login_alerts" to "New login alerts",
        "suspicious_login_alerts" to "Suspicious login alerts",
    )
    var state by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var policyRef by remember { mutableStateOf("") }
    var deviceOfflineMinutes by remember { mutableStateOf("3") }
    var idleTimeoutMinutes by remember { mutableStateOf("") }
    var approvalDetails by remember { mutableStateOf("") }
    var confirmEnforcement by remember { mutableStateOf(false) }
    var expectedVersion by remember { mutableStateOf<Int?>(null) }
    var reloadPolicy by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reloadPolicy) {
        runCatching { container.repo.securityPolicy() }.onSuccess { p ->
            state = controls.associate { (k, _) -> k to (p.boolField(k) ?: (k == "student_login_enabled" || k == "parent_login_enabled" || k == "require_privileged_mfa" || k == "new_login_alerts")) }
            policyRef = p.strField("policy_ref")
            deviceOfflineMinutes = (p["device_offline_minutes"] as? JsonPrimitive)?.contentOrNull ?: "3"
            idleTimeoutMinutes = (p["idle_timeout_minutes"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            approvalDetails = p.strField("approval_details")
            expectedVersion = (p["version"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
        }
    }
    if (state.isEmpty()) return

    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("SCHOOL SECURITY POLICY", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold, color = brand.muted)
            controls.forEach { (k, label) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = state[k] == true, onCheckedChange = { c -> state = state + (k to c) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.vidyalayaa.app.ui.components.LabeledField(
                    label = "Device offline alert (min 1–60) *",
                    value = deviceOfflineMinutes,
                    onValueChange = { deviceOfflineMinutes = it },
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
                com.vidyalayaa.app.ui.components.LabeledField(
                    label = "Idle timeout (min 5–240)",
                    value = idleTimeoutMinutes,
                    onValueChange = { idleTimeoutMinutes = it },
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
            }
            com.vidyalayaa.app.ui.components.LabeledField("Policy reference * (min 5 chars)", policyRef, { policyRef = it })
            com.vidyalayaa.app.ui.components.LabeledField("Approval notes (optional)", approvalDetails, { approvalDetails = it }, singleLine = false)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Confirm immediate enforcement changes", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Switch(checked = confirmEnforcement, onCheckedChange = { confirmEnforcement = it })
            }
            notice?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = brand.successInk) }
            saveError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = brand.dangerInk) }
            Button(
                enabled = !busy && policyRef.trim().length >= 5,
                onClick = {
                    val offlineMin = deviceOfflineMinutes.trim().toIntOrNull()
                    if (offlineMin == null || offlineMin !in 1..60) {
                        saveError = "Device offline minutes must be between 1 and 60."
                        return@Button
                    }
                    val idleMin = idleTimeoutMinutes.trim().takeIf { it.isNotEmpty() }?.let { raw ->
                        raw.toIntOrNull()?.takeIf { it in 5..240 } ?: run {
                            saveError = "Idle timeout must be blank or between 5 and 240 minutes."
                            return@Button
                        }
                    }
                    busy = true
                    notice = null
                    saveError = null
                    scope.launch {
                        runCatching {
                            container.repo.updateSecurityPolicy(
                                kotlinx.serialization.json.buildJsonObject {
                                    state.forEach { (k, v) -> put(k, JsonPrimitive(v)) }
                                    put("device_offline_minutes", JsonPrimitive(offlineMin))
                                    put("policy_ref", JsonPrimitive(policyRef.trim()))
                                    if (idleMin == null) put("idle_timeout_minutes", kotlinx.serialization.json.JsonNull)
                                    else put("idle_timeout_minutes", JsonPrimitive(idleMin))
                                    if (approvalDetails.isNotBlank()) put("approval_details", JsonPrimitive(approvalDetails.trim()))
                                    if (confirmEnforcement) put("confirm_enforcement", JsonPrimitive(true))
                                    expectedVersion?.let { put("expected_version", JsonPrimitive(it)) }
                                },
                            )
                        }.onSuccess {
                            notice = "Security policy saved."
                            confirmEnforcement = false
                            reloadPolicy++
                        }.onFailure { saveError = it.friendlyMessage() }
                        busy = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (busy) "Saving…" else "Save security policy") }
        }
    }
}

@Composable
private fun RetentionPanel(container: AppContainer) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var policyRef by remember { mutableStateOf("") }
    var reportDays by remember { mutableStateOf("90") }
    var notifDays by remember { mutableStateOf("30") }
    var planCap by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching { container.repo.retentionPolicy() }.onSuccess { res ->
            planCap = (res["plan_report_days"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
            res.objField("policy")?.let { p ->
                policyRef = p.strField("policy_ref")
                reportDays = (p["report_days"] as? JsonPrimitive)?.contentOrNull ?: "90"
                notifDays = (p["notification_days"] as? JsonPrimitive)?.contentOrNull ?: "30"
            }
        }
    }

    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("RETENTION POLICY", style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold, color = brand.muted)
            Text("Cleanup applies to generated PDFs and completed notification history.${planCap?.let { " Plan report cap: $it days." } ?: ""}", style = MaterialTheme.typography.bodySmall, color = brand.muted)
            com.vidyalayaa.app.ui.components.LabeledField("Approved policy reference", policyRef, { policyRef = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.vidyalayaa.app.ui.components.LabeledField("Report days", reportDays, { reportDays = it }, modifier = Modifier.weight(1f))
                com.vidyalayaa.app.ui.components.LabeledField("Notification days", notifDays, { notifDays = it }, modifier = Modifier.weight(1f))
            }
            notice?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = brand.successInk) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy && policyRef.isNotBlank(),
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                container.repo.updateRetentionPolicy(
                                    kotlinx.serialization.json.buildJsonObject {
                                        put("policy_ref", JsonPrimitive(policyRef.trim()))
                                        put("report_days", JsonPrimitive(reportDays.toIntOrNull() ?: 90))
                                        put("notification_days", JsonPrimitive(notifDays.toIntOrNull() ?: 30))
                                    },
                                )
                            }.onSuccess { notice = "Retention policy updated." }.onFailure { notice = it.friendlyMessage() }
                            busy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
                    modifier = Modifier.weight(1f),
                ) { Text("Save retention") }
                OutlinedButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching { container.repo.deleteRetentionOverride() }.onSuccess { notice = "Automatic cleanup disabled." }
                            busy = false
                        }
                    },
                ) { Text("Disable") }
            }
        }
    }
}

private fun JsonObject.strField(key: String): String =
    (this[key] as? JsonPrimitive)?.contentOrNull ?: ""

private fun JsonObject.boolField(key: String): Boolean? =
    (this[key] as? JsonPrimitive)?.booleanOrNull

private fun JsonObject.objField(key: String): JsonObject? =
    this[key] as? JsonObject

private fun JsonObject.arrObjects(key: String): List<JsonObject> =
    (this[key] as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()
