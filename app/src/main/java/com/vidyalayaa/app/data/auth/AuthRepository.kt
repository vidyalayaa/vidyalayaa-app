package com.vidyalayaa.app.data.auth

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.vidyalayaa.app.BuildConfig
import com.vidyalayaa.app.data.local.KeyValueVault
import com.vidyalayaa.app.data.local.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

/**
 * Supabase GoTrue client. The app talks to the same Auth project as the web
 * platform, so tokens, MFA factors, sessions and password changes stay shared.
 */
class AuthRepository(
    context: Context?,
    private val secureStore: KeyValueVault,
    private val sessionStore: SessionStore,
    private val supabaseUrlOverride: String? = null,
    private val anonKeyOverride: String? = null,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
    private val refreshMutex = Mutex()
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    @Volatile
    var session: Session? = sessionStore.load()
        private set

    private val anonKey: String get() = anonKeyOverride ?: BuildConfig.SUPABASE_ANON_KEY

    val configured: Boolean
        get() = (supabaseUrlOverride != null || BuildConfig.SUPABASE_URL.startsWith("https://")) &&
            !supabaseUrl.contains("YOUR_") &&
            anonKey.length > 40 &&
            !anonKey.contains("YOUR_")

    val supabaseUrl: String get() = (supabaseUrlOverride ?: BuildConfig.SUPABASE_URL).trimEnd('/')
    val redirectUri: String get() = BuildConfig.OAUTH_REDIRECT

    suspend fun signInWithPassword(email: String, password: String, captchaToken: String? = null): SignInResult =
        withContext(Dispatchers.IO) {
            requireConfigured()
            val payload = buildJsonObject {
                put("email", email.trim())
                put("password", password)
                if (!captchaToken.isNullOrBlank()) {
                    put("gotrue_meta_security", buildJsonObject {
                        put("captcha_token", captchaToken)
                    })
                }
            }
            val response = runCatching {
                postJson(
                    "$supabaseUrl/auth/v1/token?grant_type=password",
                    payload,
                    authorized = false,
                )
            }.getOrElse { throw authNetworkError(it) }
            val session = Session.fromTokenResponse(response)
            if (session.accessToken.isBlank()) throw AuthException("The sign-in response was incomplete.")
            sessionStore.save(session)
            this@AuthRepository.session = session
            SignInResult(session, loadFactors(session))
        }

    fun generateGoogleNonce(): Pair<String, String> {
        val raw = base64Url(ByteArray(32).also(SecureRandom()::nextBytes))
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        val hashed = digest.joinToString("") { "%02x".format(it) }
        return raw to hashed
    }

    suspend fun signInWithGoogleIdToken(
        idToken: String,
        captchaToken: String? = null,
        nonce: String? = null,
    ): SignInResult =
        withContext(Dispatchers.IO) {
            requireConfigured()
            val payload = buildJsonObject {
                put("provider", "google")
                put("id_token", idToken)
                if (!nonce.isNullOrBlank()) {
                    put("nonce", nonce)
                }
                if (!captchaToken.isNullOrBlank()) {
                    put("gotrue_meta_security", buildJsonObject {
                        put("captcha_token", captchaToken)
                    })
                }
            }
            val response = runCatching {
                postJson(
                    "$supabaseUrl/auth/v1/token?grant_type=id_token",
                    payload,
                    authorized = false,
                )
            }.getOrElse { throw authNetworkError(it) }
            val session = Session.fromTokenResponse(response)
            if (session.accessToken.isBlank()) throw AuthException("Google sign-in could not be completed.")
            sessionStore.save(session)
            this@AuthRepository.session = session
            SignInResult(session, loadFactors(session))
        }

    suspend fun sendEmailOtp(email: String, captchaToken: String? = null) = withContext(Dispatchers.IO) {
        requireConfigured()
        val payload = buildJsonObject {
            put("email", email.trim())
            put("create_user", false)
            put("redirect_to", redirectUri)
            if (!captchaToken.isNullOrBlank()) {
                put("gotrue_meta_security", buildJsonObject {
                    put("captcha_token", captchaToken)
                })
            }
        }
        runCatching {
            postJson(
                "$supabaseUrl/auth/v1/otp",
                payload,
                authorized = false,
            )
        }.getOrElse { error ->
            val msg = error.message.orEmpty()
            val code = (error as? AuthException)?.code.orEmpty()
            if (code in setOf("user_not_found", "signup_disabled", "email_not_confirmed") ||
                msg.contains("user not found", true) ||
                msg.contains("signups not allowed", true) ||
                msg.contains("not confirmed", true)
            ) {
                return@withContext
            }
            throw authNetworkError(error)
        }
    }

    suspend fun verifyEmailOtp(email: String, token: String): SignInResult = withContext(Dispatchers.IO) {
        requireConfigured()
        val payload = buildJsonObject {
            put("type", "email")
            put("email", email.trim())
            put("token", token.trim())
        }
        val response = runCatching {
            postJson(
                "$supabaseUrl/auth/v1/verify",
                payload,
                authorized = false,
            )
        }.getOrElse { error ->
            if (error is AuthException && error.status in 400..422 && !error.isCaptchaRequired) {
                throw AuthException(
                    "This code is invalid, expired, or already used. Request a new sign-in email.",
                    error.status,
                    error.code,
                )
            }
            throw authNetworkError(error)
        }
        val next = Session.fromTokenResponse(response)
        if (next.accessToken.isBlank()) {
            throw AuthException("Your sign-in could not be verified. Please try again.")
        }
        sessionStore.save(next)
        session = next
        SignInResult(next, loadFactors(next))
    }

    suspend fun loadFactors(target: Session? = session): List<AuthFactor> = withContext(Dispatchers.IO) {
        val active = target ?: return@withContext emptyList()
        val user = runCatching { getJson("$supabaseUrl/auth/v1/user", active) }.getOrNull()
            ?: return@withContext emptyList()
        user.array("factors").mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val type = obj.string("factor_type") ?: obj.string("type") ?: return@mapNotNull null
            if (type != "totp") return@mapNotNull null
            AuthFactor(
                id = obj.string("id").orEmpty(),
                name = obj.string("friendly_name") ?: "Authenticator",
                status = obj.string("status") ?: "unverified",
                type = type,
            )
        }
    }

    suspend fun challengeMfa(factorId: String): String = withContext(Dispatchers.IO) {
        val active = session ?: throw AuthException("Sign in again to verify your authenticator.")
        val result = postJson(
            "$supabaseUrl/auth/v1/factors/$factorId/challenge",
            buildJsonObject { },
            authorized = false,
            overrideToken = active.accessToken,
        )
        result.string("id") ?: throw AuthException("The authenticator challenge could not be started.")
    }

    suspend fun verifyMfa(factorId: String, challengeId: String, code: String): Session =
        withContext(Dispatchers.IO) {
            val active = session ?: throw AuthException("Sign in again to verify your authenticator.")
            val result = postJson(
                "$supabaseUrl/auth/v1/factors/$factorId/verify",
                buildJsonObject {
                    put("challenge_id", challengeId)
                    put("code", code.trim())
                },
                authorized = false,
                overrideToken = active.accessToken,
            )
            val next = Session.fromTokenResponse(result)
            if (next.accessToken.isBlank()) throw AuthException("The authenticator code could not be verified.")
            sessionStore.save(next)
            session = next
            next
        }

    suspend fun enrollTotp(): TotpEnrollment = withContext(Dispatchers.IO) {
        val active = session ?: throw AuthException("Sign in again to set up an authenticator.")
        // Remove stale unverified factor with the same friendly name before enrolling, matching AuthenticatorSetup.tsx.
        runCatching {
            val existing = loadFactors(active)
            existing.filter { !it.verified && it.name.contains("Vidyalayaa", true) }.forEach {
                runCatching { unenrollFactor(it.id) }
            }
        }
        val result = postJson(
            "$supabaseUrl/auth/v1/factors",
            buildJsonObject {
                put("factor_type", "totp")
                put("friendly_name", "Vidyalayaa authenticator")
            },
            authorized = false,
            overrideToken = active.accessToken,
        )
        val totp = result.obj("totp")
        TotpEnrollment(
            factorId = result.string("id").orEmpty(),
            secret = totp?.string("secret").orEmpty(),
            uri = totp?.string("uri").orEmpty(),
            qrCode = totp?.string("qr_code"),
        )
    }

    suspend fun unenrollFactor(factorId: String) = withContext(Dispatchers.IO) {
        val active = session ?: throw AuthException("Sign in again.")
        val request = Request.Builder()
            .url("$supabaseUrl/auth/v1/factors/$factorId")
            .delete()
            .header("apikey", anonKey)
            .header("Authorization", "Bearer ${active.accessToken}")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw parseError(response.code, response.body?.string())
        }
    }

    suspend fun requestPasswordReset(email: String, captchaToken: String? = null) = withContext(Dispatchers.IO) {
        requireConfigured()
        val payload = buildJsonObject {
            put("email", email.trim())
            put("redirect_to", redirectUri)
            if (!captchaToken.isNullOrBlank()) {
                put("gotrue_meta_security", buildJsonObject {
                    put("captcha_token", captchaToken)
                })
            }
        }
        val response = runCatching {
            postJson(
                "$supabaseUrl/auth/v1/recover",
                payload,
                authorized = false,
            )
        }.getOrElse { error ->
            // Never reveal whether an address exists, matching the website.
            val message = error.message.orEmpty()
            val code = (error as? AuthException)?.code.orEmpty()
            if (code in setOf("user_not_found", "email_not_confirmed") ||
                message.contains("user not found", true) ||
                message.contains("not confirmed", true)
            ) {
                return@withContext
            }
            throw authNetworkError(error)
        }
        response
    }

    suspend fun reauthenticate() = withContext(Dispatchers.IO) {
        val active = session ?: throw AuthException("Sign in again to verify your identity.")
        getJson("$supabaseUrl/auth/v1/reauthenticate", active)
    }

    suspend fun updatePassword(
        newPassword: String,
        currentPassword: String? = null,
        nonce: String? = null,
    ) = withContext(Dispatchers.IO) {
        val active = session ?: throw AuthException("Sign in again to change your password.")
        if (!currentPassword.isNullOrBlank()) {
            val email = active.email ?: throw AuthException("Account email is unavailable.")
            val verifyPayload = buildJsonObject {
                put("email", email)
                put("password", currentPassword)
            }
            runCatching {
                postJson("$supabaseUrl/auth/v1/token?grant_type=password", verifyPayload, authorized = false)
            }.getOrElse { error ->
                throw AuthException("Current password could not be verified.", (error as? AuthException)?.status ?: 400)
            }
        }
        val payload = buildJsonObject {
            put("password", newPassword)
            if (!nonce.isNullOrBlank()) put("nonce", nonce.trim())
        }
        putUser(active, payload)
    }

    suspend fun updateEmail(newEmail: String) = withContext(Dispatchers.IO) {
        val active = session ?: throw AuthException("Sign in again to change your email.")
        putUser(
            active,
            buildJsonObject {
                put("email", newEmail.trim())
                put("email_redirect_to", redirectUri)
            },
        )
    }

    private fun putUser(active: Session, payload: JsonObject): JsonObject {
        val request = Request.Builder()
            .url("$supabaseUrl/auth/v1/user")
            .put(payload.toString().toRequestBody(jsonMedia))
            .header("apikey", anonKey)
            .header("Authorization", "Bearer ${active.accessToken}")
            .header("Content-Type", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string()
            if (!response.isSuccessful) throw parseError(response.code, body)
            return (body?.let { json.parseToJsonElement(it) } as? JsonObject) ?: JsonObject(emptyMap())
        }
    }

    suspend fun googleEnabled(): Boolean = withContext(Dispatchers.IO) {
        val cached = GoogleSettings.enabled
        if (cached != null) return@withContext cached
        val request = Request.Builder()
            .url("$supabaseUrl/auth/v1/settings")
            .header("apikey", anonKey)
            .get()
            .build()
        val enabled = runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching false
                val body = json.parseToJsonElement(response.body?.string().orEmpty()) as? JsonObject
                (body?.get("external") as? JsonObject)?.get("google")?.jsonPrimitive?.content == "true"
            }
        }.getOrDefault(false)
        GoogleSettings.enabled = enabled
        enabled
    }

    /** Builds a PKCE Google authorization URL. The verifier is kept encrypted on-device. */
    fun beginGoogleSignIn(): String {
        requireConfigured()
        val verifier = base64Url(ByteArray(48).also(SecureRandom()::nextBytes))
        secureStore.put(VERIFIER_KEY, verifier)
        val challenge = base64Url(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        return Uri.parse("$supabaseUrl/auth/v1/authorize").buildUpon()
            .appendQueryParameter("provider", "google")
            .appendQueryParameter("redirect_to", redirectUri)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("scopes", "openid email profile")
            .appendQueryParameter("prompt", "select_account")
            .appendQueryParameter("flow_type", "pkce")
            .build()
            .toString()
    }

    fun needsManualVerificationConfirm(uri: Uri): Boolean {
        val values = extractLinkValues(uri)
        if (values.keys.any { it in setOf("error", "error_code", "error_description") }) return false
        return !values["token_hash"].isNullOrBlank() ||
            (uri.path?.startsWith("/auth/verify") == true)
    }

    suspend fun handleAuthLink(uri: Uri): LinkVerification? = withContext(Dispatchers.IO) {
        val values = extractLinkValues(uri)
        if (values.keys.any { it in setOf("error", "error_code", "error_description") }) {
            throw AuthException(
                values["error_description"] ?: values["error"] ?: "This link is invalid or has expired.",
            )
        }
        val type = values["type"].orEmpty()
        val kind = when (type) {
            "recovery", "invite" -> "password"
            "email_change" -> "email_change"
            else -> "signin"
        }
        val tokenHash = values["token_hash"]
        val code = values["code"]
        val accessToken = values["access_token"]
        val refreshToken = values["refresh_token"]
        val next = when {
            !tokenHash.isNullOrBlank() -> {
                val allowed = setOf("signup", "invite", "email", "magiclink", "recovery", "email_change")
                if (type !in allowed) throw AuthException("This verification link is invalid.")
                val result = postJson(
                    "$supabaseUrl/auth/v1/verify",
                    buildJsonObject {
                        put("type", type)
                        put("token_hash", tokenHash)
                    },
                    authorized = false,
                )
                Session.fromTokenResponse(result)
            }
            !code.isNullOrBlank() -> exchangePkce(code)
            !accessToken.isNullOrBlank() && !refreshToken.isNullOrBlank() -> {
                val result = postJson(
                    "$supabaseUrl/auth/v1/token?grant_type=refresh_token",
                    buildJsonObject { put("refresh_token", refreshToken) },
                    authorized = false,
                )
                Session.fromTokenResponse(result)
            }
            else -> throw AuthException("This link is missing its verification code.")
        }
        if (next.accessToken.isNullOrBlank()) {
            if (kind == "email_change") return@withContext null
            throw AuthException("This link could not be verified. Request a new one.")
        }
        sessionStore.save(next)
        session = next
        LinkVerification(next, kind)
    }

    private fun extractLinkValues(uri: Uri): Map<String, String> {
        val query = uri.queryParameterNames.mapNotNull { key ->
            uri.getQueryParameter(key)?.let { key to it }
        }.toMap()
        val fragment = uri.fragment?.let { parseFragment(it) }.orEmpty()
        return query + fragment
    }

    private fun exchangePkce(code: String): Session {
        val verifier = secureStore.get(VERIFIER_KEY)
            ?: throw AuthException("Open the sign-in request again from this device.")
        val result = postJson(
            "$supabaseUrl/auth/v1/token?grant_type=pkce",
            buildJsonObject {
                put("auth_code", code)
                put("code_verifier", verifier)
            },
            authorized = false,
        )
        secureStore.remove(VERIFIER_KEY)
        return Session.fromTokenResponse(result)
    }

    suspend fun refreshIfNeeded(
        force: Boolean = false,
        failedAccessToken: String? = null,
    ): Session? = withContext(Dispatchers.IO) {
        refreshMutex.withLock {
            val current = session ?: return@withLock null
            if (failedAccessToken != null && current.accessToken != failedAccessToken && !current.expiresSoon) {
                return@withLock current
            }
            if (!force && !current.expiresSoon) return@withLock current
            val result = try {
                postJson(
                    "$supabaseUrl/auth/v1/token?grant_type=refresh_token",
                    buildJsonObject { put("refresh_token", current.refreshToken) },
                    authorized = false,
                )
            } catch (error: Throwable) {
                val rejected = error is AuthException &&
                    (error.status == 400 || error.status == 401 || error.status == 403)
                if (rejected) {
                    sessionStore.clear()
                    session = null
                    return@withLock null
                }
                return@withLock current
            }
            val next = Session.fromTokenResponse(result)
            if (next.accessToken.isBlank()) {
                sessionStore.clear()
                session = null
                return@withLock null
            }
            sessionStore.save(next)
            session = next
            next
        }
    }

    suspend fun accessToken(): String? {
        val current = session ?: return null
        return if (current.expiresSoon) refreshIfNeeded(true)?.accessToken else current.accessToken
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val active = session
        if (active != null) {
            runCatching {
                val request = Request.Builder()
                    .url("$supabaseUrl/auth/v1/logout?scope=local")
                    .post("{}".toRequestBody(jsonMedia))
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer ${active.accessToken}")
                    .build()
                client.newCall(request).execute().close()
            }
        }
        sessionStore.clear()
        secureStore.clearSession()
        secureStore.remove(VERIFIER_KEY)
        session = null
    }

    fun currentJwt(): JsonObject? = session?.claims

    fun currentSessionId(): String? = parseJwtSessionId(session?.claims)

    private fun postJson(
        url: String,
        payload: JsonObject,
        authorized: Boolean,
        overrideToken: String? = null,
    ): JsonObject {
        val builder = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMedia))
            .header("apikey", anonKey)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("User-Agent", "Vidyalayaa-Android/${BuildConfig.VERSION_NAME}")
            .header("X-Client-Info", "vidyalayaa-android/${BuildConfig.VERSION_NAME}")
        val token = overrideToken ?: if (authorized) session?.accessToken else null
        if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
        client.newCall(builder.build()).execute().use { response ->
            val body = response.body?.string()
            if (!response.isSuccessful) throw parseError(response.code, body)
            return (body?.let { json.parseToJsonElement(it) } as? JsonObject) ?: JsonObject(emptyMap())
        }
    }

    private fun getJson(url: String, active: Session): JsonObject {
        val request = Request.Builder()
            .url(url)
            .header("apikey", anonKey)
            .header("Accept", "application/json")
            .header("User-Agent", "Vidyalayaa-Android/${BuildConfig.VERSION_NAME}")
            .header("X-Client-Info", "vidyalayaa-android/${BuildConfig.VERSION_NAME}")
            .header("Authorization", "Bearer ${active.accessToken}")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string()
            if (!response.isSuccessful) throw parseError(response.code, body)
            return (body?.let { json.parseToJsonElement(it) } as? JsonObject) ?: JsonObject(emptyMap())
        }
    }

    private fun parseError(status: Int, body: String?): AuthException {
        val html = body?.trimStart()?.startsWith("<") == true
        if (html) {
            val challenge = body.orEmpty().let {
                it.contains("Just a moment", true) ||
                    it.contains("cf-chl", true) ||
                    it.contains("challenge-platform", true)
            }
            return if (challenge) {
                AuthException(
                    "Security verification interrupted the connection. Please complete the security check and try again.",
                    status,
                    "cloudflare_challenge",
                )
            } else {
                AuthException(
                    "The sign-in service returned an unexpected error (HTTP $status). Please try again.",
                    status,
                    "html_error",
                )
            }
        }
        val parsed = runCatching { json.parseToJsonElement(body.orEmpty()) as? JsonObject }.getOrNull()
        val raw = parsed?.string("msg")
            ?: parsed?.string("message")
            ?: parsed?.string("error_description")
            ?: parsed?.string("error")
            ?: "The request could not be completed."
        val isCaptcha = raw.contains("captcha", true)
        val friendly = when {
            isCaptcha -> "Security verification is required. Complete the security check below and try again."
            raw.contains("Invalid login credentials", true) -> "The email or password is incorrect."
            raw.contains("Email not confirmed", true) -> "Confirm your email address before signing in."
            raw.contains("User already registered", true) -> "An account with this email already exists."
            raw.contains("Password should be", true) -> raw
            raw.contains("rate limit", true) -> "Too many attempts. Wait before trying again."
            raw.contains("invalid_grant", true) -> "This link has expired. Request a new one."
            status == 429 -> "Too many attempts. Wait before trying again."
            status == 422 -> raw
            else -> raw
        }
        val code = if (isCaptcha) "captcha_required" else (parsed?.string("error_code") ?: parsed?.string("code"))
        return AuthException(friendly, status, code)
    }

    private fun authNetworkError(error: Throwable): Throwable = when (error) {
        is AuthException -> error
        is java.net.UnknownHostException,
        is java.net.ConnectException,
        is java.net.SocketTimeoutException,
        -> AuthException("You appear to be offline. Check your connection and try again.", 0, "OFFLINE")
        else -> AuthException(error.message ?: "Could not reach the sign-in service.", 0)
    }

    private fun requireConfigured() {
        if (!configured) throw AuthException(
            "This build has no Supabase project configured. Add the public project URL and anon key to local.properties.",
        )
    }

    private fun parseFragment(fragment: String): Map<String, String> =
        fragment.split('&').mapNotNull { part ->
            val pieces = part.split('=', limit = 2)
            if (pieces.size != 2) null else
                Uri.decode(pieces[0]) to Uri.decode(pieces[1])
        }.toMap()

    private fun base64Url(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonElement)?.let { runCatching { it.jsonPrimitive.content }.getOrNull() }

    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

    private fun JsonObject.array(key: String): JsonArray =
        (this[key] as? JsonArray) ?: JsonArray(emptyList())

    companion object {
        private const val VERIFIER_KEY = "oauth_verifier"
    }
}

class AuthException(
    message: String,
    val status: Int = 0,
    val code: String? = null,
) : Exception(message) {
    val isCaptchaRequired: Boolean
        get() = code == "captcha_required" ||
                code == "cloudflare_challenge" ||
                message?.contains("captcha", ignoreCase = true) == true
}

internal fun parseJwtSessionId(claims: JsonObject?): String? {
    val raw = (claims?.get("session_id") as? JsonElement)
        ?.let { runCatching { it.jsonPrimitive.content }.getOrNull() }
        ?.trim()
        ?: return null
    val uuidPattern = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    return if (uuidPattern.matches(raw)) raw else null
}
