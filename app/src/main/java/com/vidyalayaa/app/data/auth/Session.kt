package com.vidyalayaa.app.data.auth

import android.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class Session(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Long,
    val userId: String,
    val email: String?,
) {
    val claims: JsonObject by lazy { decodeJwt(accessToken) }
    val assuranceLevel: String
        get() = claims["aal"]?.jsonPrimitive?.content ?: "aal1"
    val isAal2: Boolean get() = assuranceLevel == "aal2"
    val expiresSoon: Boolean get() = expiresAt <= System.currentTimeMillis() / 1000 + 45

    companion object {
        fun fromTokenResponse(json: JsonObject): Session {
            val access = json["access_token"]?.jsonPrimitive?.content.orEmpty()
            val refresh = json["refresh_token"]?.jsonPrimitive?.content.orEmpty()
            val claims = decodeJwt(access)
            val expiresAt = json["expires_at"]?.jsonPrimitive?.content?.toLongOrNull()
                ?: (System.currentTimeMillis() / 1000 + (json["expires_in"]?.jsonPrimitive?.content?.toLongOrNull() ?: 3600))
            val user = json["user"] as? JsonObject
            return Session(
                accessToken = access,
                refreshToken = refresh,
                expiresAt = expiresAt,
                userId = user?.get("id")?.jsonPrimitive?.content
                    ?: claims["sub"]?.jsonPrimitive?.content.orEmpty(),
                email = user?.get("email")?.jsonPrimitive?.content
                    ?: claims["email"]?.jsonPrimitive?.content,
            )
        }

        private fun decodeJwt(token: String): JsonObject {
            return runCatching {
                val parts = token.split('.')
                if (parts.size < 2) return JsonObject(emptyMap())
                val payload = Base64.decode(
                    parts[1].replace('-', '+').replace('_', '/').let {
                        when (it.length % 4) {
                            2 -> "$it=="
                            3 -> "$it="
                            else -> it
                        }
                    },
                    Base64.DEFAULT,
                )
                Json.parseToJsonElement(String(payload, Charsets.UTF_8)).jsonObject
            }.getOrElse { JsonObject(emptyMap()) }
        }
    }
}

data class AuthFactor(
    val id: String,
    val name: String,
    val status: String,
    val type: String,
) {
    val verified: Boolean get() = status == "verified"
}

data class TotpEnrollment(
    val factorId: String,
    val secret: String,
    val uri: String,
    val qrCode: String?,
)

data class LinkVerification(
    val session: Session,
    val kind: String,
)

data class SignInResult(
    val session: Session,
    val factors: List<AuthFactor>,
) {
    val needsMfa: Boolean get() = !session.isAal2 && factors.any { it.verified }
}

object GoogleSettings {
    @Volatile
    var enabled: Boolean? = null
}
