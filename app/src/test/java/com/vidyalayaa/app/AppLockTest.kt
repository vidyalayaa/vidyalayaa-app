package com.vidyalayaa.app

import com.vidyalayaa.app.push.PushRegistrar
import com.vidyalayaa.app.security.APP_LOCK_TIMEOUT_OPTIONS
import com.vidyalayaa.app.security.AppLockAuthMode
import com.vidyalayaa.app.security.AppLockPolicyEngine
import com.vidyalayaa.app.security.DeviceSecuritySupport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {

    @Test
    fun testAppRestartLocksWhenEnabledAndSessionActive() {
        val engine = AppLockPolicyEngine { 1_000L }
        val locked = engine.onAppStart(
            hasActiveSession = true,
            enabled = true,
            securitySupported = true,
        )
        assertTrue(locked)
        assertTrue(engine.isLocked)
    }

    @Test
    fun testAppRestartDoesNotLockWhenSignedOutOrDisabledOrUnsupported() {
        val engine = AppLockPolicyEngine { 1_000L }
        assertFalse(engine.onAppStart(hasActiveSession = false, enabled = true, securitySupported = true))
        assertFalse(engine.onAppStart(hasActiveSession = true, enabled = false, securitySupported = true))
        assertFalse(engine.onAppStart(hasActiveSession = true, enabled = true, securitySupported = false))
    }

    @Test
    fun testBackgroundForegroundImmediateRelock() {
        var now = 10_000L
        val engine = AppLockPolicyEngine { now }
        engine.onAppStart(hasActiveSession = true, enabled = true, securitySupported = true)
        engine.onUnlocked()
        assertFalse(engine.isLocked)

        engine.onBackgrounded()
        now += 100L
        val relocked = engine.onForegrounded(
            hasActiveSession = true,
            enabled = true,
            securitySupported = true,
            timeoutSeconds = 0L,
        )
        assertTrue(relocked)
        assertTrue(engine.isLocked)
    }

    @Test
    fun testBackgroundForegroundRespectsConfigurableRelockTimeout() {
        var now = 50_000L
        val engine = AppLockPolicyEngine { now }
        engine.onAppStart(hasActiveSession = true, enabled = true, securitySupported = true)
        engine.onUnlocked()

        // Background for 20 seconds (< 60s timeout) -> remains unlocked
        engine.onBackgrounded()
        now += 20_000L
        assertFalse(
            engine.onForegrounded(
                hasActiveSession = true,
                enabled = true,
                securitySupported = true,
                timeoutSeconds = 60L,
            ),
        )
        assertFalse(engine.isLocked)

        // Background for 65 seconds (>= 60s timeout) -> relocks
        engine.onBackgrounded()
        now += 65_000L
        assertTrue(
            engine.onForegrounded(
                hasActiveSession = true,
                enabled = true,
                securitySupported = true,
                timeoutSeconds = 60L,
            ),
        )
        assertTrue(engine.isLocked)
    }

    @Test
    fun testSignOutClearsLockState() {
        val engine = AppLockPolicyEngine { 1_000L }
        engine.onAppStart(hasActiveSession = true, enabled = true, securitySupported = true)
        assertTrue(engine.isLocked)
        engine.onSignedOut()
        assertFalse(engine.isLocked)
    }

    @Test
    fun testDeviceSupportAndAuthModes() {
        assertFalse(DeviceSecuritySupport(biometricAvailable = false, deviceCredentialAvailable = false, biometricEnrolled = false).anySupported)
        assertTrue(DeviceSecuritySupport(biometricAvailable = true, deviceCredentialAvailable = false, biometricEnrolled = true).anySupported)
        assertTrue(DeviceSecuritySupport(biometricAvailable = false, deviceCredentialAvailable = true, biometricEnrolled = false).anySupported)
        assertTrue(DeviceSecuritySupport(biometricAvailable = true, deviceCredentialAvailable = true, biometricEnrolled = true).anySupported)

        assertEquals(AppLockAuthMode.BIOMETRIC_AND_CREDENTIAL, AppLockAuthMode.fromId("biometric_and_credential"))
        assertEquals(AppLockAuthMode.BIOMETRIC_ONLY, AppLockAuthMode.fromId("biometric_only"))
        assertEquals(AppLockAuthMode.DEVICE_CREDENTIAL, AppLockAuthMode.fromId("device_credential"))
        assertEquals(AppLockAuthMode.BIOMETRIC_AND_CREDENTIAL, AppLockAuthMode.fromId("unknown"))
        assertTrue(APP_LOCK_TIMEOUT_OPTIONS.any { it.seconds == 0L })
    }

    @Test
    fun testNotificationMaskingWhenAppLockEnabled() {
        val (lockedTitle, lockedBody) = PushRegistrar.maskNotificationIfLocked(
            appLockEnabled = true,
            title = "Aarav Sharma arrived at St. Xavier's",
            body = "Fee receipt #1024 for ₹5,000 received",
        )
        assertEquals("Vidyalayaa", lockedTitle)
        assertFalse(lockedBody.contains("Aarav"))
        assertFalse(lockedBody.contains("Xavier"))
        assertFalse(lockedBody.contains("5,000"))

        val (openTitle, openBody) = PushRegistrar.maskNotificationIfLocked(
            appLockEnabled = false,
            title = "Student arrival",
            body = "Checked in at school.",
        )
        assertEquals("Student arrival", openTitle)
        assertEquals("Checked in at school.", openBody)
    }
}
