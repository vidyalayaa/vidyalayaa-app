package com.vidyalayaa.app.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.vidyalayaa.app.security.AppLockAuthMode
import com.vidyalayaa.app.security.AppLockUiState
import com.vidyalayaa.app.security.NativeBiometricAuthenticator
import com.vidyalayaa.app.ui.theme.brand

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

@Composable
fun AppLockScreen(
    lockState: AppLockUiState,
    onUnlocked: () -> Unit,
    onSignOut: () -> Unit,
) {
    BackHandler(enabled = true) {}

    val brand = MaterialTheme.brand
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmSignOut by remember { mutableStateOf(false) }

    val credentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            error = null
            onUnlocked()
        } else {
            error = "Verification was cancelled. Unlock to continue."
        }
    }

    fun triggerAuth(forceCredentialFallback: Boolean = false) {
        val host = activity ?: run {
            error = "Unable to start device authentication."
            return
        }
        error = null
        if (forceCredentialFallback) {
            val intent = NativeBiometricAuthenticator.createCredentialFallbackIntent(
                context = host,
                title = "Unlock Vidyalayaa",
                subtitle = "Enter your device PIN, pattern, or password",
            )
            if (intent != null) {
                credentialLauncher.launch(intent)
                return
            }
        }
        NativeBiometricAuthenticator.authenticate(
            activity = host,
            mode = lockState.authMode,
            onSuccess = {
                error = null
                onUnlocked()
            },
            onLaunchDeviceCredentialFallback = { intent ->
                credentialLauncher.launch(intent)
            },
            onError = { msg -> error = msg },
            onCancelled = { error = "Authentication cancelled. Tap Unlock to try again." },
        )
    }

    LaunchedEffect(lockState.isLocked) {
        if (lockState.isLocked) {
            triggerAuth()
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out of Vidyalayaa?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Signing out will end this device's session. You will need to sign in again with your email and password.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = brand.muted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmSignOut = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = brand.dangerInk),
                ) {
                    Text("Sign out")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") }
            },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = brand.surface,
            tonalElevation = 2.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(brand.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (lockState.support.biometricAvailable &&
                            lockState.authMode != AppLockAuthMode.DEVICE_CREDENTIAL
                        ) {
                            Icons.Rounded.Fingerprint
                        } else {
                            Icons.Rounded.Lock
                        },
                        contentDescription = null,
                        tint = brand.accentInk,
                        modifier = Modifier.size(36.dp),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Vidyalayaa is locked",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = brand.ink,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Verify your identity to access your school workspace. Notifications and app previews are hidden while locked.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = brand.muted,
                        textAlign = TextAlign.Center,
                    )
                }

                error?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.dangerInk.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.dangerInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = { triggerAuth() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = brand.accent,
                        contentColor = brand.onAccent,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = when {
                                lockState.authMode == AppLockAuthMode.DEVICE_CREDENTIAL ||
                                    !lockState.support.biometricAvailable -> "Unlock with device lock"
                                else -> "Unlock Vidyalayaa"
                            },
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (lockState.support.biometricAvailable &&
                    lockState.support.deviceCredentialAvailable &&
                    lockState.authMode != AppLockAuthMode.DEVICE_CREDENTIAL
                ) {
                    OutlinedButton(
                        onClick = { triggerAuth(forceCredentialFallback = true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Password,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Use PIN, pattern, or password")
                        }
                    }
                }

                TextButton(onClick = { confirmSignOut = true }) {
                    Text("Sign out", color = brand.muted)
                }
            }
        }
    }
}
