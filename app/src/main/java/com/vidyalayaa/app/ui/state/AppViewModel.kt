package com.vidyalayaa.app.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.VidyalayaaApp
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.model.obj
import com.vidyalayaa.app.data.model.string
import com.vidyalayaa.app.data.net.ApiClient
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

enum class Phase { Booting, SignedOut, Ready, NoWorkspace }

data class AppUiState(
    val phase: Phase = Phase.Booting,
    val me: Me? = null,
    val error: String? = null,
    val offline: Boolean = false,
    val busy: Boolean = false,
    val fromCache: Boolean = false,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val container: AppContainer = (app as VidyalayaaApp).container
    private val repo = container.repo
    private val auth = container.auth
    private val settings = container.settings
    private val api: ApiClient = container.api
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private val _themeMode = MutableStateFlow(settings.themeMode)
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _dynamicColor = MutableStateFlow(settings.dynamicColor)
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    val configured: Boolean get() = auth.configured

    fun bootstrap() {
        viewModelScope.launch {
            _state.value = _state.value.copy(phase = Phase.Booting, error = null)
            val session = auth.session
            if (session == null) {
                _state.value = AppUiState(phase = Phase.SignedOut)
                return@launch
            }
            val refreshed = auth.refreshIfNeeded(true)
            if (refreshed == null) {
                _state.value = AppUiState(phase = Phase.SignedOut)
                return@launch
            }
            loadMe(showBoot = true)
        }
    }

    fun onAuthenticated() {
        viewModelScope.launch { loadMe(showBoot = true) }
    }

    fun retry() {
        viewModelScope.launch {
            if (auth.session == null) {
                _state.value = AppUiState(phase = Phase.SignedOut)
            } else {
                loadMe(showBoot = _state.value.me == null)
            }
        }
    }

    private fun cachedMe(): Me? {
        val raw = container.secureStore.cached("me:${settings.selectedSchoolId}") ?: return null
        return runCatching { Me.from(json.parseToJsonElement(raw).jsonObject) }.getOrNull()
    }

    private suspend fun loadMe(showBoot: Boolean) {
        if (showBoot) _state.value = _state.value.copy(phase = Phase.Booting, error = null)
        try {
            val me = repo.me()
            if (me.school != null && settings.selectedSchoolId.isBlank()) {
                settings.selectedSchoolId = me.school.schoolId
            }
            container.secureStore.cache("me:${settings.selectedSchoolId}", meJson(me))
            val phase = when {
                me.school != null -> Phase.Ready
                me.isSuperAdmin -> Phase.Ready
                else -> Phase.NoWorkspace
            }
            _state.value = AppUiState(phase = phase, me = me, fromCache = false)
            if (phase == Phase.Ready) {
                container.push.registerIfPossible()
            }
        } catch (error: Throwable) {
            val cached = cachedMe()
            if (cached != null) {
                _state.value = AppUiState(
                    phase = Phase.Ready,
                    me = cached,
                    offline = error.isOffline(),
                    error = if (error.isOffline()) "Showing saved data while offline." else null,
                    fromCache = true,
                )
            } else {
                _state.value = AppUiState(
                    phase = if (auth.session == null) Phase.SignedOut else Phase.NoWorkspace,
                    error = error.friendlyMessage(),
                    offline = error.isOffline(),
                )
            }
        }
    }

    private fun meJson(me: Me): String {
        fun membership(m: com.vidyalayaa.app.data.model.Membership) = buildJsonObject {
            put("school_id", m.schoolId)
            put("school_name", m.schoolName)
            put("timezone", m.timezone)
            put("role", m.role)
            put("permissions", buildJsonArray { m.permissions.forEach { add(JsonPrimitive(it)) } })
        }
        val value = buildJsonObject {
            put("id", me.id)
            put("full_name", me.fullName)
            put("email", me.email)
            if (me.platformRole != null) put("platform_role", me.platformRole)
            put("security_mfa_required", me.securityMfaRequired)
            put("memberships", buildJsonArray { me.memberships.forEach { add(membership(it)) } })
            me.school?.let { put("school", membership(it)) }
            put("features", buildJsonObject {
                me.features.forEach { (key, enabled) -> put(key, enabled) }
            })
            put("limits", buildJsonObject {
                me.limits.forEach { (key, limit) -> put(key, limit) }
            })
        }
        return value.toString()
    }

    fun selectSchool(schoolId: String) {
        if (schoolId == settings.selectedSchoolId) return
        settings.selectedSchoolId = schoolId
        api.clearCache()
        viewModelScope.launch { loadMe(showBoot = true) }
    }

    fun setThemeMode(mode: String) {
        settings.themeMode = mode
        _themeMode.value = mode
    }

    fun setDynamicColor(enabled: Boolean) {
        settings.dynamicColor = enabled
        _dynamicColor.value = enabled
    }

    fun signOut(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            runCatching { container.push.unregister() }
            runCatching { auth.signOut() }
            settings.resetForSignOut()
            api.clearCache()
            _state.value = AppUiState(phase = Phase.SignedOut)
            onDone()
        }
    }

    fun clearCache() {
        api.clearCache()
    }
}
