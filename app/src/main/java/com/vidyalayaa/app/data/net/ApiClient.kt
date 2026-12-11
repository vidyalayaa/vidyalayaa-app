package com.vidyalayaa.app.data.net

import com.vidyalayaa.app.BuildConfig
import com.vidyalayaa.app.data.auth.AuthRepository
import com.vidyalayaa.app.data.local.AppSettings
import com.vidyalayaa.app.data.local.KeyValueVault
import com.vidyalayaa.app.data.model.ApiException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class CachedJson(val value: JsonElement, val fromCache: Boolean, val cachedAt: Long? = null)

sealed interface SecurityPromptEvent {
    data object MfaEnrollmentRequired : SecurityPromptEvent
    data object MfaStepUpRequired : SecurityPromptEvent
    data object SessionEnded : SecurityPromptEvent
}

object SecurityEventBus {
    private val _events = kotlinx.coroutines.flow.MutableSharedFlow<SecurityPromptEvent>(extraBufferCapacity = 4)
    val events: kotlinx.coroutines.flow.SharedFlow<SecurityPromptEvent> = _events

    fun emit(event: SecurityPromptEvent) {
        _events.tryEmit(event)
    }
}

class ApiClient(
    private val auth: AuthRepository,
    private val settings: AppSettings?,
    private val secureStore: KeyValueVault,
    private val baseUrlOverride: String? = null,
    private val schoolIdOverride: String? = null,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val baseUrl: String get() = (baseUrlOverride ?: settings?.apiBaseUrl.orEmpty()).trimEnd('/')

    val schoolId: String get() = schoolIdOverride ?: settings?.selectedSchoolId.orEmpty()

    suspend fun me(): JsonElement = get("/me")

    suspend fun get(
        path: String,
        query: Map<String, String?> = emptyMap(),
        useCache: Boolean = false,
    ): JsonElement {
        val request = buildRequest("GET", path, query, null, emptyMap())
        val response = callWithAuth(request)
        val value = response.use { parseResponse(it) }
        if (useCache) {
            secureStore.cache(cacheKey(path, query), value.toString())
        }
        return value
    }

    suspend fun getWithCache(
        path: String,
        query: Map<String, String?> = emptyMap(),
    ): CachedJson = withContext(Dispatchers.IO) {
        val request = buildRequest("GET", path, query, null, emptyMap())
        try {
            val response = callWithAuth(request)
            val value = response.use { parseResponse(it) }
            secureStore.cache(cacheKey(path, query), value.toString())
            CachedJson(value, false)
        } catch (error: ApiException) {
            val cached = secureStore.cached(cacheKey(path, query))
            if (error.isOffline && cached != null) {
                CachedJson(json.parseToJsonElement(cached), true)
            } else throw error
        }
    }

    suspend fun post(
        path: String,
        body: JsonElement,
        idempotencyKey: String? = null,
    ): JsonElement = send("POST", path, body, idempotencyKey)

    suspend fun put(
        path: String,
        body: JsonElement,
        idempotencyKey: String? = null,
    ): JsonElement = send("PUT", path, body, idempotencyKey)

    suspend fun patch(
        path: String,
        body: JsonElement,
        idempotencyKey: String? = null,
    ): JsonElement = send("PATCH", path, body, idempotencyKey)

    suspend fun delete(
        path: String,
        body: JsonElement? = null,
        idempotencyKey: String? = null,
    ): JsonElement = send("DELETE", path, body, idempotencyKey)

    private suspend fun send(
        method: String,
        path: String,
        body: JsonElement?,
        idempotencyKey: String? = null,
    ): JsonElement = withContext(Dispatchers.IO) {
        val headers = buildMap {
            if (!idempotencyKey.isNullOrBlank()) put("Idempotency-Key", idempotencyKey)
        }
        val request = buildRequest(method, path, emptyMap(), body, headers)
        callWithAuth(request).use { parseResponse(it) }
    }

    suspend fun upload(
        path: String,
        parts: List<MultipartPart>,
        method: String = "POST",
    ): JsonElement = withContext(Dispatchers.IO) {
        val multipart = MultipartBody.Builder().setType(MultipartBody.FORM)
        parts.forEach { part ->
            if (part.bytes != null) {
                multipart.addFormDataPart(
                    part.name,
                    part.fileName,
                    part.bytes.toRequestBody(part.mediaType?.toMediaType()),
                )
            } else {
                multipart.addFormDataPart(part.name, part.value.orEmpty())
            }
        }
        val builder = Request.Builder()
            .url(apiUrl(path))
            .method(method, multipart.build())
        addCommonHeaders(builder)
        callWithAuth(builder.build()).use { parseResponse(it) }
    }

    suspend fun uploadRaw(
        path: String,
        mediaType: String,
        bytes: ByteArray,
        headers: Map<String, String> = emptyMap(),
    ): JsonElement = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(apiUrl(path))
            .put(bytes.toRequestBody(mediaType.toMediaType()))
        addCommonHeaders(builder)
        headers.forEach { (key, value) -> builder.header(key, value) }
        callWithAuth(builder.build()).use { parseResponse(it) }
    }

    suspend fun downloadToFile(
        path: String,
        query: Map<String, String?> = emptyMap(),
        destination: File,
    ): File = withContext(Dispatchers.IO) {
        val request = buildRequest("GET", path, query, null, emptyMap())
        val response = executeWithRefresh(request)
        response.use {
            if (!it.isSuccessful) throw toApiError(it)
            destination.parentFile?.mkdirs()
            it.body?.byteStream()?.use { input ->
                destination.outputStream().use { output -> input.copyTo(output, 128 * 1024) }
            } ?: throw ApiException("EMPTY_FILE", 0, "The file was empty.")
            destination
        }
    }

    suspend fun uploadRawAbsoluteUrl(
        absoluteUrl: String,
        mediaType: String,
        bytes: ByteArray,
    ) = withContext(Dispatchers.IO) {
        // Direct signed Storage upload: never attach Vidyalayaa Auth/X-School-Id headers to storage URL.
        val request = Request.Builder()
            .url(absoluteUrl)
            .put(bytes.toRequestBody(mediaType.toMediaType()))
            .build()
        val response = try {
            client.newCall(request).execute()
        } catch (error: IOException) {
            throw networkError(error)
        }
        response.use {
            if (!it.isSuccessful) {
                throw ApiException("UPLOAD_FAILED", it.code, "Could not upload file (HTTP ${it.code}).")
            }
        }
    }

    suspend fun downloadAbsoluteUrlToFile(
        absoluteUrl: String,
        destination: File,
    ): File = withContext(Dispatchers.IO) {
        // Signed external URL (e.g. Supabase Storage): never forward Auth bearer token.
        val request = Request.Builder().url(absoluteUrl).get().build()
        val response = try {
            client.newCall(request).execute()
        } catch (error: IOException) {
            throw networkError(error)
        }
        response.use {
            if (!it.isSuccessful) {
                throw ApiException("DOWNLOAD_FAILED", it.code, "Could not download file (HTTP ${it.code}).")
            }
            destination.parentFile?.mkdirs()
            it.body?.byteStream()?.use { input ->
                destination.outputStream().use { output -> input.copyTo(output, 128 * 1024) }
            } ?: throw ApiException("EMPTY_FILE", 0, "The file was empty.")
            destination
        }
    }

    suspend fun downloadBytes(path: String): Pair<ByteArray, String?> = withContext(Dispatchers.IO) {
        val request = buildRequest("GET", path, emptyMap(), null, emptyMap())
        val response = executeWithRefresh(request)
        response.use {
            if (!it.isSuccessful) throw toApiError(it)
            val bytes = it.body?.bytes() ?: throw ApiException("EMPTY_FILE", 0, "The file was empty.")
            bytes to it.header("Content-Type")
        }
    }

    suspend fun uploadBytes(
        method: String,
        path: String,
        mediaType: String,
        bytes: ByteArray,
    ): JsonElement = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(apiUrl(path))
            .method(method, bytes.toRequestBody(mediaType.toMediaType()))
        addCommonHeaders(builder)
        callWithAuth(builder.build()).use { parseResponse(it) }
    }

    fun clearCache() = secureStore.clearCache()

    private suspend fun callWithAuth(request: Request): Response {
        val response = executeWithRefresh(request)
        if (response.isSuccessful) return response
        response.use { throw toApiError(it) }
    }

    private suspend fun executeWithRefresh(request: Request): Response = withContext(Dispatchers.IO) {
        var token = auth.accessToken()
        if (token.isNullOrBlank()) {
            throw ApiException("UNAUTHENTICATED", 401, "Sign in to continue.")
        }
        fun withToken(value: String): Request =
            request.newBuilder().header("Authorization", "Bearer $value").build()

        var response = try {
            client.newCall(withToken(token)).execute()
        } catch (error: IOException) {
            throw networkError(error)
        }
        if (response.code == 401) {
            val firstBody = response.body?.string()
            if (firstBody?.contains("SESSION_ENDED") == true) {
                response.close()
                SecurityEventBus.emit(SecurityPromptEvent.SessionEnded)
                throw ApiException("SESSION_ENDED", 401, "This login session has ended. Sign in again.")
            }
            response.close()
            val refreshed = auth.refreshIfNeeded(force = true, failedAccessToken = token) ?: run {
                SecurityEventBus.emit(SecurityPromptEvent.SessionEnded)
                throw ApiException("UNAUTHENTICATED", 401, "Your session expired. Sign in again.")
            }
            token = refreshed.accessToken
            response = try {
                client.newCall(withToken(token)).execute()
            } catch (error: IOException) {
                throw networkError(error)
            }
        }
        response
    }

    private fun buildRequest(
        method: String,
        path: String,
        query: Map<String, String?>,
        body: JsonElement?,
        headers: Map<String, String>,
    ): Request {
        val urlBuilder = apiUrl(path).newBuilder()
        query.forEach { (key, value) -> if (value != null && value.isNotBlank()) urlBuilder.addQueryParameter(key, value) }
        val builder = Request.Builder().url(urlBuilder.build())
        when (method) {
            "GET" -> builder.get()
            "DELETE" -> if (body != null) {
                builder.delete(body.toString().toRequestBody(jsonMedia))
            } else {
                builder.delete()
            }
            else -> builder.method(method, (body ?: JsonNull).toString().toRequestBody(jsonMedia))
        }
        addCommonHeaders(builder)
        headers.forEach { (key, value) -> builder.header(key, value) }
        return builder.build()
    }

    private fun addCommonHeaders(builder: Request.Builder) {
        builder.header("Accept", "application/json")
        builder.header("User-Agent", "Vidyalayaa-Android/${BuildConfig.VERSION_NAME}")
        builder.header("X-Client-Info", "vidyalayaa-android/${BuildConfig.VERSION_NAME}")
        if (schoolId.isNotBlank()) builder.header("X-School-Id", schoolId)
        if (BuildConfig.DEBUG) builder.header("X-Debug-Client", "android")
    }

    private fun apiUrl(path: String): okhttp3.HttpUrl {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val full = baseUrl + "/api/v1" + normalizedPath
        return full.toHttpUrlOrNull()
            ?: throw ApiException("INVALID_SERVER", 0, "The API server address is invalid.")
    }

    private fun parseResponse(response: Response): JsonElement {
        val raw = response.body?.string()
        if (response.code == 204) return JsonObject(emptyMap())
        if (!response.isSuccessful) {
            throw parseErrorResponse(response.code, raw, response.header("X-Request-Id"))
        }
        if (raw.isNullOrBlank()) return JsonObject(emptyMap())
        return runCatching { json.parseToJsonElement(raw) }
            .getOrElse { throw ApiException("INVALID_RESPONSE", response.code, "The server returned an unreadable response.") }
    }

    private fun toApiError(response: Response): ApiException {
        val raw = runCatching { response.body?.string() }.getOrNull()
        return parseErrorResponse(response.code, raw, response.header("X-Request-Id"))
    }

    private fun parseErrorResponse(status: Int, raw: String?, requestId: String?): ApiException {
        val parsed = runCatching {
            (raw?.let { json.parseToJsonElement(it) } as? JsonObject)
        }.getOrNull()
        val error = parsed?.get("error") as? JsonObject
        if (error == null && parsed == null && looksLikeHtml(raw)) {
            val message = when {
                looksLikeCloudflare(raw) ->
                    "Security verification interrupted this request. Wait a moment and tap Retry."
                status == 503 && raw?.contains("service is stopped", ignoreCase = true) == true ->
                    "The school service is currently stopped. Ask your administrator to start it."
                else -> "The school service returned an unexpected response (HTTP $status) instead of JSON."
            }
            return ApiException(
                if (looksLikeCloudflare(raw)) "CLOUDFLARE_CHALLENGE" else "HTML_ERROR",
                status,
                message,
                requestId,
            )
        }
        val code = error?.string("code") ?: parsed?.string("code") ?: when (status) {
            401 -> "UNAUTHENTICATED"
            403 -> "FORBIDDEN"
            404 -> "NOT_FOUND"
            409 -> "CONFLICT"
            422 -> "VALIDATION_FAILED"
            429 -> "RATE_LIMITED"
            503 -> "SERVICE_UNAVAILABLE"
            else -> "REQUEST_FAILED"
        }
        val message = error?.string("message")
            ?: parsed?.string("message")
            ?: when (status) {
                401 -> "Your session expired. Sign in again."
                403 -> "Your role does not have access to this area."
                404 -> "This record is unavailable for your school."
                429 -> "Too many requests. Please wait a moment."
                503 -> "The school service is temporarily unavailable."
                else -> "The request could not be completed."
            }
        val details = error?.get("details") ?: error?.get("issues")
        when (code) {
            "MFA_ENROLLMENT_REQUIRED" -> SecurityEventBus.emit(SecurityPromptEvent.MfaEnrollmentRequired)
            "MFA_STEP_UP_REQUIRED" -> SecurityEventBus.emit(SecurityPromptEvent.MfaStepUpRequired)
            "SESSION_ENDED" -> SecurityEventBus.emit(SecurityPromptEvent.SessionEnded)
        }
        return ApiException(code, status, message, requestId, details)
    }

    private fun looksLikeHtml(raw: String?): Boolean =
        raw?.trimStart()?.startsWith("<") == true

    private fun looksLikeCloudflare(raw: String?): Boolean {
        val body = raw ?: return false
        return body.contains("Just a moment", ignoreCase = true) ||
            body.contains("cf-chl", ignoreCase = true) ||
            body.contains("challenge-platform", ignoreCase = true) ||
            body.contains("Attention Required", ignoreCase = true)
    }

    private fun networkError(error: IOException): ApiException = when (error) {
        is UnknownHostException,
        is ConnectException,
        is SocketTimeoutException,
        -> ApiException("OFFLINE", 0, "You appear to be offline. Loaded data may be out of date.")
        else -> ApiException("NETWORK_ERROR", 0, error.message ?: "Could not reach the school service.")
    }

    private fun cacheKey(path: String, query: Map<String, String?>): String =
        schoolId + "|" + path + "|" + query.entries.filter { it.value != null }.sortedBy { it.key }
            .joinToString("&") { "${it.key}=${it.value}" }

    private fun JsonObject.string(key: String): String? =
        (this[key])?.let { runCatching { it.toString().trim('"') }.getOrNull() }
}

data class MultipartPart(
    val name: String,
    val bytes: ByteArray? = null,
    val fileName: String? = null,
    val mediaType: String? = null,
    val value: String? = null,
)
