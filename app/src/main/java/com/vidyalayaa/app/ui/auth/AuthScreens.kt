package com.vidyalayaa.app.ui.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.BuildConfig
import com.vidyalayaa.app.data.auth.AuthException
import com.vidyalayaa.app.ui.components.ErrorState
import com.vidyalayaa.app.ui.components.LoadingState
import com.vidyalayaa.app.ui.components.LabeledField
import com.vidyalayaa.app.ui.components.PageHeading
import com.vidyalayaa.app.ui.components.SurfaceCard
import com.vidyalayaa.app.ui.theme.Ink
import com.vidyalayaa.app.ui.theme.Lime
import kotlinx.coroutines.launch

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

@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    textSize: TextUnit = 24.sp,
    showPeriod: Boolean = true,
    light: Boolean = true,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .rotate(-4f)
                .background(Lime, RoundedCornerShape((size.value * 0.28).dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxSize()) {
                Text(
                    text = "v",
                    color = Ink,
                    fontWeight = FontWeight.Black,
                    fontSize = (size.value * 0.85).sp,
                    lineHeight = 1.sp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 2.dp),
                )
                Box(
                    modifier = Modifier
                        .size((size.value * 0.16).dp)
                        .align(Alignment.BottomEnd)
                        .padding(end = (size.value * 0.15).dp, bottom = (size.value * 0.18).dp)
                        .background(Ink, CircleShape),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "vidyalayaa",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = textSize,
                    letterSpacing = (-1.0).sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (showPeriod) {
                Text(
                    text = ".",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = textSize,
                    ),
                    color = Lime,
                )
            }
        }
    }
}

@Composable
fun LoginScreen(
    container: AppContainer,
    onMfaRequired: (String) -> Unit,
    onAuthenticated: () -> Unit,
    onForgot: () -> Unit,
    onExplore: () -> Unit = {},
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var googleBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showCaptchaDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()

    fun submit(captchaToken: String? = null) {
        if (busy) return
        if (email.isBlank() || password.isBlank()) {
            error = "Enter your email and password."
            return
        }
        busy = true
        error = null
        scope.launch {
            try {
                val result = container.auth.signInWithPassword(email, password, captchaToken)
                if (result.needsMfa) {
                    val factor = result.factors.firstOrNull { it.verified }
                    if (factor != null) onMfaRequired(factor.id) else onAuthenticated()
                } else {
                    onAuthenticated()
                }
            } catch (e: Exception) {
                if (e is AuthException && e.isCaptchaRequired) {
                    showCaptchaDialog = true
                    error = "Security verification required. Complete the security check to sign in."
                } else {
                    error = e.message ?: "Sign-in failed."
                }
            } finally {
                busy = false
            }
        }
    }

    if (showCaptchaDialog) {
        TurnstileDialog(
            siteKey = BuildConfig.TURNSTILE_SITE_KEY,
            baseUrl = BuildConfig.WEB_URL,
            onSuccess = { token ->
                showCaptchaDialog = false
                submit(token)
            },
            onDismiss = { showCaptchaDialog = false },
            onOpenBrowser = {
                showCaptchaDialog = false
                val webUrl = BuildConfig.WEB_URL.trimEnd('/')
                openCustomTab(context, "$webUrl/login")
            },
        )
    }

    fun google() {
        if (googleBusy) return
        googleBusy = true
        error = null
        scope.launch {
            try {
                if (!container.auth.googleEnabled()) {
                    error = "Google sign-in is not enabled for this school. Use your email and password."
                    return@launch
                }
                val url = container.auth.beginGoogleSignIn()
                openCustomTab(context, url)
            } catch (e: Exception) {
                error = e.message ?: "Google sign-in could not start."
            } finally {
                googleBusy = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).imePadding()
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        // Top Nav: Brand on left, Explore button on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandMark(size = 36.dp, textSize = 22.sp)

            OutlinedButton(
                onClick = onExplore,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("Explore", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Hero Story Section (Matches web login-story)
        SurfaceCard {
            Column {
                Surface(
                    color = Lime.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = Lime,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "FOR THE PEOPLE WHO MAKE A SCHOOL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            ),
                            color = Lime,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Less scattered.\nMore connected.",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 32.sp,
                    ),
                )

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "A thoughtful home for your school's everyday. Students, staff, and families. Together.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp,
                )

                Spacer(Modifier.height(16.dp))
                val benefits = listOf(
                    Pair(Icons.Default.CheckCircle, "Every school day, accounted for."),
                    Pair(Icons.Default.Radio, "Every campus, connected."),
                    Pair(Icons.Default.Shield, "Every record, protected."),
                )
                benefits.forEach { (icon, text) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 3.dp),
                    ) {
                        Icon(icon, contentDescription = null, tint = Lime, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        // Form Section (Matches web login-form-box)
        Text(
            text = "YOUR SCHOOL, IN SYNC",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = Lime,
            ),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Good to see you.",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Sign in to your Vidyalayaa workspace.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(20.dp))

        // Google sign in on top (as on web)
        OutlinedButton(
            onClick = { google() },
            enabled = !googleBusy && !busy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            GoogleLogo(modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                if (googleBusy) "Opening Google…" else "Continue with Google",
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
            Text(
                text = "Or sign in with email",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            Box(Modifier.weight(1f).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
        }

        Spacer(Modifier.height(18.dp))

        LabeledField(
            label = "School email",
            value = email,
            onValueChange = { email = it; error = null },
            keyboardType = KeyboardType.Email,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; error = null },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (visible) "Hide password" else "Show password",
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = onForgot,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Text("Forgot password?", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            }
        }

        if (error != null) {
            Spacer(Modifier.height(6.dp))
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                Text(
                    error!!,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = { submit() },
            enabled = !busy,
            shape = RoundedCornerShape(14.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = Lime,
                contentColor = Ink,
            ),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Ink,
                )
            } else {
                Text("Sign in", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }

        Spacer(Modifier.height(24.dp))

        SurfaceCard {
            Text("New to Vidyalayaa?", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(4.dp))
            Text(
                "Ask your school for an invitation. Parents, students and staff join with the email address the school has on record.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp,
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(onClick = onExplore) {
                Text(
                    "Explore the platform",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Secure sign-in shared with the Vidyalayaa web platform.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun ForgotPasswordScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showCaptchaDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun performReset(captchaToken: String? = null) {
        if (email.isBlank()) {
            error = "Enter your email address."
            return
        }
        busy = true
        error = null
        scope.launch {
            try {
                container.auth.requestPasswordReset(email, captchaToken)
                sent = true
            } catch (e: Exception) {
                if (e is AuthException && e.isCaptchaRequired) {
                    showCaptchaDialog = true
                    error = "Security verification required. Complete the check or reset via browser."
                } else {
                    error = e.message ?: "Could not send reset link."
                }
            } finally {
                busy = false
            }
        }
    }

    if (showCaptchaDialog) {
        TurnstileDialog(
            siteKey = BuildConfig.TURNSTILE_SITE_KEY,
            baseUrl = BuildConfig.WEB_URL,
            onSuccess = { token ->
                showCaptchaDialog = false
                performReset(token)
            },
            onDismiss = { showCaptchaDialog = false },
            onOpenBrowser = {
                showCaptchaDialog = false
                val webUrl = BuildConfig.WEB_URL.trimEnd('/')
                openCustomTab(context, "$webUrl/login?recovery=1")
            },
        )
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
        PageHeading("Reset password", "We'll email a secure link", onBack = onBack)
        Column(Modifier.padding(horizontal = 20.dp)) {
            if (sent) {
                SurfaceCard {
                    Text("Check your inbox", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "If an account exists for $email, a password reset link is on its way. Open it on this device to continue.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LabeledField("Email", email, { email = it; error = null }, keyboardType = KeyboardType.Email)
                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { performReset() },
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) { Text(if (busy) "Sending…" else "Send reset link") }

                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        val webUrl = BuildConfig.WEB_URL.trimEnd('/')
                        openCustomTab(context, "$webUrl/login?recovery=1")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reset via Web Browser")
                }
            }
        }
    }
}

@Composable
fun ResetPasswordScreen(
    container: AppContainer,
    onDone: () -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(24.dp)) {
        Spacer(Modifier.height(30.dp))
        BrandMark()
        Spacer(Modifier.height(28.dp))
        Text("Choose a new password", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "Use at least 12 characters. Your other sessions stay signed in until they expire.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        LabeledField("New password", password, { password = it }, password = true)
        Spacer(Modifier.height(12.dp))
        LabeledField("Confirm password", confirm, { confirm = it }, password = true)
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error!!, color = MaterialTheme.colorScheme.error)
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
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) { Text(if (busy) "Saving…" else "Save password") }
    }
}

@Composable
fun MfaScreen(
    container: AppContainer,
    factorId: String,
    onVerified: () -> Unit,
    onCancel: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var challengeId by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun startChallenge() {
        scope.launch {
            try {
                challengeId = container.auth.challengeMfa(factorId)
            } catch (e: Exception) {
                error = e.message
            }
        }
    }
    androidx.compose.runtime.LaunchedEffect(factorId) { startChallenge() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(24.dp)) {
        Spacer(Modifier.height(30.dp))
        BrandMark()
        Spacer(Modifier.height(28.dp))
        Text("Two-step verification", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "Enter the 6-digit code from your authenticator app.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = code,
            onValueChange = { value -> code = value.filter(Char::isDigit).take(6) },
            label = { Text("Authenticator code") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(error!!, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { error = null; startChallenge() }) { Text("Get a new challenge") }
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                val challenge = challengeId
                if (challenge == null) { error = "Waiting for the challenge. Tap retry."; return@Button }
                if (code.length != 6) { error = "Enter all six digits."; return@Button }
                busy = true; error = null
                scope.launch {
                    try {
                        container.auth.verifyMfa(factorId, challenge, code)
                        onVerified()
                    } catch (e: Exception) {
                        error = e.message
                        code = ""
                        startChallenge()
                    } finally { busy = false }
                }
            },
            enabled = !busy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) { Text(if (busy) "Verifying…" else "Verify") }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Use a different account") }
    }
}

@Composable
fun NoWorkspaceScreen(
    message: String?,
    email: String?,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        BrandMark()
        Spacer(Modifier.height(24.dp))
        Text("No school workspace yet", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            message ?: "Your account is signed in${if (email.isNullOrBlank()) "" else " as $email"}, but it is not linked to a school. Ask your school administrator for an invitation, then sign in again.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRetry, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Check again")
        }
        TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
    }
}

@Composable
fun BootScreen() = LoadingState("Connecting to your school…")

@Composable
fun BootErrorScreen(message: String, offline: Boolean, onRetry: () -> Unit, onSignOut: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        BrandMark()
        Spacer(Modifier.height(20.dp))
        ErrorState(message, offline, onRetry = onRetry)
        TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
    }
}

internal fun openCustomTab(context: Context, url: String) {
    val intent = CustomTabsIntent.Builder()
        .setShowTitle(true)
        .build()
    intent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { intent.launchUrl(context, Uri.parse(url)) }
        .onFailure {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
}
