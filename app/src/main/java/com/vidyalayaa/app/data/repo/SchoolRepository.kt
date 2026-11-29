package com.vidyalayaa.app.data.repo

import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.Paged
import com.vidyalayaa.app.data.model.array
import com.vidyalayaa.app.data.model.objects
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.data.net.ApiClient
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/**
 * Thin domain facade over the existing Express API. Every call lands on the
 * same endpoints, permissions and RLS policies the website uses.
 */
class SchoolRepository(
    private val api: ApiClient,
) {
    suspend fun me(): Me {
        val value = api.get("/me")
        val obj = value as? JsonObject ?: JsonObject(emptyMap())
        return Me.from(obj)
    }

    suspend fun dashboard(): JsonObject = api.get("/dashboard").jsonObject

    suspend fun resourceList(
        resource: String,
        page: Int = 1,
        pageSize: Int = 25,
        search: String? = null,
        filters: Map<String, String?> = emptyMap(),
    ): Paged {
        val query = buildMap {
            put("page", page.toString())
            put("page_size", pageSize.toString())
            if (!search.isNullOrBlank()) put("q", search.trim())
            filters.forEach { (key, value) -> if (!value.isNullOrBlank()) put(key, value) }
        }
        return Paged.from(api.get("/resources/$resource", query))
    }

    suspend fun resource(resource: String, id: String): JsonObject =
        api.get("/resources/$resource/$id").jsonObject

    suspend fun resourceForEdit(resource: String, id: String): JsonObject =
        api.get("/resources/$resource/$id").jsonObject.let { root ->
            root.obj("data") ?: root
        }

    suspend fun create(resource: String, values: JsonObject): JsonObject =
        api.post("/resources/$resource", values).jsonObject.let { it.obj("data") ?: it }

    suspend fun update(resource: String, id: String, values: JsonObject): JsonObject =
        api.patch("/resources/$resource/$id", values).jsonObject.let { it.obj("data") ?: it }

    suspend fun delete(resource: String, id: String) {
        api.delete("/resources/$resource/$id")
    }

    suspend fun lookup(resource: String, search: String? = null): List<JsonObject> =
        resourceList(resource, pageSize = 100, search = search).data

    suspend fun members(page: Int = 1, search: String? = null, status: String? = null): JsonElement {
        val query = buildMap {
            put("page", page.toString())
            put("page_size", "50")
            if (!search.isNullOrBlank()) put("q", search)
            if (!status.isNullOrBlank()) put("status", status)
        }
        return api.get("/memberships", query)
    }

    suspend fun memberCounts(): JsonObject = api.get("/memberships/counts").jsonObject

    suspend fun invitations(): List<JsonObject> =
        api.get("/invitations").jsonObject.let { root ->
            root.objects("data").ifEmpty { root.objects("invitations") }
        }

    suspend fun updateMember(id: String, body: JsonObject): JsonElement =
        api.patch("/memberships/$id", body)

    suspend fun removeMember(id: String): JsonElement = api.delete("/memberships/$id")

    suspend fun parentChildren(): List<JsonObject> =
        api.get("/parent/children").jsonObject.objects("data")

    suspend fun parentSection(childId: String, section: String, query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/parent/children/$childId/$section", query).jsonObject

    suspend fun parentProfile(childId: String): JsonObject =
        api.get("/parent/children/$childId/profile").jsonObject

    suspend fun attendanceOptions(): JsonObject = api.get("/attendance/calendar/options").jsonObject

    suspend fun attendanceCalendar(query: Map<String, String?>): JsonObject =
        api.get("/attendance/calendar", query).jsonObject

    suspend fun attendanceDay(query: Map<String, String?>): JsonObject =
        api.get("/attendance/calendar/day", query).jsonObject

    suspend fun attendanceStudents(classId: String, search: String? = null): List<JsonObject> =
        api.get(
            "/attendance/calendar/students",
            mapOf("class_id" to classId, "page_size" to "100", "q" to search),
        ).jsonObject.objects("data")

    suspend fun classes(): List<JsonObject> = lookup("classes")

    suspend fun subjects(): List<JsonObject> = lookup("subjects")

    suspend fun students(search: String? = null): List<JsonObject> = lookup("students", search)

    suspend fun feeOptions(): JsonObject = api.get("/fees/options").jsonObject

    suspend fun feeStudents(sessionId: String, search: String? = null): List<JsonObject> =
        api.get(
            "/fees/students",
            mapOf("academic_session_id" to sessionId, "search" to search, "page_size" to "100"),
        ).jsonObject.objects("data")

    suspend fun feeStudent(id: String, sessionId: String): JsonObject =
        api.get("/fees/students/$id", mapOf("academic_session_id" to sessionId)).jsonObject

    suspend fun feeAssessments(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/fees/assessments", query).jsonObject

    suspend fun feePayments(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/fees/payments", query).jsonObject

    suspend fun examinations(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/results/examinations", query).jsonObject

    suspend fun examStudents(examId: String, query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/results/exams/$examId/students", query).jsonObject

    suspend fun examStudent(examId: String, studentId: String): JsonObject =
        api.get("/results/exams/$examId/students/$studentId").jsonObject

    suspend fun analytics(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/results/analytics", query).jsonObject

    suspend fun intelligence(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/academic-intelligence/performance", query).jsonObject

    suspend fun intelligenceSelection(): JsonObject =
        api.get("/academic-intelligence/selection").jsonObject

    suspend fun academicIntelligence(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/academic-intelligence", query).jsonObject

    suspend fun guidance(query: Map<String, String?>, body: JsonObject): JsonObject =
        api.post("/academic-intelligence/guidance${queryString(query)}", body).jsonObject

    suspend fun homeworkDiary(query: Map<String, String?>): JsonObject =
        api.get("/homework/diary", query).jsonObject

    suspend fun timetableMine(): JsonObject = api.get("/timetable/mine").jsonObject

    suspend fun timetableClasses(): List<JsonObject> =
        api.get("/timetable/classes", mapOf("page_size" to "100"))
            .jsonObject.objects("data")

    suspend fun timetableClass(classId: String, sessionId: String?): JsonObject =
        api.get("/timetable/classes/$classId/entries", mapOf("academic_session_id" to sessionId)).jsonObject

    suspend fun calendarEvents(query: Map<String, String?>): JsonObject =
        api.get("/calendar/events", query).jsonObject

    suspend fun notifications(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/notifications", query).jsonObject

    suspend fun markNotificationRead(id: String) {
        api.patch("/notifications/$id", buildJsonObject { put("read", true) })
    }

    suspend fun corrections(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/corrections", query).jsonObject

    suspend fun reports(): JsonObject = api.get("/reports").jsonObject

    suspend fun audit(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/audit", query).jsonObject

    suspend fun schoolProfile(): JsonObject = api.get("/school-profile").jsonObject

    suspend fun subscription(): JsonObject = api.get("/subscription").jsonObject

    suspend fun registerPushToken(token: String): JsonObject =
        api.post("/push-tokens", buildJsonObject {
            put("token", token)
            put("platform", "ANDROID")
        }).jsonObject

    suspend fun unregisterPushToken(hash: String) {
        api.delete("/push-tokens", buildJsonObject { put("token_hash", hash) })
    }

    suspend fun studentAcademics(): JsonObject = api.get("/student/academics").jsonObject

    suspend fun studentLearning(): JsonObject = studentAcademics()

    suspend fun studentResults(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/student/results", query).jsonObject

    suspend fun studentProfile(): JsonObject = api.get("/student/profile").jsonObject

    suspend fun studentMaterials(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/materials", query).jsonObject

    suspend fun activeSupportAccess(): JsonObject = api.get("/support-access").jsonObject

    suspend fun organizationCampuses(): JsonObject = api.get("/organization/campuses").jsonObject

    suspend fun supportAccess(): JsonObject =
        try {
            api.get("/support-grants").jsonObject
        } catch (_: Throwable) {
            supportRequests()
        }

    suspend fun supportGrants(): JsonObject = api.get("/support-grants").jsonObject

    suspend fun supportRequests(): JsonObject = api.get("/support-requests").jsonObject

    suspend fun createSupportRequest(body: JsonObject): JsonElement =
        api.post("/support-requests", body, idempotencyKey = java.util.UUID.randomUUID().toString())

    suspend fun accountSessions(): JsonObject = api.get("/account/sessions").jsonObject

    suspend fun endSession(id: String): JsonElement = api.delete("/account/sessions/$id")

    suspend fun endOtherSessions(): JsonElement =
        api.post("/account/sessions/logout-others", buildJsonObject { })

    suspend fun securityPolicy(): JsonObject = api.get("/school/security").jsonObject

    suspend fun devices(): JsonObject = api.get("/devices").jsonObject

    suspend fun deviceHealth(id: String): JsonObject =
        api.get("/devices/$id/health", mapOf("kind" to "heartbeats")).jsonObject

    suspend fun reportSessions(search: String? = null): JsonObject =
        api.get("/reports/academic-sessions", mapOf("search" to search, "page_size" to "100")).jsonObject

    suspend fun createReport(body: JsonObject): JsonElement =
        api.post("/reports", body, idempotencyKey = java.util.UUID.randomUUID().toString())

    suspend fun reportDownload(id: String): JsonObject = api.get("/reports/$id/download").jsonObject

    suspend fun invitationCandidates(role: String, search: String? = null): JsonObject =
        api.get(
            "/invitation-candidates",
            mapOf("role" to role, "search" to search, "page_size" to "100"),
        ).jsonObject

    suspend fun createInvitation(body: JsonObject): JsonElement =
        api.post("/invitations", body)

    suspend fun resendInvitation(id: String): JsonElement =
        api.post("/invitations/$id/resend", buildJsonObject { })

    suspend fun cancelInvitation(id: String): JsonElement =
        api.post("/invitations/$id/cancel", buildJsonObject { })

    suspend fun correctionDecision(id: String, approve: Boolean): JsonElement =
        api.post("/corrections/$id/decision", buildJsonObject { put("approve", approve) })

    suspend fun createCorrection(body: JsonObject): JsonElement =
        api.post("/corrections", body, idempotencyKey = java.util.UUID.randomUUID().toString())

    suspend fun updateSchool(body: JsonObject): JsonElement = api.patch("/school", body)

    suspend fun pendingInvitations(): List<JsonObject> =
        api.get("/invitations/pending").jsonObject.objects("data")

    suspend fun respondInvitation(id: String, accept: Boolean): JsonObject =
        api.post(
            "/invitations/$id/respond",
            buildJsonObject { put("accept", accept) },
        ).jsonObject

    suspend fun accountCredentials(): JsonObject = api.get("/account/credentials").jsonObject

    suspend fun feeReports(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/fees/reports", query).jsonObject

    suspend fun familyProfile(): JsonObject = api.get("/profile/family").jsonObject

    suspend fun studentOverview(studentId: String): JsonObject =
        api.get("/students/$studentId/overview").jsonObject

    suspend fun analyticsOverview(studentId: String? = null): JsonObject =
        api.get("/analytics", if (studentId.isNullOrBlank()) emptyMap() else mapOf("student_id" to studentId)).jsonObject

    suspend fun teachingClasses(): List<JsonObject> =
        api.get("/teaching/classes").jsonObject.objects("data")

    suspend fun exports(page: Int = 1): JsonObject =
        api.get("/exports", mapOf("page" to page.toString())).jsonObject

    suspend fun createExport(format: String, reason: String): JsonObject =
        api.post(
            "/exports",
            buildJsonObject {
                put("format", format)
                if (reason.isNotBlank()) put("reason", reason)
            },
            idempotencyKey = java.util.UUID.randomUUID().toString(),
        ).jsonObject

    suspend fun exportFiles(id: String): JsonObject = api.get("/exports/$id").jsonObject

    // --- Account activity, preferences, staff/student photos & uploads ---

    suspend fun reportSessionActivity() {
        runCatching { api.post("/account/sessions/activity", buildJsonObject { }) }
    }

    suspend fun profilePreferences(): JsonObject = api.get("/profile/preferences").jsonObject

    suspend fun updateProfilePreferences(body: JsonObject): JsonObject =
        api.put("/profile/preferences", body).jsonObject

    suspend fun myPhotoReference(): JsonObject? =
        runCatching { api.get("/profiles/me/photo-reference") as? JsonObject }.getOrNull()

    suspend fun staffProfile(id: String = "me"): JsonObject = api.get("/profiles/staff/$id").jsonObject

    suspend fun updateStaffProfile(id: String, body: JsonObject): JsonObject =
        api.patch("/profiles/staff/$id", body).jsonObject

    suspend fun createStaffProfileFromMembership(membershipId: String): JsonObject =
        api.post("/profiles/staff/from-membership/$membershipId", buildJsonObject { }).jsonObject

    suspend fun uploadProfilePhoto(
        kind: String,
        id: String,
        jpegBytes: ByteArray,
        expectedPhotoId: String? = null,
        replace: Boolean = false,
    ): JsonObject {
        val parts = buildList {
            if (!expectedPhotoId.isNullOrBlank()) {
                add(com.vidyalayaa.app.data.net.MultipartPart("expected_photo_id", value = expectedPhotoId))
            }
            add(com.vidyalayaa.app.data.net.MultipartPart("replace", value = if (replace) "true" else "false"))
            add(
                com.vidyalayaa.app.data.net.MultipartPart(
                    name = "image",
                    bytes = jpegBytes,
                    fileName = "photo.jpg",
                    mediaType = "image/jpeg",
                ),
            )
        }
        return api.upload("/profiles/$kind/$id/photo", parts, method = "PUT").jsonObject
    }

    suspend fun deleteProfilePhoto(kind: String, id: String, expectedPhotoId: String? = null): JsonObject =
        api.delete(
            "/profiles/$kind/$id/photo",
            expectedPhotoId?.takeIf { it.isNotBlank() }?.let { buildJsonObject { put("expected_photo_id", it) } },
        ).jsonObject

    suspend fun photoCandidates(kind: String, search: String? = null): JsonObject =
        api.get("/profiles/$kind/candidates", mapOf("search" to search, "page_size" to "100")).jsonObject

    suspend fun previewPhotoImport(kind: String, zipBytes: ByteArray, fileName: String): JsonObject =
        api.upload(
            "/profiles/$kind/photos/preview",
            listOf(com.vidyalayaa.app.data.net.MultipartPart("archive", bytes = zipBytes, fileName = fileName, mediaType = "application/zip")),
        ).jsonObject

    suspend fun commitPhotoImport(kind: String, zipBytes: ByteArray, fileName: String, manifestJson: String): JsonObject =
        api.upload(
            "/profiles/$kind/photos/import",
            listOf(
                com.vidyalayaa.app.data.net.MultipartPart("archive", bytes = zipBytes, fileName = fileName, mediaType = "application/zip"),
                com.vidyalayaa.app.data.net.MultipartPart("manifest", value = manifestJson),
            ),
        ).jsonObject

    // --- Resources retire & lookups ---

    suspend fun retireResource(resource: String, id: String, reason: String): JsonObject =
        api.post("/resources/$resource/$id/retire", buildJsonObject {
            put("reason", reason)
        }).jsonObject

    // --- Attendance events, reviews, manual & bulk write ---

    suspend fun attendanceEvents(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/attendance/events", query).jsonObject

    suspend fun reconcileAttendanceEvent(id: String, reason: String): JsonObject =
        api.post("/attendance/events/$id/reconcile", buildJsonObject { put("reason", reason) }).jsonObject

    suspend fun attendanceReviews(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/attendance/reviews", query).jsonObject

    suspend fun manualAttendance(body: JsonObject, classTeacherQuery: Boolean = false): JsonObject {
        val suffix = if (classTeacherQuery) "?class_teacher=1" else ""
        return api.post("/attendance/manual$suffix", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject
    }

    suspend fun bulkAttendance(body: JsonObject): JsonObject =
        api.post("/attendance/bulk", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun dailyAttendance(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/attendance", query).jsonObject

    // --- Academics, Promotion & Year History ---

    suspend fun academicsClasses(sessionId: String? = null): JsonObject =
        api.get("/academics/classes", mapOf("page_size" to "100", "session_id" to sessionId)).jsonObject

    suspend fun classTeachersLookup(classId: String): JsonObject =
        api.get("/lookups/class-teachers", mapOf("class_id" to classId)).jsonObject

    suspend fun assignableTeachers(): JsonObject =
        api.get("/resources/teachers", mapOf("assignable" to "1", "page_size" to "100")).jsonObject

    suspend fun classSubjectChoices(classId: String): JsonObject =
        api.get("/academics/classes/$classId/subject-choices").jsonObject

    suspend fun classSubjects(classId: String): JsonObject =
        api.get("/academics/classes/$classId/subjects").jsonObject

    suspend fun addClassSubject(classId: String, body: JsonObject): JsonObject =
        api.post("/academics/classes/$classId/subjects", body).jsonObject

    suspend fun unconfiguredAssignments(classId: String): JsonObject =
        api.get("/academics/classes/$classId/unconfigured-assignments").jsonObject

    suspend fun promotionWorkspace(): JsonObject = api.get("/promotion/workspace").jsonObject

    suspend fun promotionPrepare(body: JsonObject): JsonObject =
        api.post("/promotion/prepare", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun promotionStudents(sessionId: String, page: Int = 1): JsonObject =
        api.get("/promotion/$sessionId/students", mapOf("page" to page.toString(), "page_size" to "100")).jsonObject

    suspend fun promotionPreview(body: JsonObject): JsonObject =
        api.post("/promotion/preview", body).jsonObject

    suspend fun promotionActivate(body: JsonObject): JsonObject =
        api.post("/promotion/activate", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun yearHistory(sessionId: String, section: String, classId: String? = null, page: Int = 1): JsonObject =
        api.get("/promotion/history/$sessionId", mapOf("section" to section, "class_id" to classId, "page" to page.toString())).jsonObject

    // --- Results Policy, Bulk/Roll Marks & AI Academic Intelligence ---

    suspend fun resultsPolicy(): JsonObject = api.get("/results/policy").jsonObject

    suspend fun updateResultsPolicy(body: JsonObject): JsonObject = api.put("/results/policy", body).jsonObject

    suspend fun marksEntrySheet(examId: String): JsonObject =
        api.get("/marks/entry-sheet", mapOf("exam_id" to examId)).jsonObject

    suspend fun marksEntrySingle(body: JsonObject): JsonObject =
        api.post("/marks/entry", body).jsonObject

    suspend fun marksBulkUpload(body: JsonObject): JsonObject =
        api.post("/marks/bulk", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun aiCohort(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/academic-intelligence/cohort", query).jsonObject

    suspend fun aiCohortInsights(body: JsonObject): JsonObject =
        api.post("/academic-intelligence/cohort/insights", body).jsonObject

    suspend fun aiSharing(): JsonObject = api.get("/academic-intelligence/sharing").jsonObject

    suspend fun updateAiSharing(shareWithFamilies: Boolean): JsonObject =
        api.put("/academic-intelligence/sharing", buildJsonObject { put("share_class_averages", shareWithFamilies) }).jsonObject

    suspend fun aiAssistant(query: Map<String, String?>, body: JsonObject): JsonObject =
        api.post("/academic-intelligence/assistant${queryString(query)}", body).jsonObject

    suspend fun aiProgress(body: JsonObject): JsonObject =
        api.put("/academic-intelligence/progress", body).jsonObject

    suspend fun resultsInsights(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/results/insights", query).jsonObject

    // --- Operations Assistant, Security Policy, Retention, Offboarding & Deletion ---

    suspend fun operationsAssistant(body: JsonObject): JsonObject =
        api.post("/operations-assistant", body).jsonObject

    suspend fun updateSecurityPolicy(body: JsonObject): JsonObject =
        api.put("/school/security", body).jsonObject

    suspend fun securityPolicyHistory(): JsonObject = api.get("/school/security/history").jsonObject

    suspend fun securityAudit(): JsonObject = api.get("/school/security/audit").jsonObject

    suspend fun retentionPolicy(): JsonObject = api.get("/school/retention").jsonObject

    suspend fun updateRetentionPolicy(body: JsonObject): JsonObject = api.put("/school/retention", body).jsonObject

    suspend fun deleteRetentionOverride(): JsonObject = api.delete("/school/retention").jsonObject

    suspend fun offboardingList(): JsonObject = api.get("/offboarding").jsonObject

    suspend fun approveOffboarding(id: String, body: JsonObject): JsonObject =
        api.post("/offboarding/$id/approve", body).jsonObject

    suspend fun deletionApproval(): JsonObject = api.get("/offboarding/deletion-approval").jsonObject

    suspend fun respondDeletionApproval(jobId: String, body: JsonObject): JsonObject =
        api.post("/offboarding/deletion-approval/$jobId", body).jsonObject

    suspend fun supportGrantDecision(id: String, approve: Boolean): JsonObject =
        api.post("/support-grants/$id/decision", buildJsonObject { put("approve", approve) }).jsonObject

    // --- Materials Upload/Download, Homework, Timetable & Calendar ---

    suspend fun requestMaterialUpload(body: JsonObject): JsonObject =
        api.post("/materials/upload", body).jsonObject

    suspend fun materialDownloadUrl(id: String): JsonObject =
        api.get("/materials/$id/download").jsonObject

    suspend fun deleteHomework(id: String): JsonObject =
        api.delete("/homework/$id").jsonObject

    suspend fun timetableClock(basePath: String = "/timetable"): JsonObject =
        api.get("$basePath/clock").jsonObject

    suspend fun timetableSettings(basePath: String = "/timetable"): JsonObject =
        api.get("$basePath/settings").jsonObject

    suspend fun updateTimetableSettings(body: JsonObject): JsonObject =
        api.put("/timetable/settings", body).jsonObject

    suspend fun timetableClassAssignments(classId: String): JsonObject =
        api.get("/timetable/classes/$classId/assignments").jsonObject

    suspend fun createCalendarEvent(body: JsonObject): JsonObject =
        api.post("/calendar/events", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun updateCalendarEvent(id: String, body: JsonObject): JsonObject =
        api.patch("/calendar/events/$id", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun deleteCalendarEvent(id: String, expectedVersion: Int? = null): JsonObject {
        val body = expectedVersion?.let { buildJsonObject { put("expected_version", it) } }
        return api.delete("/calendar/events/$id", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject
    }

    // --- Fees Structures, Assessments, Payments & Transport ---

    suspend fun feeStructures(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/fees/structures", query).jsonObject

    suspend fun saveFeeStructure(body: JsonObject): JsonObject =
        api.post("/fees/structures", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun previewFeeAssessment(body: JsonObject): JsonObject =
        api.post("/fees/assessments/preview", body).jsonObject

    suspend fun assessFees(body: JsonObject): JsonObject =
        api.post("/fees/assessments", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun voidFeeAssessment(id: String, reason: String): JsonObject =
        api.post("/fees/assessments/$id/void", buildJsonObject { put("reason", reason) }).jsonObject

    suspend fun remindFee(id: String): JsonObject =
        api.post("/fees/$id/remind", buildJsonObject { }).jsonObject

    suspend fun collectFeePayment(body: JsonObject): JsonObject =
        api.post("/fees/payments", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun reverseFeePayment(id: String, reason: String): JsonObject =
        api.post(
            "/fees/payments/$id/reverse",
            buildJsonObject { put("reason", reason) },
            idempotencyKey = java.util.UUID.randomUUID().toString(),
        ).jsonObject

    suspend fun feeRoutes(): JsonObject = api.get("/fees/routes").jsonObject

    suspend fun createFeeRoute(body: JsonObject): JsonObject =
        api.post("/fees/routes", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun updateFeeRoute(id: String, body: JsonObject): JsonObject =
        api.patch("/fees/routes/$id", body).jsonObject

    suspend fun assignTransport(body: JsonObject): JsonObject =
        api.post("/fees/transport", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun endTransport(id: String, body: JsonObject): JsonObject =
        api.post("/fees/transport/$id/end", body).jsonObject

    suspend fun exportFeeReportCsv(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/fees/reports/export", query).jsonObject

    suspend fun autoGenerateFeeDues(
        sessionId: String,
        classId: String? = null,
        studentId: String? = null,
    ): JsonObject =
        api.post(
            "/fees/assessments/auto-generate",
            buildJsonObject {
                put("academic_session_id", sessionId)
                if (!classId.isNullOrBlank()) put("class_id", classId)
                if (!studentId.isNullOrBlank()) put("student_id", studentId)
            },
        ).jsonObject

    suspend fun studentFeeStructures(studentId: String, sessionId: String? = null): List<JsonObject> =
        api.get(
            "/fees/student-structures",
            mapOf("student_id" to studentId, "academic_session_id" to sessionId),
        ).jsonArray.map { it.jsonObject }

    suspend fun saveStudentFeeStructure(body: JsonObject): JsonObject =
        api.post(
            "/fees/student-structures",
            body,
            idempotencyKey = java.util.UUID.randomUUID().toString(),
        ).jsonObject

    suspend fun feeConcessions(studentId: String, sessionId: String? = null): List<JsonObject> =
        api.get(
            "/fees/concessions",
            mapOf("student_id" to studentId, "academic_session_id" to sessionId),
        ).jsonArray.map { it.jsonObject }

    suspend fun createFeeConcession(body: JsonObject): JsonObject =
        api.post("/fees/concessions", body).jsonObject

    suspend fun deactivateFeeConcession(id: String, reason: String): JsonObject =
        api.post("/fees/concessions/$id/deactivate", buildJsonObject { put("reason", reason) }).jsonObject

    suspend fun applyFeeAdjustment(body: JsonObject): JsonObject =
        api.post("/fees/adjustments", body).jsonObject

    suspend fun reverseFeeAdjustment(id: String, reason: String): JsonObject =
        api.post("/fees/adjustments/$id/reverse", buildJsonObject { put("reason", reason) }).jsonObject

    suspend fun updateFeePayment(id: String, body: JsonObject): JsonObject =
        api.post(
            "/fees/payments/$id/update",
            body,
            idempotencyKey = java.util.UUID.randomUUID().toString(),
        ).jsonObject

    suspend fun feeGateway(): JsonObject = api.get("/fees/gateway").jsonObject

    suspend fun saveFeeGateway(body: JsonObject): JsonObject =
        api.post("/fees/gateway", body).jsonObject

    suspend fun feeOnlineStatus(): JsonObject = api.get("/fees/online/status").jsonObject

    suspend fun createOnlineFeeOrder(body: JsonObject): JsonObject =
        api.post("/fees/online/orders", body).jsonObject

    suspend fun verifyOnlineFeePayment(body: JsonObject): JsonObject =
        api.post("/fees/online/verify", body).jsonObject

    // --- Student Directory, Admissions & Bulk Imports ---

    suspend fun directoryClasses(sessionId: String? = null): JsonObject =
        api.get("/student-directory/classes", mapOf("session_id" to sessionId)).jsonObject

    suspend fun directoryStudents(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/student-directory/students", query).jsonObject

    suspend fun enrollmentClasses(): JsonObject =
        api.get("/student-directory/enrollment-classes").jsonObject

    suspend fun directoryParents(search: String? = null): JsonObject =
        api.get("/student-directory/parents", mapOf("search" to search, "page_size" to "50")).jsonObject

    suspend fun admitStudent(body: JsonObject): JsonObject =
        api.post("/student-directory/admissions", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun exportStudentsCsvText(): Pair<ByteArray, String?> =
        api.downloadBytes("/student-directory/export.csv")

    suspend fun bulkImportCsv(resource: String, body: JsonObject): JsonObject {
        val path = if (resource == "students") "/student-directory/imports" else "/imports/$resource"
        return api.post(path, body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject
    }

    suspend fun uploadWorkbook(kind: String, bytes: ByteArray, fileName: String): JsonObject =
        api.upload(
            "/profiles/$kind/workbook",
            listOf(com.vidyalayaa.app.data.net.MultipartPart("workbook", bytes = bytes, fileName = fileName, mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")),
        ).jsonObject

    // --- School Profile Full & Assets ---

    suspend fun schoolProfileFull(schoolId: String? = null): JsonObject {
        val base = if (schoolId.isNullOrBlank()) "/school-profile" else "/platform/schools/$schoolId/profile"
        return api.get(base).jsonObject
    }

    suspend fun updateSchoolProfile(schoolId: String? = null, body: JsonObject): JsonObject {
        val base = if (schoolId.isNullOrBlank()) "/school-profile" else "/platform/schools/$schoolId/profile"
        return api.put(base, body).jsonObject
    }

    suspend fun updateSchoolProfileTimings(schoolId: String? = null, body: JsonObject): JsonObject {
        val base = if (schoolId.isNullOrBlank()) "/school-profile/timings" else "/platform/schools/$schoolId/profile/timings"
        return api.put(base, body).jsonObject
    }

    suspend fun uploadSchoolAsset(schoolId: String? = null, kind: String, bytes: ByteArray, fileName: String, mime: String): JsonObject {
        val base = if (schoolId.isNullOrBlank()) "/school-profile/assets" else "/platform/schools/$schoolId/profile/assets"
        return api.upload(
            base,
            listOf(
                com.vidyalayaa.app.data.net.MultipartPart("kind", value = kind),
                com.vidyalayaa.app.data.net.MultipartPart("file", bytes = bytes, fileName = fileName, mediaType = mime),
            ),
        ).jsonObject
    }

    suspend fun deleteSchoolAsset(schoolId: String? = null, assetId: String): JsonObject {
        val base = if (schoolId.isNullOrBlank()) "/school-profile/assets/$assetId" else "/platform/schools/$schoolId/profile/assets/$assetId"
        return api.delete(base).jsonObject
    }

    // --- Notifications Composer, History & Automatic Settings ---

    suspend fun notificationsMembers(search: String? = null): JsonObject =
        api.get("/notifications/members", mapOf("search" to search, "page_size" to "50")).jsonObject

    suspend fun previewNotification(body: JsonObject): JsonObject =
        api.post("/notifications/preview", body).jsonObject

    suspend fun sendNotification(body: JsonObject): JsonObject =
        api.post("/notifications/messages", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun notificationHistory(query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/notifications/messages", query).jsonObject

    suspend fun notificationDeliveries(id: String): JsonObject =
        api.get("/notifications/messages/$id/deliveries").jsonObject

    suspend fun cancelNotification(id: String, reason: String): JsonObject =
        api.post("/notifications/messages/$id/cancel", buildJsonObject { put("reason", reason) }).jsonObject

    suspend fun retryNotification(id: String, reason: String): JsonObject =
        api.post("/notifications/$id/retry", buildJsonObject { put("reason", reason) }).jsonObject

    suspend fun notificationSettings(): JsonObject = api.get("/notifications/settings").jsonObject

    suspend fun updateNotificationSettings(body: JsonObject): JsonObject =
        api.put("/notifications/settings", body).jsonObject

    // --- NFC Cards & Devices Management ---

    suspend fun issueCard(body: JsonObject): JsonObject =
        api.post("/cards/issue", body, idempotencyKey = java.util.UUID.randomUUID().toString()).jsonObject

    suspend fun blockCard(id: String, body: JsonObject): JsonObject =
        api.post("/cards/$id/block", body).jsonObject

    suspend fun claimDevice(body: JsonObject): JsonObject =
        api.post("/devices/claim", body).jsonObject

    suspend fun updateDevice(id: String, body: JsonObject): JsonObject =
        api.patch("/devices/$id", body).jsonObject

    suspend fun deviceConfigurations(id: String): JsonObject =
        api.get("/devices/$id/configurations").jsonObject

    suspend fun updateDeviceConfiguration(id: String, body: JsonObject): JsonObject =
        updateDevice(id, body)

    // --- Super Admin Platform Console ---

    suspend fun platformGet(path: String, query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/platform$path", query).jsonObject

    suspend fun platformPost(
        path: String,
        body: JsonObject = buildJsonObject { },
        idempotencyKey: String? = if (path.startsWith("/notifications")) java.util.UUID.randomUUID().toString() else null,
    ): JsonObject =
        api.post("/platform$path", body, idempotencyKey = idempotencyKey).jsonObject

    suspend fun platformPatch(path: String, body: JsonObject): JsonObject =
        api.patch("/platform$path", body).jsonObject

    suspend fun platformPut(path: String, body: JsonObject): JsonObject =
        api.put("/platform$path", body).jsonObject

    suspend fun uploadFirmwareRelease(bytes: ByteArray, fileName: String, manifestJson: String): JsonObject =
        api.upload(
            "/platform/firmware-releases",
            listOf(
                com.vidyalayaa.app.data.net.MultipartPart("manifest", value = manifestJson),
                com.vidyalayaa.app.data.net.MultipartPart("image", bytes = bytes, fileName = fileName, mediaType = "application/octet-stream"),
            ),
        ).jsonObject

    /** Loads all pages from any backend endpoint bounded by the API max page_size (100). */
    suspend fun fetchAllPages(
        path: String,
        query: Map<String, String?> = emptyMap(),
    ): List<JsonObject> {
        val rows = mutableListOf<JsonObject>()
        var page = 1
        while (true) {
            val pagedQuery = LinkedHashMap<String, String?>(query.size + 2).apply {
                putAll(query)
                put("page", page.toString())
                put("page_size", MAX_PAGE_SIZE.toString())
            }
            val obj = api.get(path, pagedQuery).jsonObject
            val data = obj.objects("data")
            rows.addAll(data)
            val total = (obj["total"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull() ?: data.size
            if (data.isEmpty() || rows.size >= total) return rows
            page++
        }
    }

    private fun queryString(query: Map<String, String?>): String {
        val parts = query.filter { !it.value.isNullOrBlank() }
            .map { (k, v) -> "$k=${java.net.URLEncoder.encode(v, "UTF-8")}" }
        return if (parts.isEmpty()) "" else "?" + parts.joinToString("&")
    }

    companion object {
        const val MAX_PAGE_SIZE = 100
    }
}
