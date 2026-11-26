package com.vidyalayaa.app.data.model

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** The API returns evolving JSON projections. Typed accessors keep screens resilient. */
fun JsonElement?.asObject(): JsonObject? = when (this) {
    is JsonObject -> this
    is JsonArray -> null
    else -> null
}

fun JsonObject.string(key: String): String? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return runCatching { value.jsonPrimitive.content }.getOrNull()
}

fun JsonObject.nonBlank(key: String): String? = string(key)?.takeIf { it.isNotBlank() }

fun JsonObject.int(key: String): Int? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return runCatching { value.jsonPrimitive.intOrNull ?: value.jsonPrimitive.content.toIntOrNull() }
        .getOrNull()
}

fun JsonObject.long(key: String): Long? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return runCatching { value.jsonPrimitive.longOrNull ?: value.jsonPrimitive.content.toLongOrNull() }
        .getOrNull()
}

fun JsonObject.double(key: String): Double? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return runCatching {
        value.jsonPrimitive.doubleOrNull ?: value.jsonPrimitive.content.toDoubleOrNull()
    }.getOrNull()
}

fun JsonObject.bool(key: String): Boolean? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return runCatching { value.jsonPrimitive.booleanOrNull ?: value.jsonPrimitive.content.toBooleanStrictOrNull() }
        .getOrNull()
}

fun JsonObject.obj(key: String): JsonObject? = (this[key] as? JsonObject)

fun JsonObject.array(key: String): JsonArray = (this[key] as? JsonArray) ?: JsonArray(emptyList())

fun JsonObject.objects(key: String): List<JsonObject> = array(key).mapNotNull { it as? JsonObject }

fun JsonObject.strings(key: String): List<String> =
    array(key).mapNotNull { runCatching { it.jsonPrimitive.content }.getOrNull() }

fun JsonObject.hasValue(key: String): Boolean {
    val value = this[key] ?: return false
    return value !is JsonNull && !(value is JsonPrimitive && value.isString && value.content.isBlank())
}

fun String?.orDash(): String = this?.takeIf { it.isNotBlank() } ?: "—"

fun humanLabel(raw: String?): String {
    if (raw.isNullOrBlank()) return "—"
    return raw.replace('_', ' ')
        .split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { it.uppercase() }
        }
}

fun JsonObject.displayName(vararg keys: String): String? {
    for (key in keys) {
        val value = nonBlank(key) ?: continue
        return value
    }
    return null
}

data class Me(
    val id: String,
    val fullName: String,
    val email: String,
    val memberships: List<Membership>,
    val platformRole: String?,
    val school: Membership?,
    val features: Map<String, Boolean>,
    val limits: Map<String, Int>,
    val subscriptionStatus: String?,
    val securityMfaRequired: Boolean,
    val idleExpiresAt: String?,
    val locale: String?,
) {
    val isSuperAdmin: Boolean get() = platformRole == "SUPER_ADMIN"
    val role: String? get() = school?.role
    val isLeadership: Boolean get() = role == "school_admin" || role == "principal"
    val isPlatformOnly: Boolean get() = isSuperAdmin && school == null

    fun can(permission: String?): Boolean =
        permission == null || (school?.permissions?.contains(permission) == true)

    fun featureOn(feature: String?): Boolean =
        feature == null || features[feature] != false

    companion object {
        fun from(json: JsonObject): Me {
            val memberships = json.objects("memberships").map { Membership.from(it) }
            val school = json.obj("school")?.let { Membership.from(it) }
            val features = json.obj("features")?.entries?.mapNotNull { (key, value) ->
                val enabled = runCatching { value.jsonPrimitive.booleanOrNull }.getOrNull()
                if (enabled == null) null else key to enabled
            }?.toMap().orEmpty()
            val limits = json.obj("limits")?.entries?.mapNotNull { (key, value) ->
                val number = runCatching { value.jsonPrimitive.intOrNull }.getOrNull()
                if (number == null) null else key to number
            }?.toMap().orEmpty()
            return Me(
                id = json.string("id").orEmpty(),
                fullName = json.string("full_name").orEmpty(),
                email = json.string("email").orEmpty(),
                memberships = memberships,
                platformRole = json.nonBlank("platform_role"),
                school = school,
                features = features,
                limits = limits,
                subscriptionStatus = json.nonBlank("subscription_status"),
                securityMfaRequired = json.bool("security_mfa_required") == true,
                idleExpiresAt = json.nonBlank("idle_expires_at"),
                locale = json.nonBlank("locale"),
            )
        }
    }
}

data class Membership(
    val schoolId: String,
    val schoolName: String,
    val timezone: String,
    val role: String,
    val permissions: List<String>,
) {
    fun can(permission: String): Boolean = permissions.contains(permission)

    fun canAny(vararg permission: String): Boolean = permission.any { permissions.contains(it) }

    companion object {
        fun from(json: JsonObject) = Membership(
            schoolId = json.string("school_id").orEmpty(),
            schoolName = json.string("school_name").orEmpty(),
            timezone = json.string("timezone") ?: "Asia/Kolkata",
            role = json.string("role").orEmpty(),
            permissions = json.array("permissions").mapNotNull { runCatching { it.jsonPrimitive.content }.getOrNull() },
        )
    }
}

data class Paged(
    val data: List<JsonObject>,
    val total: Int,
    val page: Int,
    val pageSize: Int,
    val nextCursor: String? = null,
) {
    val hasNext: Boolean get() = page * pageSize < total

    companion object {
        fun from(json: JsonElement?): Paged {
            val objectValue = json as? JsonObject
                ?: return Paged(emptyList(), 0, 1, 25)
            val rows = when (val data = objectValue["data"]) {
                is JsonArray -> data.mapNotNull { it as? JsonObject }
                is JsonObject -> listOf(data)
                else -> emptyList()
            }
            return Paged(
                data = rows,
                total = objectValue.int("total") ?: rows.size,
                page = objectValue.int("page") ?: 1,
                pageSize = objectValue.int("page_size") ?: rows.size.coerceAtLeast(1),
                nextCursor = objectValue.nonBlank("next_cursor"),
            )
        }
    }
}

class ApiException(
    val code: String,
    val status: Int,
    override val message: String,
    val requestId: String? = null,
    val details: JsonElement? = null,
) : Exception(message) {
    val isMfaRequired: Boolean get() = code == "MFA_REQUIRED" || code == "MFA_STEP_UP_REQUIRED"
    val isMfaEnrollment: Boolean get() = code == "MFA_ENROLLMENT_REQUIRED"
    val isSessionEnded: Boolean
        get() = status == 401 || code == "SESSION_ENDED" || code == "UNAUTHENTICATED"
    val isOffline: Boolean get() = code == "OFFLINE"
    val isPermission: Boolean get() = status == 403
}
