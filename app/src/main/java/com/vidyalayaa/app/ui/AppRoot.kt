package com.vidyalayaa.app.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.ui.auth.BootErrorScreen
import com.vidyalayaa.app.ui.auth.BootScreen
import com.vidyalayaa.app.ui.auth.ForgotPasswordScreen
import com.vidyalayaa.app.ui.auth.LoginScreen
import com.vidyalayaa.app.ui.auth.MfaScreen
import com.vidyalayaa.app.ui.auth.NoWorkspaceScreen
import com.vidyalayaa.app.ui.auth.ResetPasswordScreen
import com.vidyalayaa.app.ui.explore.ExploreScreen
import com.vidyalayaa.app.ui.shell.SchoolShell
import com.vidyalayaa.app.ui.state.AppViewModel
import com.vidyalayaa.app.ui.state.Phase
import com.vidyalayaa.app.ui.theme.VidyalayaaTheme
import com.vidyalayaa.app.util.DeepLinkBus
import kotlinx.coroutines.launch

@Composable
fun AppRoot(container: AppContainer, vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by vm.dynamicColor.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var authScreen by remember { mutableStateOf("login") }
    var mfaFactor by remember { mutableStateOf<String?>(null) }
    var recoveryMode by remember { mutableStateOf(false) }
    var pendingRoute by remember { mutableStateOf<String?>(null) }
    var linkError by remember { mutableStateOf<String?>(null) }
    val deepLink by DeepLinkBus.uri.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.bootstrap() }

    LaunchedEffect(deepLink) {
        val uri = deepLink ?: return@LaunchedEffect
        DeepLinkBus.consume()
        if (uri.scheme == "vidyalayaa" && uri.host == "open") {
            pendingRoute = uri.path?.removePrefix("/")?.takeIf { it.isNotBlank() } ?: "notifications"
            return@LaunchedEffect
        }
        try {
            val result = container.auth.handleAuthLink(uri)
            if (result == null) {
                linkError = "Your email change is confirmed. Sign in again to continue."
                authScreen = "login"
            } else if (result.kind == "password") {
                recoveryMode = true
            } else {
                vm.onAuthenticated()
            }
        } catch (error: Exception) {
            linkError = error.message ?: "This link is invalid or has expired."
            authScreen = "login"
        }
    }

    VidyalayaaTheme(
        themeMode = themeMode,
        dynamicColor = dynamicColor,
    ) {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        ) {
            when {
                recoveryMode -> ResetPasswordScreen(
                    container = container,
                    onDone = {
                        recoveryMode = false
                        vm.onAuthenticated()
                    },
                )

                state.phase == Phase.Booting -> BootScreen()

                state.phase == Phase.SignedOut -> when (authScreen) {
                    "explore" -> ExploreScreen(
                        onSignIn = { authScreen = "login" },
                    )
                    "forgot" -> ForgotPasswordScreen(
                        container = container,
                        onBack = { authScreen = "login" },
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
                        onMfaRequired = { factor ->
                            mfaFactor = factor
                            authScreen = "mfa"
                        },
                        onAuthenticated = {
                            authScreen = "login"
                            vm.onAuthenticated()
                        },
                        onForgot = { authScreen = "forgot" },
                        onExplore = { authScreen = "explore" },
                    )
                }

                state.phase == Phase.NoWorkspace -> NoWorkspaceScreen(
                    message = state.error ?: linkError,
                    email = container.auth.session?.email,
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
                    pendingRoute = pendingRoute,
                    onRouteConsumed = { pendingRoute = null },
                )
            }
        }
    }
}
