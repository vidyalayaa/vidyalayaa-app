package com.vidyalayaa.app.data.local

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.vidyalayaa.app.data.auth.Session
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface KeyValueVault {
    fun put(key: String, value: String)
    fun get(key: String): String?
    fun remove(key: String)
    fun clearSession()
    fun clearCache()
    fun cache(key: String, json: String)
    fun cached(key: String): String?
}

/**
 * AES-256-GCM values backed by a non-exportable Android Keystore key.
 * The key is invalidated when the device lock is reset, in which case the
 * stale session is discarded and the user signs in again.
 */
class SecureStore(context: Context) : KeyValueVault {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("vidyalayaa_secure_v1", Context.MODE_PRIVATE)
    private val alias = "vidyalayaa.session.v1"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    override fun put(key: String, value: String) {
        runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            val payload = ByteArray(cipher.iv.size + encrypted.size)
            cipher.iv.copyInto(payload)
            encrypted.copyInto(payload, cipher.iv.size)
            prefs.edit().putString(key, Base64.encodeToString(payload, Base64.NO_WRAP)).commit()
        }
    }

    override fun get(key: String): String? {
        val raw = prefs.getString(key, null) ?: return null
        return runCatching {
            val payload = Base64.decode(raw, Base64.NO_WRAP)
            if (payload.size < 13) return null
            val iv = payload.copyOfRange(0, 12)
            val body = payload.copyOfRange(12, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(body), Charsets.UTF_8)
        }.getOrElse {
            prefs.edit().remove(key).commit()
            null
        }
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).commit()
    }

    override fun clearSession() {
        prefs.edit().remove(SESSION_KEY).commit()
    }

    override fun clearCache() {
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith(CACHE_PREFIX) }.forEach(editor::remove)
        editor.apply()
    }

    override fun cache(key: String, json: String) {
        val name = CACHE_PREFIX + sha256(key)
        put(name, json)
    }

    override fun cached(key: String): String? = get(CACHE_PREFIX + sha256(key))

    private fun sha256(input: String): String {
        val bytes = java.security.MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(32)
    }

    companion object {
        private const val SESSION_KEY = "session"
        private const val CACHE_PREFIX = "cache:"
    }
}

class SessionStore(private val secure: KeyValueVault) {
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): Session? {
        val raw = secure.get("session") ?: return null
        return runCatching {
            val value = json.parseToJsonElement(raw).jsonObject
            Session(
                accessToken = value["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                refreshToken = value["refresh_token"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                expiresAt = value["expires_at"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L,
                userId = value["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                email = value["email"]?.jsonPrimitive?.contentOrNull?.ifBlank { null },
            )
        }.getOrNull()?.takeIf { it.accessToken.isNotBlank() && it.refreshToken.isNotBlank() }
    }

    fun save(session: Session) {
        val value = buildJsonObject {
            put("access_token", session.accessToken)
            put("refresh_token", session.refreshToken)
            put("expires_at", session.expiresAt)
            put("user_id", session.userId)
            put("email", session.email)
        }
        secure.put("session", value.toString())
    }

    fun clear() = secure.clearSession()
}

class AppSettings(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("vidyalayaa_settings", Context.MODE_PRIVATE)

    var apiBaseUrl: String
        get() = prefs.getString("api_base_url", null)?.takeIf { it.isNotBlank() }
            ?: com.vidyalayaa.app.BuildConfig.API_BASE_URL
        set(value) {
            prefs.edit().putString("api_base_url", value.trim().trimEnd('/')).apply()
        }

    var selectedSchoolId: String
        get() = prefs.getString("school_id", "").orEmpty()
        set(value) = prefs.edit().putString("school_id", value).apply()

    var themeMode: String
        get() = prefs.getString("theme_mode", "system") ?: "system"
        set(value) = prefs.edit().putString("theme_mode", value).apply()

    var dynamicColor: Boolean
        get() = prefs.getBoolean("dynamic_color", false)
        set(value) = prefs.edit().putBoolean("dynamic_color", value).apply()

    var appLockEnabled: Boolean
        get() = prefs.getBoolean("app_lock_enabled", false)
        set(value) = prefs.edit().putBoolean("app_lock_enabled", value).apply()

    var appLockAuthMode: String
        get() = prefs.getString("app_lock_auth_mode", "biometric_and_credential")
            ?: "biometric_and_credential"
        set(value) = prefs.edit().putString("app_lock_auth_mode", value).apply()

    var appLockTimeoutSeconds: Long
        get() = prefs.getLong("app_lock_timeout_seconds", 0L)
        set(value) = prefs.edit().putLong("app_lock_timeout_seconds", value.coerceAtLeast(0L)).apply()

    var pushTokenHash: String?
        get() = prefs.getString("push_token_hash", null)
        set(value) = prefs.edit().putString("push_token_hash", value).apply()

    fun pushRegistrationHash(userId: String, schoolId: String): String? {
        if (userId.isBlank() || schoolId.isBlank()) return null
        return prefs.getString("push_reg:$userId:$schoolId", null)
    }

    fun setPushRegistrationHash(userId: String, schoolId: String, hash: String?) {
        if (userId.isBlank() || schoolId.isBlank()) return
        val editor = prefs.edit()
        if (hash.isNullOrBlank()) editor.remove("push_reg:$userId:$schoolId")
        else editor.putString("push_reg:$userId:$schoolId", hash)
        editor.apply()
    }

    fun clearPushRegistrations() {
        val editor = prefs.edit().remove("push_token_hash")
        prefs.all.keys.filter { it.startsWith("push_reg:") }.forEach(editor::remove)
        editor.apply()
    }

    fun deviceNotificationsEnabled(userId: String, schoolId: String): Boolean {
        if (userId.isBlank() || schoolId.isBlank()) return true
        return prefs.getBoolean("notif_enabled:$userId:$schoolId", true)
    }

    fun setDeviceNotificationsEnabled(userId: String, schoolId: String, enabled: Boolean) {
        if (userId.isBlank() || schoolId.isBlank()) return
        prefs.edit().putBoolean("notif_enabled:$userId:$schoolId", enabled).apply()
    }

    fun readNotificationIds(userId: String, schoolId: String): Set<String> {
        if (userId.isBlank() || schoolId.isBlank()) return emptySet()
        return prefs.getStringSet("notif_read:$userId:$schoolId", emptySet())?.toSet() ?: emptySet()
    }

    fun readBeforeEpochMs(userId: String, schoolId: String): Long {
        if (userId.isBlank() || schoolId.isBlank()) return 0L
        return prefs.getLong("notif_read_before:$userId:$schoolId", 0L)
    }

    fun markNotificationsRead(
        userId: String,
        schoolId: String,
        ids: Collection<String>,
        readUpToEpochMs: Long? = null,
    ) {
        if (userId.isBlank() || schoolId.isBlank()) return
        val existing = readNotificationIds(userId, schoolId).toMutableList()
        ids.filter { it.isNotBlank() }.forEach { id ->
            if (id !in existing) existing += id
        }
        val capped = existing.takeLast(400).toSet()
        val editor = prefs.edit().putStringSet("notif_read:$userId:$schoolId", capped)
        if (readUpToEpochMs != null) {
            val prev = readBeforeEpochMs(userId, schoolId)
            if (readUpToEpochMs > prev) {
                editor.putLong("notif_read_before:$userId:$schoolId", readUpToEpochMs)
            }
        }
        editor.apply()
    }

    fun isNotificationRead(userId: String, schoolId: String, id: String, createdAtIso: String?): Boolean {
        if (id.isNotBlank() && id in readNotificationIds(userId, schoolId)) return true
        val cutoff = readBeforeEpochMs(userId, schoolId)
        if (cutoff <= 0L || createdAtIso.isNullOrBlank()) return false
        val createdMs = parseEpochMs(createdAtIso) ?: return false
        return createdMs <= cutoff
    }

    fun notificationsSeeded(userId: String, schoolId: String): Boolean {
        if (userId.isBlank() || schoolId.isBlank()) return false
        return prefs.getBoolean("notif_seeded:$userId:$schoolId", false)
    }

    fun notifiedIds(userId: String, schoolId: String): Set<String> {
        if (userId.isBlank() || schoolId.isBlank()) return emptySet()
        return prefs.getStringSet("notif_seen:$userId:$schoolId", emptySet())?.toSet() ?: emptySet()
    }

    fun recordNotifiedIds(userId: String, schoolId: String, ids: Collection<String>) {
        if (userId.isBlank() || schoolId.isBlank()) return
        val existing = notifiedIds(userId, schoolId).toMutableList()
        ids.filter { it.isNotBlank() }.forEach { id ->
            if (id !in existing) existing += id
        }
        prefs.edit()
            .putBoolean("notif_seeded:$userId:$schoolId", true)
            .putStringSet("notif_seen:$userId:$schoolId", existing.takeLast(400).toSet())
            .apply()
    }

    private fun parseEpochMs(iso: String): Long? =
        runCatching { java.time.Instant.parse(iso).toEpochMilli() }.getOrElse {
            runCatching { java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli() }.getOrNull()
        }

    fun parentChild(userId: String, schoolId: String): String =
        prefs.getString("parent_child:$userId:$schoolId", "").orEmpty()

    fun setParentChild(userId: String, schoolId: String, childId: String) {
        prefs.edit().putString("parent_child:$userId:$schoolId", childId).apply()
    }

    fun resetForSignOut() {
        val editor = prefs.edit()
            .remove("school_id")
            .remove("push_token_hash")
            .remove("app_lock_enabled")
        prefs.all.keys.filter { it.startsWith("push_reg:") }.forEach(editor::remove)
        editor.apply()
    }

    fun onboardingSeen(): Boolean = prefs.getBoolean("onboarding_seen", false)

    fun markOnboardingSeen() = prefs.edit().putBoolean("onboarding_seen", true).apply()
}
