package com.vidyalayaa.app

import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.Membership
import com.vidyalayaa.app.data.repo.RESOURCE_SPECS
import com.vidyalayaa.app.data.repo.WorkspaceSelection
import com.vidyalayaa.app.data.repo.decideWorkspace
import com.vidyalayaa.app.nfc.NfcBus
import com.vidyalayaa.app.util.DeepLinkBus
import com.vidyalayaa.app.util.formatDate
import com.vidyalayaa.app.util.formatMoney
import com.vidyalayaa.app.util.initials
import com.vidyalayaa.app.util.roleLabel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUnitTest {

    @Test
    fun testFormatInitials() {
        assertEquals("JD", "John Doe".initials())
        assertEquals("VA", "Vidyalayaa App".initials())
        assertEquals("V", "".initials())
    }

    @Test
    fun testRoleLabels() {
        assertEquals("School Admin", "school_admin".roleLabel())
        assertEquals("Principal", "principal".roleLabel())
        assertEquals("Teacher", "teacher".roleLabel())
        assertEquals("Parent", "parent".roleLabel())
        assertEquals("Student", "student".roleLabel())
        assertEquals("Super Admin", "SUPER_ADMIN".roleLabel())
    }

    @Test
    fun testDateFormatting() {
        assertEquals("15 Oct 2026", formatDate("2026-10-15"))
        assertEquals("1 Jan 2026", formatDate("2026-01-01"))
        assertEquals("—", formatDate(null))
        assertEquals("—", formatDate(""))
    }

    @Test
    fun testMoneyFormatting() {
        val formatted = formatMoney(12500.0, "INR")
        assertTrue(formatted.contains("12,500") || formatted.contains("12500"))
    }

    @Test
    fun testResourceSpecsIntegrity() {
        assertTrue(RESOURCE_SPECS.containsKey("students"))
        assertTrue(RESOURCE_SPECS.containsKey("teachers"))
        assertTrue(RESOURCE_SPECS.containsKey("classes"))
        assertTrue(RESOURCE_SPECS.containsKey("subjects"))
        assertTrue(RESOURCE_SPECS.containsKey("nfc_cards"))

        val studentSpec = RESOURCE_SPECS["students"]
        assertNotNull(studentSpec)
        assertEquals("students.read", studentSpec?.permission)
        assertEquals("students.write", studentSpec?.writePermission)
    }

    @Test
    fun testMeModelParsing() {
        val json = buildJsonObject {
            put("id", "user-123")
            put("full_name", "Jane Principal")
            put("email", "principal@vidyalayaa.org")
            put("security_mfa_required", false)
            put("memberships", buildJsonArray {
                add(buildJsonObject {
                    put("school_id", "school-456")
                    put("school_name", "St. Xavier's")
                    put("role", "principal")
                    put("timezone", "Asia/Kolkata")
                    put("permissions", buildJsonArray { })
                })
            })
            put("school", buildJsonObject {
                put("school_id", "school-456")
                put("school_name", "St. Xavier's")
                put("role", "principal")
                put("timezone", "Asia/Kolkata")
                put("permissions", buildJsonArray { })
            })
            put("features", buildJsonObject {
                put("assignments", true)
                put("nfc_attendance", true)
            })
            put("limits", buildJsonObject { })
        }

        val me = Me.from(json)
        assertEquals("user-123", me.id)
        assertEquals("Jane Principal", me.fullName)
        assertEquals("principal", me.role)
        assertEquals("St. Xavier's", me.school?.schoolName)
        assertTrue(me.features["assignments"] == true)
        assertTrue(me.features["nfc_attendance"] == true)
        assertFalse(me.isSuperAdmin)
    }

    @Test
    fun testNfcBus() {
        NfcBus.emit("04A2B3C4D5E680")
        assertEquals("04A2B3C4D5E680", NfcBus.lastTap.value?.cardUid)
        NfcBus.consume()
        assertEquals(null, NfcBus.lastTap.value)
    }

    @Test
    fun testMultiSchoolAccountNeedsPicker() {
        val decision = decideWorkspace(me(listOf(membership("a"), membership("b"))), "")
        assertTrue(decision is WorkspaceSelection.Choose)
    }

    @Test
    fun testMultiSchoolStoredSelectionIsReused() {
        val decision = decideWorkspace(me(listOf(membership("a"), membership("b"))), "b")
        assertEquals(WorkspaceSelection.Select("b"), decision)
    }

    @Test
    fun testStaleStoredSelectionFallsBackToFirstMembership() {
        val decision = decideWorkspace(me(listOf(membership("a"), membership("b"))), "gone")
        assertEquals(WorkspaceSelection.Select("a"), decision)
    }

    @Test
    fun testSingleMembershipIsSelectedAutomatically() {
        val decision = decideWorkspace(me(listOf(membership("only"))), "")
        assertEquals(WorkspaceSelection.Select("only"), decision)
    }

    @Test
    fun testAccountWithoutMembershipsIsEmpty() {
        val decision = decideWorkspace(me(emptyList()), "")
        assertTrue(decision is WorkspaceSelection.Empty)
    }

    @Test
    fun testResolvedSchoolIsActive() {
        val school = membership("a")
        val decision = decideWorkspace(me(listOf(school), school = school), "")
        assertTrue(decision is WorkspaceSelection.Active)
    }

    @Test
    fun testSuperAdminWithoutSchoolIsActive() {
        val decision = decideWorkspace(me(emptyList(), platformRole = "SUPER_ADMIN"), "")
        assertTrue(decision is WorkspaceSelection.Active)
    }

    private fun me(
        memberships: List<Membership>,
        school: Membership? = null,
        platformRole: String? = null,
    ) = Me(
        id = "user-1",
        fullName = "Test User",
        email = "user@example.com",
        memberships = memberships,
        platformRole = platformRole,
        school = school,
        features = emptyMap(),
        limits = emptyMap(),
        subscriptionStatus = null,
        securityMfaRequired = false,
        idleExpiresAt = null,
        locale = null,
    )

    private fun membership(schoolId: String) = Membership(
        schoolId = schoolId,
        schoolName = "School $schoolId",
        timezone = "Asia/Kolkata",
        role = "teacher",
        permissions = emptyList(),
    )
}
