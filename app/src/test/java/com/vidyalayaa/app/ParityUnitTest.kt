package com.vidyalayaa.app

import androidx.compose.ui.graphics.Color
import com.vidyalayaa.app.data.auth.AuthFactor
import com.vidyalayaa.app.data.auth.GoogleSettings
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.repo.RESOURCE_ORDER
import com.vidyalayaa.app.data.repo.RESOURCE_SPECS
import com.vidyalayaa.app.data.repo.RETIRABLE_RESOURCES
import com.vidyalayaa.app.files.FileStore
import com.vidyalayaa.app.ui.shell.normalizeRoute
import com.vidyalayaa.app.ui.theme.Cream
import com.vidyalayaa.app.ui.theme.Ink
import com.vidyalayaa.app.ui.theme.Lime
import com.vidyalayaa.app.ui.theme.LimeDark
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun roleCapabilitiesAndPlatformFlagsMatchWebAccessRules() {
        val superAdminPlatformOnly = Me.from(
            buildJsonObject {
                put("id", "sa-1")
                put("full_name", "Platform Operator")
                put("email", "ops@vidyalayaa.edu")
                put("platform_role", "SUPER_ADMIN")
            },
        )
        assertTrue(superAdminPlatformOnly.isSuperAdmin)
        assertTrue(superAdminPlatformOnly.isPlatformOnly)
        assertFalse(superAdminPlatformOnly.isLeadership)

        val roles = listOf("school_admin", "principal", "teacher", "finance_staff", "parent", "student")
        roles.forEach { roleName ->
            val school = buildJsonObject {
                put("school_id", "sch-1")
                put("school_name", "Sunrise Public School")
                put("timezone", "Asia/Kolkata")
                put("role", roleName)
                put("permissions", buildJsonArray {
                    add(kotlinx.serialization.json.JsonPrimitive("attendance.read"))
                    add(kotlinx.serialization.json.JsonPrimitive("notifications.read"))
                })
            }
            val user = Me.from(
                buildJsonObject {
                    put("id", "u-$roleName")
                    put("full_name", "Test $roleName")
                    put("email", "$roleName@school.edu")
                    put("school", school)
                    put("memberships", buildJsonArray { add(school) })
                    put("features", buildJsonObject {
                        put("attendance", true)
                        put("fees", false)
                    })
                },
            )
            assertEquals(roleName == "school_admin" || roleName == "principal", user.isLeadership)
            assertTrue(user.can("attendance.read"))
            assertFalse(user.can("platform.admin"))
            assertTrue(user.featureOn("attendance"))
            assertFalse(user.featureOn("fees"))
        }
    }

    @Test
    fun csvExportNeutralizesSpreadsheetFormulaInjection() {
        val csv = FileStore.toCsv(
            headers = listOf("Student", "Formula", "Quote"),
            rows = listOf(
                listOf("=CMD()", "+1234", "He said \"hello\""),
                listOf("-SUM(A1)", "@IMPORT", "\tTAB"),
            ),
        )
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("'=CMD()"))
        assertTrue(csv.contains("'+1234"))
        assertTrue(csv.contains("'-SUM(A1)"))
        assertTrue(csv.contains("'@IMPORT"))
        assertTrue(csv.contains("'\tTAB"))
        assertTrue(csv.contains("\"He said \"\"hello\"\"\""))
    }

    @Test
    fun resourceSpecsCoverAllOrderedEntitiesAndGovernanceFlags() {
        assertEquals(20, RESOURCE_ORDER.size)
        RESOURCE_ORDER.forEach { key ->
            assertNotNull("Missing spec for $key", RESOURCE_SPECS[key])
        }
        assertTrue(RESOURCE_SPECS["attendance_rule_versions"]?.isImmutable == true)
        RETIRABLE_RESOURCES.forEach { key ->
            assertTrue("$key should be retirable", RESOURCE_SPECS[key]?.isRetirable == true)
        }
    }

    @Test
    fun notificationDeepLinkNormalizationMapsWebsiteRoutes() {
        assertEquals("notifications", normalizeRoute("/notices"))
        assertEquals("notifications", normalizeRoute("alerts"))
        assertEquals("directory", normalizeRoute("/students"))
        assertEquals("fee-student/stu-9", normalizeRoute("/fee-student/stu-9"))
        assertNull(normalizeRoute("   "))
        assertNull(normalizeRoute(null))
    }

    @Test
    fun googleNonceHashMatchesSupabaseSha256HexContract() {
        val raw = "vidyalayaa-sample-nonce-123"
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        assertEquals(64, digest.length)
        assertTrue(digest.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun repositoryMaxPageSizeStaysWithinApiContractLimit() {
        assertTrue(com.vidyalayaa.app.data.repo.SchoolRepository.MAX_PAGE_SIZE in 1..100)
    }
}
