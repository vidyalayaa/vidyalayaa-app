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

    suspend fun platformGet(path: String, query: Map<String, String?> = emptyMap()): JsonObject =
        api.get("/platform$path", query).jsonObject

    private fun queryString(query: Map<String, String?>): String {
        val parts = query.filter { !it.value.isNullOrBlank() }
            .map { (k, v) -> "$k=${java.net.URLEncoder.encode(v, "UTF-8")}" }
        return if (parts.isEmpty()) "" else "?" + parts.joinToString("&")
    }
}
