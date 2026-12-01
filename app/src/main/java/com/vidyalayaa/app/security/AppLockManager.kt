package com.vidyalayaa.app.security

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.vidyalayaa.app.data.local.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLockAuthMode(
    val id: String,
    val label: String,
    val description: String,
) {
    BIOMETRIC_AND_CREDENTIAL(
        id = "biometric_and_credential",
        label = "Biometrics & device lock",
        description = "Use fingerprint, face, or your phone's PIN, pattern, or password",
    ),
    BIOMETRIC_ONLY(
        id = "biometric_only",
        label = "Biometrics only",
        description = "Prefer fingerprint or face unlock with device lock fallback if needed",
    ),
    DEVICE_CREDENTIAL(
        id = "device_credential",
        label = "Device PIN, pattern, or password",
        description = "Unlock using your phone's screen lock credentials",
    );

    companion object {
        fun fromId(id: String?): AppLockAuthMode =
            entries.firstOrNull { it.id == id } ?: BIOMETRIC_AND_CREDENTIAL
    }
}

data class AppLockTimeoutOption(
    val seconds: Long,
    val label: String,
)

val APP_LOCK_TIMEOUT_OPTIONS = listOf(
    AppLockTimeoutOption(0L, "Immediately"),
    AppLockTimeoutOption(30L, "After 30 seconds"),
    AppLockTimeoutOption(60L, "After 1 minute"),
    AppLockTimeoutOption(300L, "After 5 minutes"),
    AppLockTimeoutOption(900L, "After 15 minutes"),
)

data class DeviceSecuritySupport(
    val biometricAvailable: Boolean,
    val deviceCredentialAvailable: Boolean,
    val biometricEnrolled: Boolean,
) {
    val anySupported: Boolean get() = biometricAvailable || deviceCredentialAvailable
}

/**
 * Pure Kotlin state & relock timeout engine for App Lock.
 * Separated from Android UI/BiometricPrompt so background/foreground, timeout,
 * and restart behavior can be unit-tested deterministically.
 */
class AppLockPolicyEngine(
    private val elapsedRealtimeMs: () -> Long = { SystemClock.elapsedRealtime() },
) {
    var isLocked: Boolean = false
        private set

    private var lastBackgroundedAtMs: Long? = null

    fun onAppStart(
        hasActiveSession: Boolean,
        enabled: Boolean,
        securitySupported: Boolean,
    ): Boolean {
        lastBackgroundedAtMs = null
        isLocked = enabled && hasActiveSession && securitySupported
        return isLocked
    }

    fun onBackgrounded() {
        if (!isLocked && lastBackgroundedAtMs == null) {
            lastBackgroundedAtMs = elapsedRealtimeMs()
        }
    }

    fun onForegrounded(
        hasActiveSession: Boolean,
        enabled: Boolean,
        securitySupported: Boolean,
        timeoutSeconds: Long,
    ): Boolean {
        if (!enabled || !hasActiveSession || !securitySupported) {
            isLocked = false
            lastBackgroundedAtMs = null
            return false
        }
        if (isLocked) {
            lastBackgroundedAtMs = null
            return true
        }
        val bgAt = lastBackgroundedAtMs
        lastBackgroundedAtMs = null
        if (bgAt != null) {
            val elapsedMs = (elapsedRealtimeMs() - bgAt).coerceAtLeast(0L)
            if (elapsedMs >= timeoutSeconds.coerceAtLeast(0L) * 1000L) {
                isLocked = true
            }
        }
        return isLocked
    }

    fun onUnlocked() {
        isLocked = false
        lastBackgroundedAtMs = null
    }

    fun onSignedOut() {
        isLocked = false
        lastBackgroundedAtMs = null
    }

    fun onSettingChanged(enabled: Boolean) {
        if (!enabled) {
            isLocked = false
            lastBackgroundedAtMs = null
        }
    }
}

data class AppLockUiState(
    val enabled: Boolean = false,
    val authMode: AppLockAuthMode = AppLockAuthMode.BIOMETRIC_AND_CREDENTIAL,
    val timeoutSeconds: Long = 0L,
    val isLocked: Boolean = false,
    val support: DeviceSecuritySupport = DeviceSecuritySupport(
        biometricAvailable = false,
        deviceCredentialAvailable = false,
        biometricEnrolled = false,
    ),
)

class AppLockController(
    private val context: Context,
    private val settings: AppSettings,
) {
    private val engine = AppLockPolicyEngine()
    private val _state = MutableStateFlow(readState())
    val state: StateFlow<AppLockUiState> = _state.asStateFlow()

    fun refreshSupport(): DeviceSecuritySupport {
        val support = NativeBiometricAuthenticator.inspectSupport(context)
        if (!support.anySupported && settings.appLockEnabled) {
            settings.appLockEnabled = false
            engine.onSettingChanged(false)
        }
        _state.value = readState(support)
        return support
    }

    fun onAppStart(hasActiveSession: Boolean) {
        val support = NativeBiometricAuthenticator.inspectSupport(context)
        engine.onAppStart(hasActiveSession, settings.appLockEnabled, support.anySupported)
        _state.value = readState(support)
    }

    fun onBackgrounded() {
        if (settings.appLockEnabled) {
            engine.onBackgrounded()
        }
    }

    fun onForegrounded(hasActiveSession: Boolean) {
        val support = NativeBiometricAuthenticator.inspectSupport(context)
        engine.onForegrounded(
            hasActiveSession = hasActiveSession,
            enabled = settings.appLockEnabled,
            securitySupported = support.anySupported,
            timeoutSeconds = settings.appLockTimeoutSeconds,
        )
        _state.value = readState(support)
    }

    fun unlock() {
        engine.onUnlocked()
        _state.value = readState()
    }

    fun onSignedOut() {
        engine.onSignedOut()
        _state.value = readState()
    }

    fun setEnabled(enabled: Boolean) {
        settings.appLockEnabled = enabled
        engine.onSettingChanged(enabled)
        _state.value = readState()
    }

    fun setAuthMode(mode: AppLockAuthMode) {
        settings.appLockAuthMode = mode.id
        _state.value = readState()
    }

    fun setTimeoutSeconds(seconds: Long) {
        settings.appLockTimeoutSeconds = seconds
        _state.value = readState()
    }

    private fun readState(
        support: DeviceSecuritySupport = NativeBiometricAuthenticator.inspectSupport(context),
    ): AppLockUiState = AppLockUiState(
        enabled = settings.appLockEnabled && support.anySupported,
        authMode = AppLockAuthMode.fromId(settings.appLockAuthMode),
        timeoutSeconds = settings.appLockTimeoutSeconds,
        isLocked = engine.isLocked && settings.appLockEnabled && support.anySupported,
        support = support,
    )
}

object NativeBiometricAuthenticator {

    fun inspectSupport(context: Context): DeviceSecuritySupport {
        val biometricManager = BiometricManager.from(context)
        val biometricStatus = biometricManager.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
        val biometricAvailable = biometricStatus == BiometricManager.BIOMETRIC_SUCCESS
        val biometricEnrolled = biometricStatus != BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val deviceCredentialAvailable = keyguard?.isDeviceSecure == true
        return DeviceSecuritySupport(
            biometricAvailable = biometricAvailable,
            deviceCredentialAvailable = deviceCredentialAvailable,
            biometricEnrolled = biometricEnrolled,
        )
    }

    @Suppress("DEPRECATION")
    fun createCredentialFallbackIntent(
        context: Context,
        title: String,
        subtitle: String,
    ): Intent? {
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return null
        if (!keyguard.isDeviceSecure) return null
        return keyguard.createConfirmDeviceCredentialIntent(title, subtitle)
    }

    fun authenticate(
        activity: FragmentActivity,
        mode: AppLockAuthMode,
        title: String = "Unlock Vidyalayaa",
        subtitle: String = "Verify your identity to access your school workspace",
        onSuccess: () -> Unit,
        onLaunchDeviceCredentialFallback: (Intent) -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit,
    ) {
        if (activity.isFinishing || activity.isDestroyed) return
        val support = inspectSupport(activity)
        if (!support.anySupported) {
            onError("No biometric or screen lock security is configured on this device.")
            return
        }

        val preferCredentialOnly = mode == AppLockAuthMode.DEVICE_CREDENTIAL || !support.biometricAvailable
        if (preferCredentialOnly && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val intent = createCredentialFallbackIntent(activity, title, subtitle)
            if (intent != null) {
                onLaunchDeviceCredentialFallback(intent)
            } else {
                onError("Device screen lock is unavailable.")
            }
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                when (errorCode) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON -> {
                        if (support.deviceCredentialAvailable) {
                            val intent = createCredentialFallbackIntent(activity, title, subtitle)
                            if (intent != null) {
                                onLaunchDeviceCredentialFallback(intent)
                                return
                            }
                        }
                        onCancelled()
                    }
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED,
                    -> onCancelled()
                    BiometricPrompt.ERROR_LOCKOUT,
                    BiometricPrompt.ERROR_LOCKOUT_PERMANENT,
                    -> {
                        if (support.deviceCredentialAvailable && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                            val intent = createCredentialFallbackIntent(activity, title, subtitle)
                            if (intent != null) {
                                onLaunchDeviceCredentialFallback(intent)
                                return
                            }
                        }
                        onError(errString.toString().ifBlank { "Too many attempts. Try again or use device lock." })
                    }
                    else -> onError(errString.toString().ifBlank { "Authentication failed." })
                }
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setConfirmationRequired(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val authenticators = when {
                mode == AppLockAuthMode.DEVICE_CREDENTIAL -> DEVICE_CREDENTIAL
                mode == AppLockAuthMode.BIOMETRIC_AND_CREDENTIAL && support.deviceCredentialAvailable ->
                    BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL
                else -> BIOMETRIC_STRONG or BIOMETRIC_WEAK
            }
            builder.setAllowedAuthenticators(authenticators)
            if ((authenticators and DEVICE_CREDENTIAL) == 0) {
                builder.setNegativeButtonText(
                    if (support.deviceCredentialAvailable) "Use device PIN / password" else "Cancel",
                )
            }
        } else {
            builder.setAllowedAuthenticators(BIOMETRIC_WEAK)
            builder.setNegativeButtonText(
                if (support.deviceCredentialAvailable) "Use device PIN / password" else "Cancel",
            )
        }

        runCatching {
            prompt.authenticate(builder.build())
        }.onFailure { error ->
            onError(error.message ?: "Could not start biometric prompt.")
        }
    }
}
