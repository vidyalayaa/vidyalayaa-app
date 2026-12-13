package com.vidyalayaa.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.ui.auth.AppLockScreen
import com.vidyalayaa.app.ui.auth.AuthenticatorEnrollScreen
import com.vidyalayaa.app.ui.auth.BootErrorScreen
import com.vidyalayaa.app.ui.auth.BootScreen
import com.vidyalayaa.app.ui.auth.LoginScreen
import com.vidyalayaa.app.ui.auth.MfaScreen
import com.vidyalayaa.app.ui.auth.ResetPasswordScreen
import com.vidyalayaa.app.ui.auth.SchoolLoginPausedScreen
import com.vidyalayaa.app.ui.auth.SchoolWelcomeScreen
import com.vidyalayaa.app.ui.auth.VerifyConfirmScreen
import com.vidyalayaa.app.ui.components.VidyalayaaSplashOverlay
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.explore.ExploreScreen
import com.vidyalayaa.app.ui.shell.SchoolShell
import com.vidyalayaa.app.ui.state.AppViewModel
import com.vidyalayaa.app.ui.state.Phase
import com.vidyalayaa.app.ui.theme.VidyalayaaTheme
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.DeepLinkBus
import kotlinx.coroutines.launch

@Composable
fun AppRoot(container: AppContainer, vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by vm.dynamicColor.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var showSplash by remember { mutableStateOf(true) }
    var authScreen by remember { mutableStateOf("login") }
    var startRecovery by remember { mutableStateOf(false) }
    var mfaFactor by remember { mutableStateOf<String?>(null) }
    var recoveryMode by remember { mutableStateOf(false) }
    var recoveryEmailHint by remember { mutableStateOf<String?>(null) }
    var pendingVerifyUri by remember { mutableStateOf<Uri?>(null) }
    var pendingRoute by remember { mutableStateOf<String?>(null) }
    var linkError by remember { mutableStateOf<String?>(null) }
    var showExploreOverlay by remember { mutableStateOf(false) }
    val lockState by container.appLock.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.bootstrap() }

    LaunchedEffect(Unit) {
        DeepLinkBus.uri.collect { uri ->
            if (uri == null) return@collect
            DeepLinkBus.consume()
            if (uri.scheme == "vidyalayaa" && uri.host == "open") {
                val schoolFromLink = uri.getQueryParameter("school_id")?.takeIf { it.isNotBlank() }
                if (schoolFromLink != null) {
                    vm.selectSchool(schoolFromLink)
                }
                pendingRoute = uri.path?.removePrefix("/")?.takeIf { it.isNotBlank() } ?: "notifications"
                return@collect
            }
            if (container.auth.needsManualVerificationConfirm(uri)) {
                pendingVerifyUri = uri
                return@collect
            }
            try {
                val result = container.auth.handleAuthLink(uri)
                if (result == null || result.kind == "email_change") {
                    linkError = "Your email change is confirmed. Sign in again to continue."
                    authScreen = "login"
                } else if (result.kind == "password") {
                    recoveryEmailHint = result.session.email
                    recoveryMode = true
                } else {
                    val factors = container.auth.loadFactors(result.session)
                    val verifiedFactor = factors.firstOrNull { it.verified }
                    if (!result.session.isAal2 && verifiedFactor != null) {
                        mfaFactor = verifiedFactor.id
                        authScreen = "mfa"
                    } else {
                        vm.onAuthenticated()
                    }
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                linkError = error.message ?: "This link is invalid or has expired."
                authScreen = "login"
            }
        }
    }

    VidyalayaaTheme(
        themeMode = themeMode,
        dynamicColor = dynamicColor,
    ) {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        ) {
            if (state.stepUpRequired) {
                StepUpMfaDialog(
                    container = container,
                    onVerified = { vm.onStepUpVerified() },
                    onDismiss = { vm.dismissStepUp() },
                )
            }
            when {
                pendingVerifyUri != null -> VerifyConfirmScreen(
                    container = container,
                    pendingUri = pendingVerifyUri!!,
                    onPasswordSetup = { verification ->
                        pendingVerifyUri = null
                        recoveryEmailHint = verification.session.email
                        recoveryMode = true
                    },
                    onSignedIn = {
                        pendingVerifyUri = null
                        scope.launch {
                            val factors = container.auth.loadFactors()
                            val verifiedFactor = factors.firstOrNull { it.verified }
                            val isAal2 = container.auth.session?.isAal2 == true
                            if (!isAal2 && verifiedFactor != null) {
                                mfaFactor = verifiedFactor.id
                                authScreen = "mfa"
                            } else {
                                vm.onAuthenticated()
                            }
                        }
                    },
                    onEmailConfirmed = {
                        pendingVerifyUri = null
                        linkError = "Your email verification was received."
                        authScreen = "login"
                    },
                    onRequestNewLink = {
                        pendingVerifyUri = null
                        startRecovery = true
                        authScreen = "login"
                    },
                )

                recoveryMode -> ResetPasswordScreen(
                    container = container,
                    emailHint = recoveryEmailHint,
                    onDone = {
                        recoveryMode = false
                        recoveryEmailHint = null
                        vm.onAuthenticated()
                    },
                )

                showExploreOverlay -> ExploreScreen(
                    signedIn = container.auth.session != null,
                    themeMode = themeMode,
                    onThemeChange = { vm.setThemeMode(it) },
                    onSignInOrWorkspace = {
                        showExploreOverlay = false
                        authScreen = "login"
                    },
                )

                state.phase == Phase.Booting -> BootScreen()

                state.phase == Phase.MfaRequired -> MfaScreen(
                    container = container,
                    factorId = mfaFactor.orEmpty(),
                    onVerified = {
                        mfaFactor = null
                        authScreen = "login"
                        vm.onAuthenticated()
                    },
                    onCancel = {
                        mfaFactor = null
                        authScreen = "login"
                        vm.signOut()
                    },
                )

                state.phase == Phase.MfaEnrollRequired -> AuthenticatorEnrollScreen(
                    container = container,
                    onEnrolled = { vm.onAuthenticated() },
                    onSignOut = { vm.signOut() },
                )

                state.phase == Phase.SignedOut -> when (authScreen) {
                    "explore" -> ExploreScreen(
                        signedIn = false,
                        themeMode = themeMode,
                        onThemeChange = { vm.setThemeMode(it) },
                        onSignInOrWorkspace = {
                            startRecovery = false
                            authScreen = "login"
                        },
                    )
                    "mfa" -> MfaScreen(
                        container = container,
                        factorId = mfaFactor.orEmpty(),
                        onVerified = {
                            mfaFactor = null
                            authScreen = "login"
                            vm.onAuthenticated()
                        },
                        onCancel = {
                            mfaFactor = null
                            authScreen = "login"
                            scope.launch { container.auth.signOut() }
                        },
                    )
                    else -> LoginScreen(
                        container = container,
                        themeMode = themeMode,
                        onThemeChange = { vm.setThemeMode(it) },
                        initialError = linkError ?: state.error,
                        startRecovery = startRecovery,
                        onMfaRequired = { factor ->
                            mfaFactor = factor
                            authScreen = "mfa"
                        },
                        onAuthenticated = {
                            linkError = null
                            startRecovery = false
                            authScreen = "login"
                            vm.onAuthenticated()
                        },
                        onExplore = { authScreen = "explore" },
                    )
                }

                (state.phase == Phase.SchoolPicker || state.phase == Phase.NoWorkspace) && state.me != null -> SchoolWelcomeScreen(
                    container = container,
                    fullName = state.me?.fullName.orEmpty(),
                    email = state.me?.email ?: container.auth.session?.email,
                    memberships = state.me?.memberships.orEmpty(),
                    themeMode = themeMode,
                    onThemeChange = { vm.setThemeMode(it) },
                    onSelectSchool = { schoolId -> vm.selectSchool(schoolId) },
                    onExplore = { showExploreOverlay = true },
                    onRefresh = { vm.retry() },
                    onSignOut = { vm.signOut() },
                )

                state.phase == Phase.SchoolLoginPaused -> SchoolLoginPausedScreen(
                    message = state.error,
                    onChooseAnother = if (container.settings.selectedSchoolId.isNotBlank()) {
                        {
                            container.settings.selectedSchoolId = ""
                            vm.retry()
                        }
                    } else null,
                    onSignOut = { vm.signOut() },
                )

                state.phase == Phase.Error -> BootErrorScreen(
                    message = state.error ?: "The school service could not be reached.",
                    offline = state.offline,
                    onRetry = { vm.retry() },
                    onSignOut = { vm.signOut() },
                )

                state.error != null && state.me == null -> BootErrorScreen(
                    message = state.error!!,
                    offline = state.offline,
                    onRetry = { vm.retry() },
                    onSignOut = { vm.signOut() },
                )

                state.me != null -> SchoolShell(
                    container = container,
                    vm = vm,
                    me = state.me!!,
                    offline = state.offline,
                    forcePlatform = state.platformConsoleMode,
                    pendingRoute = pendingRoute,
                    onRouteConsumed = { pendingRoute = null },
                    onOpenExplore = { showExploreOverlay = true },
                )
            }

            if (lockState.isLocked && container.auth.session != null && state.phase != Phase.SignedOut) {
                AppLockScreen(
                    lockState = lockState,
                    onUnlocked = { container.appLock.unlock() },
                    onSignOut = { vm.signOut() },
                )
            }

            if (showSplash) {
                VidyalayaaSplashOverlay(onFinished = { showSplash = false })
            }
        }
    }
}

@Composable
private fun StepUpMfaDialog(
    container: AppContainer,
    onVerified: () -> Unit,
    onDismiss: () -> Unit,
) {
    val brand = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Verify identity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter the 6-digit code from your authenticator app to authorize this sensitive security action.",
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.muted,
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.filter(Char::isDigit).take(6); error = null },
                    label = { Text("6-digit authenticator code") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = brand.dangerInk)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        try {
                            val factor = container.auth.loadFactors().firstOrNull { it.verified }
                                ?: error("No verified authenticator app found on your account.")
                            val chId = container.auth.challengeMfa(factor.id)
                            container.auth.verifyMfa(factor.id, chId, code)
                            onVerified()
                        } catch (t: Throwable) {
                            error = t.friendlyMessage()
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy && code.length == 6,
                colors = ButtonDefaults.buttonColors(containerColor = brand.accent, contentColor = brand.onAccent),
            ) {
                Text(if (busy) "Verifying…" else "Verify & Continue", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
        },
    )
}
