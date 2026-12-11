package com.vidyalayaa.app.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.BuildConfig
import com.vidyalayaa.app.data.auth.AuthException
import com.vidyalayaa.app.data.auth.LinkVerification
import com.vidyalayaa.app.data.auth.TotpEnrollment
import com.vidyalayaa.app.data.model.Membership
import com.vidyalayaa.app.data.model.nonBlank
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.ui.components.BrandMark
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.InlineLoading
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.LoadingState
import com.vidyalayaa.app.ui.components.SupportContactDialog
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.components.ThemeToggleButton
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.legal.LegalDoc
import com.vidyalayaa.app.ui.legal.LegalDocumentDialog
import com.vidyalayaa.app.ui.legal.LegalLinksRow
import com.vidyalayaa.app.ui.theme.brand
import com.vidyalayaa.app.util.roleLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

private val GoogleGIcon by lazy {
    ImageVector.Builder(
        name = "GoogleG",
        defaultWidth = 48.dp,
        defaultHeight = 48.dp,
        viewportWidth = 48f,
        viewportHeight = 48f,
    ).apply {
        addPath(
            pathData = PathParser().parsePathString(
                "M43.61 24.46c0-1.36-.12-2.66-.35-3.92H24v7.42h11a9.4 9.4 0 0 1-4.08 6.18v5.14h6.61c3.86-3.56 6.08-8.8 6.08-14.82Z"
            ).toNodes(),
            fill = SolidColor(Color(0xFF4285F4))
        )
        addPath(
            pathData = PathParser().parsePathString(
                "M24 44c5.5 0 10.1-1.83 13.47-4.72l-6.61-5.14c-1.83 1.22-4.17 1.96-6.86 1.96-5.3 0-9.79-3.58-11.4-8.4H5.78v5.3A20 20 0 0 0 24 44Z"
            ).toNodes(),
            fill = SolidColor(Color(0xFF34A853))
        )
        addPath(
            pathData = PathParser().parsePathString(
                "M12.6 27.7a12 12 0 0 1 0-7.4V15H5.78a20 20 0 0 0 0 18l6.82-5.3Z"
            ).toNodes(),
            fill = SolidColor(Color(0xFFFBBC05))
        )
        addPath(
            pathData = PathParser().parsePathString(
                "M24 11.9c3 0 5.7 1.03 7.82 3.06l5.87-5.87C34.13 5.77 29.5 4 24 4A20 20 0 0 0 5.78 15l6.82 5.3c1.61-4.82 6.1-8.4 11.4-8.4Z"
            ).toNodes(),
            fill = SolidColor(Color(0xFFEA4335))
        )
    }.build()
}

@Composable
fun GoogleLogo(modifier: Modifier = Modifier.size(20.dp)) {
    Icon(
        imageVector = GoogleGIcon,
        contentDescription = "Google",
        tint = Color.Unspecified,
        modifier = modifier,
    )
}

/** Active authentication sub-view rendered inside the single-page login shell. */
internal enum class LoginMode {
    PASSWORD,
    RECOVERY,
    OTP,
}

internal fun initialLoginMode(startRecovery: Boolean): LoginMode =
    if (startRecovery) LoginMode.RECOVERY else LoginMode.PASSWORD

/**
 * Matches D:\AI\vidyalayaa\apps\web\src\features\auth\Login.tsx + EmailSignIn.tsx.
 * Fits cleanly on a single non-scrolling mobile screen while keeping Turnstile, Google Sign-In,
 * email/password, recovery, and email OTP fully inside the app.
 */
@Composable
fun LoginScreen(
    container: AppContainer,
    themeMode: String = "system",
    onThemeChange: (String) -> Unit = {},
    initialError: String? = null,
    startRecovery: Boolean = false,
    onMfaRequired: (String) -> Unit,
    onAuthenticated: () -> Unit,
    onExplore: () -> Unit = {},
) {
    val palette = MaterialTheme.brand
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()

    if (!view.isInEditMode) {
        DisposableEffect(palette.isDark) {
            var ctx: Context = view.context
            while (ctx is ContextWrapper && ctx !is Activity) {
                ctx = ctx.baseContext
            }
            val window = (ctx as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            // LoginScreen's top header uses bright lime (#C7F55B) in both themes; keep status icons dark there.
            controller?.isAppearanceLightStatusBars = true
            onDispose {
                controller?.isAppearanceLightStatusBars = !palette.isDark
            }
        }
    }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var mode by remember(startRecovery) { mutableStateOf(initialLoginMode(startRecovery)) }
    var busy by remember { mutableStateOf(false) }
    var googleBusy by remember { mutableStateOf(false) }
    var googleError by remember { mutableStateOf<String?>(null) }
    var error by remember(initialError) { mutableStateOf(initialError) }
    var message by remember { mutableStateOf<String?>(null) }

    // Turnstile challenge state (inline + modal fallback if needed)
    var captchaToken by remember { mutableStateOf<String?>(null) }
    var challengeCounter by remember { mutableIntStateOf(0) }
    var showTurnstileModal by remember { mutableStateOf(false) }
    var pendingCaptchaAction by remember { mutableStateOf<((String) -> Unit)?>(null) }

    // 60s email cooldown matching auth-limits.ts
    var cooldownSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000)
            cooldownSeconds -= 1
        }
    }

    // Email link / OTP view state matching EmailSignIn.tsx
    var otpEmail by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var otpCode by remember { mutableStateOf("") }
    var otpBusy by remember { mutableStateOf(false) }
    var otpError by remember { mutableStateOf<String?>(null) }
    var otpCaptchaToken by remember { mutableStateOf<String?>(null) }
    var otpChallengeCounter by remember { mutableIntStateOf(0) }

    var showSupportDialog by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDoc?>(null) }
    var offerBrowserGoogleFallback by remember { mutableStateOf(false) }

    fun resetTurnstileIfConsumed(error: Throwable?) {
        val offlineError = error is AuthException && error.code == "OFFLINE"
        if (!offlineError) {
            captchaToken = null
            challengeCounter += 1
        }
    }

    fun switchMode(target: LoginMode) {
        captchaToken = null
        challengeCounter += 1
        otpCaptchaToken = null
        otpChallengeCounter += 1
        error = null
        message = null
        googleError = null
        otpError = null
        if (target == LoginMode.OTP && otpEmail.isBlank() && email.isNotBlank()) {
            otpEmail = email
        }
        mode = target
    }

    BackHandler(enabled = mode != LoginMode.PASSWORD) {
        switchMode(LoginMode.PASSWORD)
    }

    if (showSupportDialog) {
        SupportContactDialog(onDismiss = { showSupportDialog = false })
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(initialDoc = doc, onDismiss = { activeLegalDoc = null })
    }

    if (showTurnstileModal) {
        TurnstileDialog(
            siteKey = BuildConfig.TURNSTILE_SITE_KEY,
            baseUrl = BuildConfig.WEB_URL,
            onSuccess = { token ->
                showTurnstileModal = false
                captchaToken = token
                val action = pendingCaptchaAction
                pendingCaptchaAction = null
                action?.invoke(token)
            },
            onDismiss = {
                showTurnstileModal = false
                pendingCaptchaAction = null
            },
        )
    }

    fun submitPassword(tokenOverride: String? = captchaToken) {
        if (busy) return
        if (email.isBlank() || password.isBlank()) {
            error = "Enter your email address and password."
            return
        }
        busy = true
        error = null
        message = null
        scope.launch {
            var caught: Throwable? = null
            try {
                val result = container.auth.signInWithPassword(email, password, tokenOverride)
                if (result.needsMfa) {
                    val factor = result.factors.firstOrNull { it.verified }
                    if (factor != null) onMfaRequired(factor.id) else onAuthenticated()
                } else {
                    onAuthenticated()
                }
            } catch (e: Exception) {
                caught = e
                if (e is AuthException && e.isCaptchaRequired) {
                    pendingCaptchaAction = { freshToken -> submitPassword(freshToken) }
                    showTurnstileModal = true
                    error = "Complete the security check to sign in."
                } else {
                    error = e.message ?: "Sign-in failed."
                }
            } finally {
                resetTurnstileIfConsumed(caught)
                busy = false
            }
        }
    }

    fun submitRecovery(tokenOverride: String? = captchaToken) {
        if (busy || cooldownSeconds > 0) return
        if (email.isBlank()) {
            error = "Enter your email address."
            return
        }
        busy = true
        error = null
        message = null
        scope.launch {
            var caught: Throwable? = null
            try {
                container.auth.requestPasswordReset(email, tokenOverride)
                cooldownSeconds = 60
                message = "If this account exists, a recovery link has been sent."
            } catch (e: Exception) {
                caught = e
                if (e is AuthException && e.isCaptchaRequired) {
                    pendingCaptchaAction = { freshToken -> submitRecovery(freshToken) }
                    showTurnstileModal = true
                    error = "Complete the security check to send the recovery link."
                } else {
                    error = e.message ?: "Could not send recovery link."
                }
            } finally {
                resetTurnstileIfConsumed(caught)
                busy = false
            }
        }
    }

    fun extractGoogleCredential(credential: Credential?): GoogleIdTokenCredential? = when {
        credential is GoogleIdTokenCredential -> credential
        credential is CustomCredential && (
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL ||
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL
            ) -> runCatching { GoogleIdTokenCredential.createFrom(credential.data) }.getOrNull()
        else -> null
    }

    suspend fun exchangeGoogleIdToken(
        idToken: String,
        rawNonce: String,
        tokenOverride: String? = captchaToken,
    ) {
        try {
            val res = container.auth.signInWithGoogleIdToken(idToken, tokenOverride, rawNonce)
            captchaToken = null
            challengeCounter += 1
            if (res.needsMfa) {
                val factor = res.factors.firstOrNull { it.verified }
                if (factor != null) onMfaRequired(factor.id) else onAuthenticated()
            } else {
                onAuthenticated()
            }
        } catch (e: Exception) {
            if (e is AuthException && e.isCaptchaRequired) {
                pendingCaptchaAction = { freshToken ->
                    if (!googleBusy) {
                        googleBusy = true
                        googleError = null
                        scope.launch {
                            try {
                                exchangeGoogleIdToken(idToken, rawNonce, freshToken)
                            } finally {
                                googleBusy = false
                            }
                        }
                    }
                }
                showTurnstileModal = true
                googleError = "Complete the security check to finish signing in with Google."
            } else {
                googleError = e.message ?: "Google sign-in could not be completed."
                resetTurnstileIfConsumed(e)
            }
        }
    }

    fun launchGoogleCredentialFlow(tokenForExchange: String?) {
        if (googleBusy || busy) return
        googleBusy = true
        googleError = null
        offerBrowserGoogleFallback = false
        error = null
        message = null
        scope.launch {
            try {
                if (!container.auth.googleEnabled()) {
                    googleError = "Google sign-in is not available yet. Use email and password or contact your administrator."
                    return@launch
                }
                val activity = context.findActivity()
                val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
                if (activity == null) {
                    googleError = "Google sign-in requires an active screen context. Try again."
                    return@launch
                }
                if (webClientId.isBlank()) {
                    googleError = "Google client configuration is missing in this build."
                    offerBrowserGoogleFallback = true
                    return@launch
                }

                // Pure in-app Google Sign-In via Android Credential Manager (never opens external browser/website).
                val (rawNonce, hashedNonce) = container.auth.generateGoogleNonce()
                val cm = CredentialManager.create(activity)
                var credResult = runCatching {
                    val option = GetSignInWithGoogleOption.Builder(webClientId)
                        .setNonce(hashedNonce)
                        .build()
                    val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
                    cm.getCredential(activity, req)
                }

                val firstErr = credResult.exceptionOrNull()
                if (firstErr is NoCredentialException || firstErr is GetCredentialUnsupportedException) {
                    credResult = runCatching {
                        val googleIdOption = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(webClientId)
                            .setAutoSelectEnabled(false)
                            .setNonce(hashedNonce)
                            .build()
                        val req = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
                        cm.getCredential(activity, req)
                    }
                }

                val googleCred = extractGoogleCredential(credResult.getOrNull()?.credential)
                if (googleCred != null) {
                    exchangeGoogleIdToken(googleCred.idToken, rawNonce, tokenForExchange)
                    return@launch
                }

                val err = credResult.exceptionOrNull()
                val rawErrMsg = err?.message.orEmpty()
                val looksLikeConfigError = listOf("16", "10", "28444", "developer", "caller", "reauth", "configuration")
                    .any { rawErrMsg.contains(it, ignoreCase = true) }
                val sha1 = appSigningSha1(context)
                offerBrowserGoogleFallback = err !is GetCredentialCancellationException || looksLikeConfigError
                googleError = when {
                    err is GetCredentialCancellationException && !looksLikeConfigError ->
                        "Google sign-in was cancelled. Try again or sign in with email & password below."
                    err is NoCredentialException ->
                        "No eligible Google account credential was returned. Try browser Google sign-in below or sign in with email."
                    err is GetCredentialException ->
                        "Google Play Services could not verify this app (${err.message ?: err.type}). Package ${context.packageName}, SHA-1 ${sha1 ?: "unavailable"}."
                    else ->
                        "Could not read a Google ID token on this device. Try browser Google sign-in or email & password."
                }
            } catch (e: Exception) {
                googleError = e.message ?: "Could not complete Google sign-in. Please try again."
                offerBrowserGoogleFallback = true
            } finally {
                googleBusy = false
            }
        }
    }

    fun signInGoogle() {
        if (googleBusy || busy) return
        if (BuildConfig.TURNSTILE_SITE_KEY.isNotBlank() && captchaToken.isNullOrBlank()) {
            googleError = null
            pendingCaptchaAction = { freshToken -> launchGoogleCredentialFlow(freshToken) }
            showTurnstileModal = true
            return
        }
        launchGoogleCredentialFlow(captchaToken)
    }

    fun sendOtp(tokenOverride: String? = otpCaptchaToken) {
        if (otpBusy || cooldownSeconds > 0) return
        if (otpEmail.isBlank()) {
            otpError = "Enter your email address."
            return
        }
        otpBusy = true
        otpError = null
        scope.launch {
            var caught: Throwable? = null
            try {
                container.auth.sendEmailOtp(otpEmail, tokenOverride)
                cooldownSeconds = 60
                otpSent = true
            } catch (e: Exception) {
                caught = e
                if (e is AuthException && e.isCaptchaRequired) {
                    pendingCaptchaAction = { fresh -> sendOtp(fresh) }
                    showTurnstileModal = true
                    otpError = "Complete the security check to send the sign-in email."
                } else {
                    otpError = e.message ?: "Could not send sign-in email."
                }
            } finally {
                val offlineError = caught is AuthException && caught.code == "OFFLINE"
                if (!offlineError) {
                    otpCaptchaToken = null
                    otpChallengeCounter += 1
                }
                otpBusy = false
            }
        }
    }

    fun verifyOtp() {
        if (otpBusy) return
        val cleanCode = otpCode.trim()
        if (cleanCode.length < 6) {
            otpError = "Enter the verification code from your email."
            return
        }
        otpBusy = true
        otpError = null
        scope.launch {
            try {
                val res = container.auth.verifyEmailOtp(otpEmail, cleanCode)
                if (res.needsMfa) {
                    val factor = res.factors.firstOrNull { it.verified }
                    if (factor != null) onMfaRequired(factor.id) else onAuthenticated()
                } else {
                    onAuthenticated()
                }
            } catch (e: Exception) {
                otpError = e.message ?: "Could not verify code."
            } finally {
                otpBusy = false
            }
        }
    }

    val imeOpen = WindowInsets.ime.getBottom(density) > 0
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.surface)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        val viewportHeight = maxHeight
        // Keep the login page non-scrolling by default; allow scroll only when IME or accessibility scaling overflows.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(state = scroll, enabled = imeOpen || scroll.maxValue > 0)
                .heightIn(min = viewportHeight),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // 1. Lime Story Header matching .login-story + .login-decoration
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.hero)
                    .clipToBounds(),
            ) {
                LoginHeroDecoration(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 18.dp, y = 20.dp)
                        .size(152.dp),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BrandMark(
                            size = 30.dp,
                            textSize = 19.sp,
                            onHeroBackground = true,
                            modifier = Modifier.clickable { onExplore() },
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ThemeToggleButton(
                                themeMode = themeMode,
                                onChangeTheme = onThemeChange,
                                tint = palette.heroInk,
                            )
                            Spacer(Modifier.width(2.dp))
                            Surface(
                                onClick = onExplore,
                                shape = RoundedCornerShape(10.dp),
                                color = palette.action,
                                contentColor = palette.onAction,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Explore", style = MaterialTheme.typography.labelMedium)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = "Less scattered.\nMore connected.",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 23.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-1.0).sp,
                        ),
                        color = palette.heroInk,
                        modifier = Modifier.padding(end = 92.dp),
                    )

                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Students, staff, and families. Together.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                        color = palette.heroMuted,
                        modifier = Modifier.padding(end = 92.dp),
                    )
                }
            }

            // 2. Single-Page Form Section matching .login-form-area & .login-form-box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "YOUR SCHOOL, IN SYNC",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.muted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when (mode) {
                        LoginMode.PASSWORD -> "Good to see you."
                        LoginMode.RECOVERY -> "Let’s get you back in."
                        LoginMode.OTP -> "Check your inbox."
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.8).sp,
                    ),
                    color = palette.ink,
                )
                Text(
                    text = when (mode) {
                        LoginMode.PASSWORD -> "Sign in to your Vidyalayaa workspace."
                        LoginMode.RECOVERY -> "We’ll send a secure link to reset your password."
                        LoginMode.OTP -> "Sign in with an email link or one-time code."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                    color = palette.muted,
                )

                Spacer(Modifier.height(8.dp))

                when (mode) {
                    LoginMode.PASSWORD -> {
                        InlineTurnstileChallenge(
                            challengeKey = challengeCounter,
                            onToken = { captchaToken = it },
                            compact = true,
                        )

                        Spacer(Modifier.height(6.dp))

                        OutlinedButton(
                            onClick = { signInGoogle() },
                            enabled = !googleBusy && !busy,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.lineStrong),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                        ) {
                            GoogleLogo(modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (googleBusy) "Connecting to Google…" else "Continue with Google",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.ink,
                            )
                        }

                        googleError?.let {
                            Spacer(Modifier.height(6.dp))
                            AuthFeedbackBanner(it, isError = true)
                            if (offerBrowserGoogleFallback) {
                                Spacer(Modifier.height(4.dp))
                                OutlinedButton(
                                    onClick = {
                                        runCatching { openCustomTab(context, container.auth.beginGoogleSignIn()) }
                                            .onFailure { err -> googleError = err.message ?: "Could not open Google OAuth." }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(38.dp),
                                ) {
                                    Text("Use Google OAuth (returns to app)", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.weight(1f).height(1.dp).background(palette.line))
                            Text(
                                text = "Or sign in with email",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = palette.muted,
                                modifier = Modifier.padding(horizontal = 10.dp),
                            )
                            Box(Modifier.weight(1f).height(1.dp).background(palette.line))
                        }

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = "Email address",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                            color = palette.textSecondary,
                        )
                        Spacer(Modifier.height(3.dp))
                        CompactAuthField(
                            value = email,
                            onValueChange = { email = it; error = null; message = null },
                            placeholder = "you@yourschool.edu",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                            ),
                        )

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Password",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                                color = palette.textSecondary,
                            )
                            Text(
                                text = "Forgot password?",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    textDecoration = TextDecoration.Underline,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = palette.ink,
                                modifier = Modifier.clickable { switchMode(LoginMode.RECOVERY) },
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        CompactAuthField(
                            value = password,
                            onValueChange = { password = it; error = null },
                            placeholder = "Enter your password",
                            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    submitPassword()
                                },
                            ),
                            trailingContent = {
                                Icon(
                                    imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (visible) "Hide password" else "Show password",
                                    tint = palette.muted,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { visible = !visible },
                                )
                            },
                        )

                        error?.let {
                            Spacer(Modifier.height(6.dp))
                            AuthFeedbackBanner(it, isError = true)
                        }
                        message?.let {
                            Spacer(Modifier.height(6.dp))
                            AuthFeedbackBanner(it, isError = false)
                        }

                        Spacer(Modifier.height(8.dp))

                        Button(
                            onClick = { submitPassword() },
                            enabled = !busy && !googleBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.onAccent,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Please wait…", fontWeight = FontWeight.SemiBold)
                            } else {
                                Text("Sign in", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        OutlinedButton(
                            onClick = { switchMode(LoginMode.OTP) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.line),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.fillMaxWidth().height(38.dp),
                        ) {
                            Icon(Icons.Filled.Mail, contentDescription = null, modifier = Modifier.size(15.dp), tint = palette.muted)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Sign in with an email link or code",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                                fontWeight = FontWeight.Medium,
                                color = palette.ink,
                            )
                        }
                    }

                    LoginMode.RECOVERY -> {
                        Text(
                            text = "Email address",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                            color = palette.textSecondary,
                        )
                        Spacer(Modifier.height(4.dp))
                        CompactAuthField(
                            value = email,
                            onValueChange = { email = it; error = null; message = null },
                            placeholder = "you@yourschool.edu",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    submitRecovery()
                                },
                            ),
                        )
                        Spacer(Modifier.height(10.dp))
                        InlineTurnstileChallenge(
                            challengeKey = challengeCounter,
                            onToken = { captchaToken = it },
                            compact = true,
                        )
                        error?.let {
                            Spacer(Modifier.height(8.dp))
                            AuthFeedbackBanner(it, isError = true)
                        }
                        message?.let {
                            Spacer(Modifier.height(8.dp))
                            AuthFeedbackBanner(it, isError = false)
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { submitRecovery() },
                            enabled = !busy && cooldownSeconds == 0,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                        ) {
                            Text(
                                text = if (cooldownSeconds > 0) "Send again in ${cooldownSeconds}s" else "Send recovery link",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { switchMode(LoginMode.PASSWORD) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.line),
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                        ) {
                            Text("Back to password sign in", color = palette.ink)
                        }
                    }

                    LoginMode.OTP -> {
                        Text(
                            text = "Email for sign-in link",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                            color = palette.textSecondary,
                        )
                        Spacer(Modifier.height(4.dp))
                        CompactAuthField(
                            value = otpEmail,
                            onValueChange = {
                                otpEmail = it
                                if (otpSent) {
                                    otpCaptchaToken = null
                                    otpChallengeCounter += 1
                                }
                                otpSent = false
                                otpError = null
                            },
                            enabled = !otpBusy,
                            placeholder = "you@yourschool.edu",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = if (otpSent) ImeAction.Next else ImeAction.Done,
                            ),
                        )
                        if (otpSent) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "If eligible, a sign-in email has been requested. Open its link or enter the code below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Email sign-in code",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                                color = palette.textSecondary,
                            )
                            Spacer(Modifier.height(3.dp))
                            CompactAuthField(
                                value = otpCode,
                                onValueChange = { value -> otpCode = value.filter(Char::isDigit).take(10) },
                                enabled = !otpBusy,
                                placeholder = "Enter verification code",
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        verifyOtp()
                                    },
                                ),
                            )
                        }
                        otpError?.let {
                            Spacer(Modifier.height(6.dp))
                            AuthFeedbackBanner(it, isError = true)
                        }
                        Spacer(Modifier.height(8.dp))
                        InlineTurnstileChallenge(
                            challengeKey = otpChallengeCounter,
                            onToken = { otpCaptchaToken = it },
                            compact = true,
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { if (!otpSent) sendOtp() else verifyOtp() },
                            enabled = !otpBusy && (otpSent || cooldownSeconds == 0),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                        ) {
                            Text(
                                when {
                                    otpBusy -> "Please wait…"
                                    otpSent -> "Verify sign-in code"
                                    else -> "Send sign-in email"
                                },
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (cooldownSeconds > 0) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "You can request another email in ${cooldownSeconds}s.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (otpSent) {
                                OutlinedButton(
                                    onClick = {
                                        otpSent = false
                                        otpCode = ""
                                        otpError = null
                                        otpCaptchaToken = null
                                        otpChallengeCounter += 1
                                    },
                                    enabled = !otpBusy && cooldownSeconds == 0,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(40.dp),
                                ) {
                                    Text("New email", maxLines = 1)
                                }
                            }
                            OutlinedButton(
                                onClick = { switchMode(LoginMode.PASSWORD) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.line),
                                modifier = Modifier.weight(1f).height(40.dp),
                            ) {
                                Text("Back to sign in", color = palette.ink, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 3. Compact pinned footer inside single-page viewport
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 2.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    "Need an account? Contact your school administrator.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = palette.muted,
                    textAlign = TextAlign.Center,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onExplore() }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Explore Vidyalayaa",
                            style = MaterialTheme.typography.labelSmall.copy(
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = palette.ink,
                        )
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(11.dp),
                            tint = palette.ink,
                        )
                    }
                    Text("·", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    Text(
                        "Get help with Vidyalayaa",
                        style = MaterialTheme.typography.labelSmall.copy(
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = palette.ink,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showSupportDialog = true }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = palette.muted, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "Your school. Your data. Securely connected.",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.muted,
                    )
                }
                LegalLinksRow(
                    onOpenDoc = { activeLegalDoc = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun LoginHeroDecoration(modifier: Modifier = Modifier) {
    val palette = MaterialTheme.brand
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ringColor = palette.heroLine.copy(alpha = 0.6f)
            val stroke = Stroke(1.2.dp.toPx())
            drawCircle(ringColor, radius = 74.dp.toPx(), center = center, style = stroke)
            drawCircle(ringColor, radius = 53.dp.toPx(), center = center, style = stroke)
            drawCircle(ringColor, radius = 32.dp.toPx(), center = center, style = stroke)
        }
        Text(
            text = "v.",
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = 52.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-5).sp,
            ),
            color = palette.heroMuted.copy(alpha = 0.45f),
            modifier = Modifier
                .rotate(-12f)
                .offset(x = (-2).dp, y = (-3).dp),
        )
    }
}

@Composable
private fun CompactAuthField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val palette = MaterialTheme.brand
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (focused) palette.ink else palette.lineStrong
    val borderWidth = if (focused) 1.4.dp else 1.dp

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        color = palette.muted,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        color = palette.ink,
                    ),
                    cursorBrush = SolidColor(palette.accentInk),
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                )
            }
            if (trailingContent != null) {
                Spacer(Modifier.width(8.dp))
                trailingContent()
            }
        }
    }
}

@Composable
private fun AuthFeedbackBanner(
    text: String,
    isError: Boolean,
) {
    val palette = MaterialTheme.brand
    Surface(
        color = if (isError) palette.dangerSoft else palette.successSoft,
        border = BorderStroke(1.dp, if (isError) palette.dangerLine else palette.successLine),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            color = if (isError) palette.dangerInk else palette.successInk,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
}

/**
 * Matches D:\AI\vidyalayaa\apps\web\src\features\auth\VerifyEmail.tsx.
 * Requires an explicit tap before consuming one-time verification links inside the app.
 */
@Composable
fun VerifyConfirmScreen(
    container: AppContainer,
    pendingUri: Uri,
    onPasswordSetup: (LinkVerification) -> Unit,
    onSignedIn: () -> Unit,
    onEmailConfirmed: () -> Unit,
    onRequestNewLink: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BrandMark()
        Spacer(Modifier.height(24.dp))
        SurfaceCard {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = palette.accentInk)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Continue securely.",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Only continue if you requested this email or recognize your school invitation. This link signs you into the account named in the email.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                lineHeight = 21.sp,
            )

            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Text(error!!, color = palette.dangerInk, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onRequestNewLink,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Request a new setup link")
                }
            } else {
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        if (busy) return@Button
                        busy = true
                        error = null
                        scope.launch {
                            try {
                                val result = container.auth.handleAuthLink(pendingUri)
                                when {
                                    result == null || result.kind == "email_change" -> onEmailConfirmed()
                                    result.kind == "password" -> onPasswordSetup(result)
                                    else -> onSignedIn()
                                }
                            } catch (e: Exception) {
                                error = e.message ?: "This verification link has expired, was already used, or is invalid."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(if (busy) "Verifying…" else "Confirm and continue", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun ResetPasswordScreen(
    container: AppContainer,
    emailHint: String? = null,
    onDone: () -> Unit,
) {
    val palette = MaterialTheme.brand
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(24.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        BrandMark()
        Spacer(Modifier.height(28.dp))
        SurfaceCard {
            Text("Make yourself at home.", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "Choose your Vidyalayaa password${if (emailHint.isNullOrBlank()) "" else " for $emailHint"}. Use at least 12 characters. Existing Google sign-in stays connected.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
            )
            Spacer(Modifier.height(20.dp))
            LabeledField("New password", password, { password = it; error = null }, password = true)
            Spacer(Modifier.height(12.dp))
            LabeledField("Confirm password", confirm, { confirm = it; error = null }, password = true)
            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error!!, color = palette.dangerInk, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    if (password.length < 12) { error = "Use at least 12 characters."; return@Button }
                    if (password != confirm) { error = "The passwords do not match."; return@Button }
                    busy = true; error = null
                    scope.launch {
                        try {
                            container.auth.updatePassword(password)
                            onDone()
                        } catch (e: Exception) {
                            error = e.message
                        } finally { busy = false }
                    }
                },
                enabled = !busy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text(if (busy) "Saving your password…" else "Set password & continue", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun MfaScreen(
    container: AppContainer,
    factorId: String,
    onVerified: () -> Unit,
    onCancel: () -> Unit,
) {
    val palette = MaterialTheme.brand
    var resolvedFactor by remember(factorId) { mutableStateOf(factorId) }
    var code by remember { mutableStateOf("") }
    var challengeId by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun startChallenge() {
        scope.launch {
            try {
                val targetId = resolvedFactor.ifBlank {
                    container.auth.loadFactors().firstOrNull { it.verified }?.id.orEmpty().also {
                        resolvedFactor = it
                    }
                }
                if (targetId.isBlank()) {
                    error = "No verified authenticator found on this account."
                    return@launch
                }
                challengeId = container.auth.challengeMfa(targetId)
            } catch (e: Exception) {
                error = e.message
            }
        }
    }
    LaunchedEffect(factorId) { startChallenge() }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(24.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        BrandMark()
        Spacer(Modifier.height(28.dp))
        Text("YOUR SCHOOL, IN SYNC", style = MaterialTheme.typography.labelSmall, color = palette.muted)
        Spacer(Modifier.height(6.dp))
        Text("One more secure step.", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "Enter the code from your authenticator app.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted,
        )
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = code,
            onValueChange = { value -> code = value.filter(Char::isDigit).take(6) },
            label = { Text("Authentication code") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error!!, color = palette.dangerInk)
            TextButton(onClick = { error = null; startChallenge() }) { Text("Get a new challenge") }
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                val challenge = challengeId
                val target = resolvedFactor
                if (challenge == null || target.isBlank()) { error = "Waiting for the challenge. Tap retry."; return@Button }
                if (code.length != 6) { error = "Enter all six digits."; return@Button }
                busy = true; error = null
                scope.launch {
                    try {
                        container.auth.verifyMfa(target, challenge, code)
                        onVerified()
                    } catch (e: Exception) {
                        error = e.message
                        code = ""
                        startChallenge()
                    } finally { busy = false }
                }
            },
            enabled = !busy,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = palette.onAccent,
            ),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
            Text(if (busy) "Verifying…" else "Verify & continue", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text("Use a different account")
        }
    }
}

/**
 * Enforces mandatory TOTP enrollment when `me.securityMfaRequired == true`,
 * matching main.tsx lines 143-160 and AuthenticatorSetup.tsx.
 */
@Composable
fun AuthenticatorEnrollScreen(
    container: AppContainer,
    onEnrolled: () -> Unit,
    onSignOut: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var enrollment by remember { mutableStateOf<TotpEnrollment?>(null) }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(24.dp),
    ) {
        BrandMark()
        Spacer(Modifier.height(24.dp))
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = palette.accentInk)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Secure your account", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Your role requires an authenticator. Enroll and verify it to continue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            if (enrollment == null) {
                Button(
                    onClick = {
                        if (busy) return@Button
                        busy = true; error = null
                        scope.launch {
                            try {
                                enrollment = container.auth.enrollTotp()
                            } catch (e: Exception) {
                                error = e.message ?: "Could not prepare authenticator setup."
                            } finally { busy = false }
                        }
                    },
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (busy) "Preparing setup…" else "Set up authenticator")
                }
            } else {
                val active = enrollment!!
                val qrBitmap = remember(active.uri) { generateQrBitmap(active.uri, 420) }
                if (qrBitmap != null) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Scan this QR code with your authenticator app",
                            modifier = Modifier.size(180.dp).padding(8.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (active.secret.isNotBlank()) {
                    Text("Or enter secret key manually:", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = palette.surfaceMuted,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            active.secret,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedTextField(
                    value = code,
                    onValueChange = { v -> code = v.filter(Char::isDigit).take(6) },
                    label = { Text("Authenticator code") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (code.length != 6) { error = "Enter all six digits."; return@Button }
                        busy = true; error = null
                        scope.launch {
                            try {
                                val cid = container.auth.challengeMfa(active.factorId)
                                container.auth.verifyMfa(active.factorId, cid, code)
                                onEnrolled()
                            } catch (e: Exception) {
                                error = e.message ?: "The code could not be verified."
                            } finally { busy = false }
                        }
                    },
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(if (busy) "Verifying…" else "Verify")
                }
            }

            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(error!!, color = palette.dangerInk, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(14.dp))
        TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
            Text("Sign out")
        }
    }
}

/**
 * Matches D:\AI\vidyalayaa\apps\web\src\features\explore\SchoolWelcome.tsx + PendingInvitations.tsx.
 * Replaces both NoWorkspaceScreen and SchoolPickerScreen with the unified website welcome screen.
 */
@Composable
fun SchoolWelcomeScreen(
    container: AppContainer,
    fullName: String,
    email: String?,
    memberships: List<Membership>,
    themeMode: String = "system",
    onThemeChange: (String) -> Unit = {},
    onSelectSchool: (String) -> Unit,
    onExplore: () -> Unit,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
) {
    val palette = MaterialTheme.brand
    val scope = rememberCoroutineScope()
    var invitations by remember { mutableStateOf<List<JsonObject>>(emptyList()) }
    var invLoading by remember { mutableStateOf(true) }
    var invError by remember { mutableStateOf<String?>(null) }
    var respondingId by remember { mutableStateOf<String?>(null) }
    var refreshInv by remember { mutableIntStateOf(0) }
    var activeLegalDoc by remember { mutableStateOf<LegalDoc?>(null) }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(initialDoc = doc, onDismiss = { activeLegalDoc = null })
    }

    LaunchedEffect(refreshInv) {
        invLoading = true
        invError = null
        try {
            invitations = container.repo.pendingInvitations()
        } catch (e: Throwable) {
            invError = e.friendlyMessage()
        } finally {
            invLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandMark(size = 34.dp, textSize = 21.sp, modifier = Modifier.clickable { onExplore() })
            Row(verticalAlignment = Alignment.CenterVertically) {
                ThemeToggleButton(themeMode = themeMode, onChangeTheme = onThemeChange)
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign out", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Spacer(Modifier.height(34.dp))

        Box(
            modifier = Modifier
                .size(64.dp)
                .rotate(-8f)
                .clip(RoundedCornerShape(20.dp))
                .background(palette.accentActive),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Explore, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(32.dp))
        }

        Spacer(Modifier.height(22.dp))
        Text(
            "YOUR NEXT CHAPTER STARTS HERE",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold),
            color = palette.muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Welcome to",
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 42.sp),
            color = palette.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            "Vidyalayaa.",
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 42.sp),
            color = palette.accentInk,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(14.dp))
        if (memberships.isNotEmpty()) {
            Text(
                "Choose your school to open your workspace" +
                    if (email.isNullOrBlank()) "." else " ($email).",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            memberships.forEach { membership ->
                Surface(
                    onClick = { onSelectSchool(membership.schoolId) },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.line),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                membership.schoolName.ifBlank { "School workspace" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                membership.role.roleLabel(),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        } else {
            Text(
                "You’re signed in${if (email.isNullOrBlank()) "" else " as $email"}. Your school workspace will be ready once you accept an invitation from your School Admin. Until then, discover what a connected school day can look like.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
            )
        }

        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onExplore,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = palette.onAccent,
            ),
            modifier = Modifier.height(48.dp),
            contentPadding = PaddingValues(horizontal = 22.dp),
        ) {
            Text("Explore Vidyalayaa", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(10.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
        }

        if (invLoading) {
            Spacer(Modifier.height(16.dp))
            InlineLoading()
        } else if (invError != null) {
            Spacer(Modifier.height(16.dp))
            ErrorState(invError!!, onRetry = { refreshInv += 1 })
        } else if (invitations.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            SurfaceCard {
                Text("Your school invitations", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Review the school and role before accepting access.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
                Spacer(Modifier.height(12.dp))
                invitations.forEach { inv ->
                    val id = inv.string("id").orEmpty()
                    val schoolName = inv.nonBlank("school_name") ?: "School"
                    val roleCode = inv.nonBlank("role_code") ?: inv.nonBlank("role") ?: "member"
                    val isBusy = respondingId == id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceMuted,
                        border = BorderStroke(1.dp, palette.line),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(schoolName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${roleCode.roleLabel()} invitation", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        if (respondingId != null || id.isBlank()) return@OutlinedButton
                                        respondingId = id
                                        scope.launch {
                                            try {
                                                container.repo.respondInvitation(id, false)
                                                refreshInv += 1
                                                onRefresh()
                                            } catch (e: Throwable) {
                                                invError = e.friendlyMessage()
                                            } finally {
                                                respondingId = null
                                            }
                                        }
                                    },
                                    enabled = respondingId == null,
                                    shape = RoundedCornerShape(10.dp),
                                ) { Text("Decline") }
                                Button(
                                    onClick = {
                                        if (respondingId != null || id.isBlank()) return@Button
                                        respondingId = id
                                        scope.launch {
                                            try {
                                                val res = container.repo.respondInvitation(id, true)
                                                val acceptedId = res.string("school_id")
                                                if (!acceptedId.isNullOrBlank()) {
                                                    onSelectSchool(acceptedId)
                                                } else {
                                                    onRefresh()
                                                }
                                            } catch (e: Throwable) {
                                                invError = e.friendlyMessage()
                                            } finally {
                                                respondingId = null
                                            }
                                        }
                                    },
                                    enabled = respondingId == null,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
                                    ),
                                ) { Text(if (isBusy) "Accepting…" else "Accept invitation") }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = palette.muted, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "School records are available only through your assigned school and role.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(24.dp))
        Text("Your school. Your people. In sync.", style = MaterialTheme.typography.labelSmall, color = palette.muted)
        Spacer(Modifier.height(8.dp))
        LegalLinksRow(onOpenDoc = { activeLegalDoc = it }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun SchoolLoginPausedScreen(
    message: String?,
    onChooseAnother: (() -> Unit)?,
    onSignOut: () -> Unit,
) {
    val palette = MaterialTheme.brand
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BrandMark()
        Spacer(Modifier.height(20.dp))
        SurfaceCard {
            Text("School sign-in paused", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                message ?: "Your school has paused sign-in for this account role.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onChooseAnother != null) {
                    OutlinedButton(onClick = onChooseAnother) {
                        Text("Choose another workspace")
                    }
                }
                Button(onClick = onSignOut) {
                    Text("Sign out")
                }
            }
        }
    }
}

@Composable
fun BootScreen() = LoadingState("Connecting to your school…")

@Composable
fun BootErrorScreen(message: String, offline: Boolean, onRetry: () -> Unit, onSignOut: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.brand.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BrandMark()
        Spacer(Modifier.height(20.dp))
        ErrorState(message, offline, onRetry = onRetry)
        TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
    }
}

fun generateQrBitmap(content: String, sizePx: Int = 400): Bitmap? {
    if (content.isBlank()) return null
    return runCatching {
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
        bmp
    }.getOrNull()
}

internal fun openCustomTab(context: Context, url: String) {
    val intent = CustomTabsIntent.Builder()
        .setShowTitle(true)
        .build()
    if (context !is Activity) {
        intent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { intent.launchUrl(context, Uri.parse(url)) }
        .onFailure {
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            if (context !is Activity) viewIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(viewIntent)
        }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DEPRECATION")
private fun appSigningSha1(context: Context): String? = runCatching {
    val pm = context.packageManager
    val certs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        info.signingInfo?.apkContentsSigners
    } else {
        pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
    }
    val certBytes = certs?.firstOrNull()?.toByteArray() ?: return null
    val digest = java.security.MessageDigest.getInstance("SHA-1").digest(certBytes)
    digest.joinToString(":") { "%02X".format(it) }
}.getOrNull()
