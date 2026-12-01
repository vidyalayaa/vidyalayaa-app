package com.vidyalayaa.app

import android.util.Base64
import com.vidyalayaa.app.data.auth.AuthRepository
import com.vidyalayaa.app.data.auth.Session
import com.vidyalayaa.app.data.local.KeyValueVault
import com.vidyalayaa.app.data.local.SessionStore
import com.vidyalayaa.app.data.model.ApiException
import com.vidyalayaa.app.data.net.ApiClient
import com.vidyalayaa.app.data.net.SecurityEventBus
import com.vidyalayaa.app.data.net.SecurityPromptEvent
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

private class InMemoryVault : KeyValueVault {
    private val map = linkedMapOf<String, String>()
    override fun put(key: String, value: String) { map[key] = value }
    override fun get(key: String): String? = map[key]
    override fun remove(key: String) { map.remove(key) }
    override fun clearSession() { map.remove("session") }
    override fun clearCache() { map.keys.removeAll { it.startsWith("cache:") } }
    override fun cache(key: String, json: String) { map["cache:$key"] = json }
    override fun cached(key: String): String? = map["cache:$key"]
}

class SessionManagementTest {

    private fun fakeJwt(
        sub: String = "user-1",
        sid: String = "11111111-1111-4111-8111-111111111111",
        exp: Long = System.currentTimeMillis() / 1000 + 3600,
        aal: String = "aal1",
    ): String {
        val header = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val payload = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"sub":"$sub","session_id":"$sid","exp":$exp,"aal":"$aal"}""".toByteArray())
        return "$header.$payload.sig"
    }

    @Test
    fun testSessionPersistsAcrossAppRestartAndDeviceReboot() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            val access = fakeJwt()
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"access_token":"$access","refresh_token":"rt-1","expires_in":3600,"user":{"id":"user-1","email":"teacher@school.edu"}}"""),
            )
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"factors":[]}"""))

            val vault = InMemoryVault()
            val store1 = SessionStore(vault)
            val auth1 = AuthRepository(
                context = null,
                secureStore = vault,
                sessionStore = store1,
                supabaseUrlOverride = server.url("/").toString().trimEnd('/'),
                anonKeyOverride = "a".repeat(48),
            )

            val result = auth1.signInWithPassword("teacher@school.edu", "secret")
            assertEquals(access, result.session.accessToken)
            assertEquals("rt-1", result.session.refreshToken)

            // Simulate app restart / device reboot with a fresh SessionStore & AuthRepository reading the persisted vault.
            val store2 = SessionStore(vault)
            val auth2 = AuthRepository(
                context = null,
                secureStore = vault,
                sessionStore = store2,
                supabaseUrlOverride = server.url("/").toString().trimEnd('/'),
                anonKeyOverride = "a".repeat(48),
            )
            assertNotNull(auth2.session)
            assertEquals(access, auth2.session?.accessToken)
            assertEquals("rt-1", auth2.session?.refreshToken)
            assertEquals("user-1", auth2.session?.userId)
            assertEquals("teacher@school.edu", auth2.session?.email)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun testAutomaticTokenRefreshOnExpiredAccessToken() = runBlocking {
        val server = MockWebServer()
        val oldAccess = fakeJwt(exp = System.currentTimeMillis() / 1000 - 120)
        val newAccess = fakeJwt(exp = System.currentTimeMillis() / 1000 + 3600)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/auth/v1/token?grant_type=refresh_token" -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"access_token":"$newAccess","refresh_token":"rt-2","expires_in":3600,"user":{"id":"user-1"}}""")
                    "/api/v1/me" -> {
                        val authHeader = request.getHeader("Authorization")
                        if (authHeader == "Bearer $newAccess") {
                            MockResponse().setResponseCode(200).setBody("""{"id":"user-1","idle_expires_at":null}""")
                        } else {
                            MockResponse().setResponseCode(401).setBody("""{"error":{"code":"UNAUTHENTICATED"}}""")
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()
        try {
            val vault = InMemoryVault()
            val store = SessionStore(vault)
            store.save(Session(oldAccess, "rt-1", System.currentTimeMillis() / 1000 - 120, "user-1", null))

            val base = server.url("/").toString().trimEnd('/')
            val auth = AuthRepository(null, vault, store, base, "a".repeat(48))
            val api = ApiClient(auth, null, vault, baseUrlOverride = base, schoolIdOverride = "")

            val me = api.me()
            assertTrue(me.toString().contains("user-1"))
            assertEquals(newAccess, auth.session?.accessToken)
            assertEquals("rt-2", auth.session?.refreshToken)
            assertEquals("rt-2", store.load()?.refreshToken)
            assertNull(store.load()?.email)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun testConcurrent401ResponsesRefreshTokenOnlyOnce() = runBlocking {
        val server = MockWebServer()
        val staleAccess = fakeJwt(sub = "user-1", exp = System.currentTimeMillis() / 1000 + 3600)
        val freshAccess = fakeJwt(sub = "user-1", sid = "22222222-2222-4222-8222-222222222222", exp = System.currentTimeMillis() / 1000 + 3600)
        val refreshCount = AtomicInteger(0)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/auth/v1/token?grant_type=refresh_token" -> {
                        refreshCount.incrementAndGet()
                        Thread.sleep(50)
                        MockResponse()
                            .setResponseCode(200)
                            .setBody("""{"access_token":"$freshAccess","refresh_token":"rt-rotated","expires_in":3600,"user":{"id":"user-1"}}""")
                    }
                    "/api/v1/me" -> {
                        if (request.getHeader("Authorization") == "Bearer $freshAccess") {
                            MockResponse().setResponseCode(200).setBody("""{"id":"user-1"}""")
                        } else {
                            MockResponse().setResponseCode(401).setBody("""{"error":{"code":"UNAUTHENTICATED"}}""")
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()
        try {
            val vault = InMemoryVault()
            val store = SessionStore(vault)
            store.save(Session(staleAccess, "rt-1", System.currentTimeMillis() / 1000 + 3600, "user-1", "a@b.com"))

            val base = server.url("/").toString().trimEnd('/')
            val auth = AuthRepository(null, vault, store, base, "a".repeat(48))
            val api = ApiClient(auth, null, vault, baseUrlOverride = base, schoolIdOverride = "")

            val results = listOf(
                async { api.me() },
                async { api.me() },
            ).awaitAll()

            assertEquals(2, results.size)
            assertEquals(1, refreshCount.get())
            assertEquals("rt-rotated", auth.session?.refreshToken)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun testOfflineRefreshPreservesPersistedSession() = runBlocking {
        val server = MockWebServer()
        server.start()
        val deadUrl = server.url("/").toString().trimEnd('/')
        server.shutdown()

        val vault = InMemoryVault()
        val store = SessionStore(vault)
        val expiredAccess = fakeJwt(exp = System.currentTimeMillis() / 1000 - 300)
        store.save(Session(expiredAccess, "rt-offline", System.currentTimeMillis() / 1000 - 300, "user-1", "a@b.com"))

        val auth = AuthRepository(null, vault, store, deadUrl, "a".repeat(48))
        val session = auth.refreshIfNeeded(true)

        assertNotNull(session)
        assertEquals("rt-offline", auth.session?.refreshToken)
        assertNotNull(store.load())
    }

    @Test
    fun testRevokedRefreshTokenClearsSessionAndEmitsSessionEnded() = runBlocking {
        val server = MockWebServer()
        val access = fakeJwt(exp = System.currentTimeMillis() / 1000 + 3600)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/api/v1/me" -> MockResponse().setResponseCode(401).setBody("""{"error":{"code":"UNAUTHENTICATED"}}""")
                    "/auth/v1/token?grant_type=refresh_token" -> MockResponse()
                        .setResponseCode(400)
                        .setBody("""{"error":"invalid_grant","error_description":"Invalid Refresh Token"}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()
        try {
            val vault = InMemoryVault()
            val store = SessionStore(vault)
            store.save(Session(access, "rt-revoked", System.currentTimeMillis() / 1000 + 3600, "user-1", null))

            val base = server.url("/").toString().trimEnd('/')
            val auth = AuthRepository(null, vault, store, base, "a".repeat(48))
            val api = ApiClient(auth, null, vault, baseUrlOverride = base, schoolIdOverride = "")

            var capturedEvent: SecurityPromptEvent? = null
            val collector = launch {
                capturedEvent = withTimeout(2000) {
                    SecurityEventBus.events.first { it is SecurityPromptEvent.SessionEnded }
                }
            }
            var failed: ApiException? = null
            try {
                api.me()
            } catch (e: ApiException) {
                failed = e
            }
            collector.join()

            assertNotNull(failed)
            assertEquals(401, failed?.status)
            assertTrue(capturedEvent is SecurityPromptEvent.SessionEnded)
            assertNull(auth.session)
            assertNull(store.load())
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun testAndroidSignOutUsesLocalScopeOnly() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(204))
        server.start()
        try {
            val vault = InMemoryVault()
            val store = SessionStore(vault)
            store.save(Session(fakeJwt(), "rt-1", System.currentTimeMillis() / 1000 + 3600, "user-1", "a@b.com"))

            val auth = AuthRepository(null, vault, store, server.url("/").toString().trimEnd('/'), "a".repeat(48))
            auth.signOut()

            val recorded = server.takeRequest()
            assertEquals("POST", recorded.method)
            assertEquals("/auth/v1/logout?scope=local", recorded.path)
            assertFalse(recorded.path.orEmpty().contains("global"))
            assertNull(auth.session)
            assertNull(store.load())
        } finally {
            server.shutdown()
        }
    }
}
