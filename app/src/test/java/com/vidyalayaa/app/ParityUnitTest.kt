package com.vidyalayaa.app

import androidx.compose.ui.graphics.Color
import com.vidyalayaa.app.data.auth.AuthFactor
import com.vidyalayaa.app.data.auth.GoogleSettings
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.ui.theme.Cream
import com.vidyalayaa.app.ui.theme.Ink
import com.vidyalayaa.app.ui.theme.Lime
import com.vidyalayaa.app.ui.theme.LimeDark
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParityUnitTest {

    @Test
    fun brandTokensMatchWebsiteThemeCss() {
        assertEquals(Color(0xFFF6F7F3), Cream)
        assertEquals(Color(0xFFC7F55B), Lime)
        assertEquals(Color(0xFF47651B), LimeDark)
        assertEquals(Color(0xFF171B16), Ink)
    }

    @Test
    fun googleClientIdConfiguredForNativeSignIn() {
        assertTrue(BuildConfig.GOOGLE_WEB_CLIENT_ID.endsWith(".apps.googleusercontent.com"))
    }

    @Test
    fun meAndFactorModelsParseWebsiteSessionFields() {
        val schoolJson = buildJsonObject {
            put("school_id", "sch-1")
            put("school_name", "Sunrise Public School")
            put("timezone", "Asia/Kolkata")
            put("role", "principal")
            put("permissions", buildJsonArray {})
        }
        val meJson = buildJsonObject {
            put("id", "user-1")
            put("full_name", "Aarav Sharma")
            put("email", "aarav@vidyalayaa.edu")
            put("security_mfa_required", true)
            put("school", schoolJson)
            put("memberships", buildJsonArray { add(schoolJson) })
        }
        val me = Me.from(meJson)
        assertEquals("Aarav Sharma", me.fullName)
        assertEquals("principal", me.role)
        assertEquals("Sunrise Public School", me.school?.schoolName)
        assertTrue(me.securityMfaRequired)

        val verified = AuthFactor(id = "f-1", name = "Authenticator", status = "verified", type = "totp")
        val unverified = AuthFactor(id = "f-2", name = "Draft", status = "unverified", type = "totp")
        assertTrue(verified.verified)
        assertFalse(unverified.verified)
        GoogleSettings.enabled = true
        assertEquals(true, GoogleSettings.enabled)
    }
}
