package com.vidyalayaa.app

import androidx.compose.ui.graphics.Color
import com.vidyalayaa.app.data.auth.AuthFactor
import com.vidyalayaa.app.data.auth.GoogleSettings
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.repo.RESOURCE_ORDER
import com.vidyalayaa.app.data.repo.RESOURCE_SPECS
import com.vidyalayaa.app.data.repo.RETIRABLE_RESOURCES
import com.vidyalayaa.app.files.FileStore
import com.vidyalayaa.app.push.NotificationBus
import com.vidyalayaa.app.push.evaluateNotificationDelta
import com.vidyalayaa.app.push.formatNotificationContent
import com.vidyalayaa.app.ui.auth.LoginMode
import com.vidyalayaa.app.ui.auth.initialLoginMode
import com.vidyalayaa.app.ui.resources.buildResourceBody
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import com.vidyalayaa.app.ui.shell.buildBottomTabs
import com.vidyalayaa.app.ui.shell.buildDrawerEntries
import com.vidyalayaa.app.ui.shell.normalizeRoute
import com.vidyalayaa.app.ui.theme.Cream
import com.vidyalayaa.app.ui.theme.Ink
import com.vidyalayaa.app.ui.theme.Lime
import com.vidyalayaa.app.ui.theme.LimeDark
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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

    @Test
    fun shellNavigationMatchesAllSixRolePermissionsAndGuards() {
        fun roleMe(
            role: String,
            perms: List<String>,
            features: Map<String, Boolean> = mapOf(
                "academics" to true,
                "attendance" to true,
                "assignments" to true,
                "timetable" to true,
                "fees" to true,
                "nfc_attendance" to true,
                "reports" to true,
            ),
        ): Me {
            val school = buildJsonObject {
                put("school_id", "sch-1")
                put("school_name", "Sunrise Public School")
                put("timezone", "Asia/Kolkata")
                put("role", role)
                put("permissions", buildJsonArray { perms.forEach { add(JsonPrimitive(it)) } })
            }
            return Me.from(
                buildJsonObject {
                    put("id", "u-$role")
                    put("full_name", "User $role")
                    put("email", "$role@school.edu")
                    put("school", school)
                    put("memberships", buildJsonArray { add(school) })
                    put("features", buildJsonObject { features.forEach { (k, v) -> put(k, v) } })
                },
            )
        }

        val adminRoutes = buildDrawerEntries(
            roleMe("school_admin", listOf("school.manage", "users.manage", "students.read", "academics.read", "attendance.read", "rules.read", "cards.read", "devices.read", "fees.read", "marks.read", "reports.export", "audit.read")),
            unreadCount = 2,
        ).map { it.route }.toSet()
        assertTrue(adminRoutes.containsAll(listOf("academics", "directory", "members", "security", "exports", "devices", "school-info", "resource/attendance_rule_versions", "resource/device_locations", "resource/exams")))

        val teacherRoutes = buildDrawerEntries(
            roleMe("teacher", listOf("classrooms.read", "attendance.read", "assignments.read", "timetable.read", "marks.read", "marks.write", "calendar.read")),
            unreadCount = 0,
        ).map { it.route }.toSet()
        assertTrue(teacherRoutes.containsAll(listOf("teacher/roster", "teacher/assessments/SUBJECT_TEST", "teacher/assessments/OFFICIAL", "homework", "school-info", "intelligence")))
        assertFalse(teacherRoutes.contains("resource/attendance_rule_versions"))
        assertFalse(teacherRoutes.contains("resource/device_locations"))
        assertFalse(teacherRoutes.contains("resource/exams"))
        assertFalse(teacherRoutes.contains("members"))
        assertFalse(teacherRoutes.contains("security") && teacherRoutes.contains("exports"))

        val principalTabs = buildBottomTabs(
            roleMe("principal", listOf("attendance.read", "students.read", "marks.read", "academics.read", "reports.export")),
        ).map { it.route }.toSet()
        assertTrue(principalTabs.containsAll(listOf("home", "attendance", "directory", "results", "_drawer")))

        val studentRoutes = buildDrawerEntries(
            roleMe("student", listOf("assignments.read", "timetable.read", "marks.read", "calendar.read", "notifications.read")),
            unreadCount = 1,
        ).map { it.route }.toSet()
        assertTrue(studentRoutes.containsAll(listOf("student/learning", "homework", "materials", "results", "student/profile", "school-info")))
        assertFalse(studentRoutes.contains("members"))

        val parentTabs = buildBottomTabs(
            roleMe("parent", listOf("calendar.read", "notifications.read")),
        ).map { it.route }.toSet()
        assertTrue(parentTabs.containsAll(listOf("home", "calendar", "notifications", "settings", "_drawer")))

        val parentRoutes = buildDrawerEntries(
            roleMe("parent", listOf("calendar.read", "notifications.read", "announcements.read")),
            unreadCount = 3,
        ).map { it.route }.toSet()
        assertTrue(parentRoutes.containsAll(listOf("home", "calendar", "notifications", "resource/announcements", "school-info")))

        val financeRoutes = buildDrawerEntries(
            roleMe("finance_staff", listOf("fees.read", "reports.export", "notifications.read")),
            unreadCount = 0,
        ).map { it.route }.toSet()
        assertTrue(financeRoutes.containsAll(listOf("fees", "reports", "school-info")))
        val financeTabs = buildBottomTabs(
            roleMe("finance_staff", listOf("fees.read", "reports.export", "notifications.read")),
        ).map { it.route }.toSet()
        assertTrue(financeTabs.containsAll(listOf("home", "fees", "notifications", "reports", "_drawer")))
    }

    @Test
    fun resourceBodyBuilderMatchesBackendZodContracts() {
        val ruleSpec = RESOURCE_SPECS.getValue("attendance_rule_versions")
        val ruleBodyCreate = buildResourceBody(
            spec = ruleSpec,
            values = mapOf(
                "day_type" to "REGULAR",
                "version_no" to "2",
                "effective_from" to "2026-04-01",
                "effective_to" to "",
                "rules" to """{"late_after_minutes":15,"grace_enabled":true}""",
            ),
            booleans = emptyMap(),
            creating = true,
        )
        assertTrue(ruleBodyCreate["rules"] is JsonObject)
        assertEquals(2, ruleBodyCreate["version_no"]?.jsonPrimitive?.int)
        assertFalse(ruleBodyCreate.containsKey("effective_to"))

        val ruleBodyEditCleared = buildResourceBody(
            spec = ruleSpec,
            values = mapOf(
                "day_type" to "REGULAR",
                "version_no" to "2",
                "effective_from" to "2026-04-01",
                "effective_to" to "",
                "rules" to """{"late_after_minutes":10}""",
            ),
            booleans = emptyMap(),
            creating = false,
        )
        assertEquals(JsonNull, ruleBodyEditCleared["effective_to"])

        val assignSpec = RESOURCE_SPECS.getValue("assignments")
        val assignEdit = buildResourceBody(
            spec = assignSpec,
            values = mapOf(
                "class_id" to "cls-1",
                "subject_id" to "",
                "kind" to "HOMEWORK",
                "title" to "Algebra sheet",
                "due_at" to "2026-12-01 08:30",
                "assigned_on" to "",
                "storage_path" to "",
            ),
            booleans = emptyMap(),
            creating = false,
        )
        assertEquals("2026-12-01T08:30:00Z", assignEdit["due_at"]?.jsonPrimitive?.contentOrNull)
        assertEquals(JsonNull, assignEdit["subject_id"])
        assertEquals(JsonNull, assignEdit["storage_path"])
        assertFalse(assignEdit.containsKey("assigned_on"))

        val ttBody = buildResourceBody(
            spec = RESOURCE_SPECS.getValue("timetable_entries"),
            values = mapOf(
                "class_id" to "c1",
                "subject_id" to "s1",
                "teacher_id" to "t1",
                "weekday" to "3",
                "starts_at" to "09:00",
                "ends_at" to "09:45",
            ),
            booleans = emptyMap(),
            creating = true,
        )
        assertEquals("3", ttBody["weekday"]?.jsonPrimitive?.contentOrNull)
    }

    @Test
    fun loginModeInitializesRecoveryOrPasswordCleanly() {
        assertEquals(LoginMode.PASSWORD, initialLoginMode(startRecovery = false))
        assertEquals(LoginMode.RECOVERY, initialLoginMode(startRecovery = true))
        assertEquals(setOf(LoginMode.PASSWORD, LoginMode.RECOVERY, LoginMode.OTP), LoginMode.entries.toSet())
    }

    @Test
    fun notificationFormatterHandlesNestedPayloadAndFlatParentRows() {
        val custom = kotlinx.serialization.json.buildJsonObject {
            put("id", "notif-1")
            put("kind", "CUSTOM")
            put("created_at", "2026-11-28T09:00:00Z")
            putJsonObject("payload") {
                put("title", "Unit Test Timetable")
                put("body", "Mathematics exam starts at 9:00 AM.")
                put("link", "/academics/exams")
            }
        }
        val formattedCustom = formatNotificationContent(custom)
        assertEquals("notif-1", formattedCustom.id)
        assertEquals("Unit Test Timetable", formattedCustom.title)
        assertEquals("Mathematics exam starts at 9:00 AM.", formattedCustom.body)
        assertEquals("CUSTOM", formattedCustom.kind)
        assertEquals("2026-11-28T09:00:00Z", formattedCustom.createdAt)
        assertEquals("/academics/exams", formattedCustom.link)

        val arrivalLate = kotlinx.serialization.json.buildJsonObject {
            put("id", "notif-2")
            put("kind", "STUDENT_ARRIVED")
            put("attendance_status", "LATE")
        }
        val formattedArrival = formatNotificationContent(arrivalLate)
        assertEquals("Student arrival", formattedArrival.title)
        assertEquals("Checked in at school (late).", formattedArrival.body)

        val feeReminder = kotlinx.serialization.json.buildJsonObject {
            put("id", "notif-3")
            put("kind", "FEE_REMINDER")
            put("fee_type", "Tuition")
            put("amount_due", 5000.0)
            put("amount_paid", 2000.0)
            put("currency", "INR")
            put("due_on", "2026-12-05")
            put("link", "/fees")
        }
        val formattedFee = formatNotificationContent(feeReminder)
        assertEquals("Tuition fee reminder", formattedFee.title)
        org.junit.Assert.assertTrue(formattedFee.body.contains("due on 2026-12-05"))
        org.junit.Assert.assertTrue(formattedFee.body.contains("3,000"))
        assertEquals("/fees", formattedFee.link)

        val announcement = kotlinx.serialization.json.buildJsonObject {
            put("id", "notif-4")
            put("kind", "ANNOUNCEMENT")
            put("title", "Winter Break Notice")
            put("body", "School closes on Friday.")
            put("link", "resource/announcements")
        }
        val formattedAnnouncement = formatNotificationContent(announcement)
        assertEquals("Winter Break Notice", formattedAnnouncement.title)
        assertEquals("School closes on Friday.", formattedAnnouncement.body)
        assertEquals("ANNOUNCEMENT", formattedAnnouncement.kind)
        assertEquals("resource/announcements", formattedAnnouncement.link)
    }

    @Test
    fun notificationDeltaSeedsWithoutAlertsAndNotifiesOnlyUnseenUnreadRows() {
        val items = listOf(
            kotlinx.serialization.json.buildJsonObject {
                put("id", "n1")
                put("kind", "CUSTOM")
                putJsonObject("payload") {
                    put("title", "First")
                    put("body", "First body")
                }
            },
            kotlinx.serialization.json.buildJsonObject {
                put("id", "n2")
                put("kind", "CUSTOM")
                putJsonObject("payload") {
                    put("title", "Second")
                    put("body", "Second body")
                }
            },
            kotlinx.serialization.json.buildJsonObject {
                put("id", "n3")
                put("kind", "CUSTOM")
                putJsonObject("payload") {
                    put("title", "Third")
                    put("body", "Third body")
                }
            },
        )
        val isRead = { obj: kotlinx.serialization.json.JsonObject ->
            obj["id"]?.jsonPrimitive?.contentOrNull == "n2"
        }

        val initial = evaluateNotificationDelta(
            items = items,
            isRead = isRead,
            alreadySeeded = false,
            seenIds = emptySet(),
        )
        assertEquals(2, initial.unreadCount)
        assertEquals(0, initial.newAlerts.size)
        assertEquals(listOf("n1", "n2", "n3"), initial.totalFetchedIds)

        val incremental = evaluateNotificationDelta(
            items = items,
            isRead = isRead,
            alreadySeeded = true,
            seenIds = setOf("n1"),
        )
        assertEquals(2, incremental.unreadCount)
        assertEquals(listOf("n3"), incremental.newAlerts.map { it.id })
        assertEquals("Third", incremental.newAlerts.single().title)
    }

    @Test
    fun notificationBusIncrementsMonotonically() {
        val before = NotificationBus.updates.value
        NotificationBus.emitUpdated()
        val afterFirst = NotificationBus.updates.value
        NotificationBus.emitUpdated()
        val afterSecond = NotificationBus.updates.value
        org.junit.Assert.assertTrue(afterFirst > before)
        org.junit.Assert.assertTrue(afterSecond > afterFirst)
    }

    @Test
    fun feePaymentReceivedNotificationFormatsCleanly() {
        val item = buildJsonObject {
            put("id", "pay-notif-1")
            put("kind", "FEE_PAYMENT_RECEIVED")
            put("created_at", "2026-11-29T10:00:00Z")
            putJsonObject("payload") {
                put("receipt_no", "ONL-1001")
                put("amount", "2500.00")
                put("currency", "INR")
                put("payment_method", "UPI")
            }
        }
        val formatted = formatNotificationContent(item)
        assertEquals("Payment receipt ONL-1001", formatted.title)
        assertTrue(formatted.body.contains("ONL-1001"))
        assertTrue(formatted.body.contains("2,500") || formatted.body.contains("2500"))
        assertEquals("FEE_PAYMENT_RECEIVED", formatted.kind)
    }

    @Test
    fun feeStatusNormalizationMapsAllLifecycleStates() {
        assertEquals("Paid", com.vidyalayaa.app.ui.fees.normalizeFeeStatusLabel("PAID"))
        assertEquals("Overdue", com.vidyalayaa.app.ui.fees.normalizeFeeStatusLabel("OVERDUE"))
        assertEquals("Partially Paid", com.vidyalayaa.app.ui.fees.normalizeFeeStatusLabel("PARTIAL"))
        assertEquals("Pending", com.vidyalayaa.app.ui.fees.normalizeFeeStatusLabel("UNPAID"))
        assertEquals("Waived", com.vidyalayaa.app.ui.fees.normalizeFeeStatusLabel("WAIVED"))
        assertEquals("Voided", com.vidyalayaa.app.ui.fees.normalizeFeeStatusLabel("VOIDED"))
    }

    @Test
    fun parseJwtSessionIdValidatesUuidClaims() {
        val valid = buildJsonObject { put("session_id", "123e4567-e89b-12d3-a456-426614174000") }
        val invalid = buildJsonObject { put("session_id", "not-a-uuid") }
        assertEquals("123e4567-e89b-12d3-a456-426614174000", com.vidyalayaa.app.data.auth.parseJwtSessionId(valid))
        assertNull(com.vidyalayaa.app.data.auth.parseJwtSessionId(invalid))
        assertNull(com.vidyalayaa.app.data.auth.parseJwtSessionId(null))
    }

    @Test
    fun authExceptionDetectsCaptchaAndCloudflareChallenges() {
        assertTrue(com.vidyalayaa.app.data.auth.AuthException("err", 400, "captcha_required").isCaptchaRequired)
        assertTrue(com.vidyalayaa.app.data.auth.AuthException("err", 403, "cloudflare_challenge").isCaptchaRequired)
        assertFalse(com.vidyalayaa.app.data.auth.AuthException("offline", 0, "OFFLINE").isCaptchaRequired)
    }

    @Test
    fun otaSyncStateMatchesPlatformRules() {
        assertEquals("NONE", com.vidyalayaa.app.ui.platform.otaSyncState(buildJsonObject { }).code)
        assertEquals(
            "UP_TO_DATE",
            com.vidyalayaa.app.ui.platform.otaSyncState(
                buildJsonObject {
                    put("assigned_ota_version", "1.4.0")
                    put("assigned_ota_enabled", true)
                    put("firmware_version", "1.4.0")
                },
            ).code,
        )
        assertEquals(
            "BLOCKED",
            com.vidyalayaa.app.ui.platform.otaSyncState(
                buildJsonObject {
                    put("assigned_ota_version", "1.4.0")
                    put("assigned_ota_enabled", true)
                    put("firmware_version", "1.3.0")
                    put("status", "ACTIVE")
                },
            ).code,
        )
        assertEquals(
            "PENDING_OTA",
            com.vidyalayaa.app.ui.platform.otaSyncState(
                buildJsonObject {
                    put("assigned_ota_version", "1.4.0")
                    put("assigned_ota_enabled", true)
                    put("firmware_version", "1.3.0")
                    put("status", "ACTIVE")
                    put("hardware_verified_at", "2026-12-06T10:00:00Z")
                    put("assigned_release_enabled", true)
                    put("hardware_model", "ESP32_ECO3_4MB")
                    put("assigned_release_hardware_model", "ESP32_ECO3_4MB")
                },
            ).code,
        )
        assertEquals("-52 dBm (Strong)", com.vidyalayaa.app.ui.platform.formatWifiSignal(-52))
        assertEquals("-88 dBm (Weak)", com.vidyalayaa.app.ui.platform.formatWifiSignal(-88))
    }

    @Test
    fun legalDocRoutesResolveCleanly() {
        assertEquals(com.vidyalayaa.app.ui.legal.LegalDoc.DISCLAIMER, com.vidyalayaa.app.ui.legal.parseLegalDoc("disclaimer"))
        assertEquals(com.vidyalayaa.app.ui.legal.LegalDoc.TERMS, com.vidyalayaa.app.ui.legal.parseLegalDoc("terms"))
        assertEquals(com.vidyalayaa.app.ui.legal.LegalDoc.PRIVACY, com.vidyalayaa.app.ui.legal.parseLegalDoc("privacy"))
        assertEquals(com.vidyalayaa.app.ui.legal.LegalDoc.PREFERENCES, com.vidyalayaa.app.ui.legal.parseLegalDoc("preferences"))
        assertEquals(com.vidyalayaa.app.ui.legal.LegalDoc.DISCLAIMER, com.vidyalayaa.app.ui.legal.parseLegalDoc("unknown"))
    }
}
