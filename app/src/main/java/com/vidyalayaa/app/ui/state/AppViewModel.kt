package com.vidyalayaa.app.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.VidyalayaaApp
import com.vidyalayaa.app.data.model.ApiException
import com.vidyalayaa.app.data.model.Me
import com.vidyalayaa.app.data.net.ApiClient
import com.vidyalayaa.app.data.net.SecurityEventBus
import com.vidyalayaa.app.data.net.SecurityPromptEvent
import com.vidyalayaa.app.data.repo.WorkspaceSelection
import com.vidyalayaa.app.data.repo.decideWorkspace
import com.vidyalayaa.app.push.NotificationSyncWorker
import com.vidyalayaa.app.ui.components.friendlyMessage
import com.vidyalayaa.app.ui.components.isOffline
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

enum class Phase {
    Booting,
    SignedOut,
    Ready,
    SchoolPicker,
    NoWorkspace,
    MfaEnrollRequired,
    MfaRequired,
    SchoolLoginPaused,
    Error,
}

data class AppUiState(
    val phase: Phase = Phase.Booting,
    val me: Me? = null,
    val error: String? = null,
    val offline: Boolean = false,
    val busy: Boolean = false,
    val fromCache: Boolean = false,
    val stepUpRequired: Boolean = false,
    val platformConsoleMode: Boolean = false,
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

    init {
        viewModelScope.launch {
            SecurityEventBus.events.collect { ev ->
                when (ev) {
                    SecurityPromptEvent.MfaEnrollmentRequired -> {
                        _state.value = _state.value.copy(phase = Phase.MfaEnrollRequired)
                    }
                    SecurityPromptEvent.MfaStepUpRequired -> {
                        _state.value = _state.value.copy(stepUpRequired = true)
                    }
                    SecurityPromptEvent.SessionEnded -> {
                        runCatching { auth.signOut() }
                        settings.resetForSignOut()
                        container.appLock.onSignedOut()
                        api.clearCache()
                        _state.value = AppUiState(
                            phase = Phase.SignedOut,
                            error = "This login session has ended. Sign in again.",
                        )
                    }
                }
            }
        }
    }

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
            val me = resolveWorkspace()
            if (me.school != null && settings.selectedSchoolId.isBlank()) {
                settings.selectedSchoolId = me.school.schoolId
            }
            if (me.school != null) {
                container.secureStore.cache("me:${settings.selectedSchoolId}", meJson(me))
            }
            val nextPhase = when {
                me.securityMfaRequired -> Phase.MfaEnrollRequired
                me.school != null || me.isSuperAdmin -> Phase.Ready
                me.memberships.isNotEmpty() -> Phase.SchoolPicker
                else -> Phase.NoWorkspace
            }
            _state.value = AppUiState(phase = nextPhase, me = me)
            if (nextPhase == Phase.Ready && me.school != null) {
                val sid = me.school.schoolId
                if (me.can("notifications.push") && settings.deviceNotificationsEnabled(me.id, sid)) {
                    container.push.registerIfPossible(me.id, sid)
                }
                if (me.can("notifications.read") && settings.deviceNotificationsEnabled(me.id, sid)) {
                    NotificationSyncWorker.schedule(getApplication())
                }
            }
        } catch (error: Throwable) {
            val cached = if (error.isOffline()) cachedMe() else null
            if (cached != null) {
                _state.value = AppUiState(
                    phase = Phase.Ready,
                    me = cached,
                    offline = true,
                    error = "Showing saved data while offline.",
                    fromCache = true,
                )
            } else if (error is ApiException && error.code == "MFA_REQUIRED") {
                _state.value = AppUiState(phase = Phase.MfaRequired, error = error.message)
            } else if (error is ApiException && error.code == "SCHOOL_LOGIN_DISABLED") {
                _state.value = AppUiState(phase = Phase.SchoolLoginPaused, error = error.message)
            } else if (error is ApiException && error.isSessionEnded) {
                runCatching { auth.signOut() }
                _state.value = AppUiState(
                    phase = Phase.SignedOut,
                    error = describe(error),
                )
            } else {
                _state.value = AppUiState(
                    phase = if (auth.session == null) Phase.SignedOut else Phase.Error,
                    error = describe(error),
                    offline = error.isOffline(),
                )
            }
        }
    }

    /**
     * Loads `/me`, selecting a school when the account belongs to several and
     * clearing a stale selection when the membership no longer exists.
     */
    private suspend fun resolveWorkspace(): Me {
        var clearedStaleSelection = false
        while (true) {
            val stored = settings.selectedSchoolId
            val me = try {
                repo.me()
            } catch (error: ApiException) {
                val stale = error.code == "SCHOOL_CONTEXT_UNAVAILABLE" ||
                    error.code == "SCHOOL_LOGIN_DISABLED"
                if (stale && !clearedStaleSelection && stored.isNotBlank()) {
                    settings.selectedSchoolId = ""
                    api.clearCache()
                    clearedStaleSelection = true
                    continue
                }
                throw error
            }
            when (val decision = decideWorkspace(me, stored)) {
                is WorkspaceSelection.Active -> return decision.me
                is WorkspaceSelection.Empty -> return decision.me
                is WorkspaceSelection.Choose -> return me
                is WorkspaceSelection.Select -> {
                    settings.selectedSchoolId = decision.schoolId
                    api.clearCache()
                    return repo.me()
                }
            }
        }
    }

    /** Keeps the real server code and request id available for support. */
    private fun describe(error: Throwable): String {
        val message = error.friendlyMessage()
        val api = error as? ApiException ?: return message
        val details = buildList {
            if (api.code.isNotBlank() && api.code != "REQUEST_FAILED") add(api.code)
            api.requestId?.takeIf { it.isNotBlank() }?.let { add("request $it") }
        }
        return if (details.isEmpty()) message else "$message (${details.joinToString(", ")})"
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
        if (schoolId == settings.selectedSchoolId && _state.value.me?.school?.schoolId == schoolId) return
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
            val currentUserId = _state.value.me?.id.orEmpty()
            val currentSchoolId = _state.value.me?.school?.schoolId ?: settings.selectedSchoolId
            runCatching { container.push.unregister(currentUserId, currentSchoolId) }
            // Revoke only this Android session on the backend so website & other devices stay independent.
            auth.currentSessionId()?.let { sid -> runCatching { repo.endSession(sid) } }
            NotificationSyncWorker.cancel(getApplication())
            runCatching { auth.signOut() }
            settings.resetForSignOut()
            container.appLock.onSignedOut()
            api.clearCache()
            _state.value = AppUiState(phase = Phase.SignedOut)
            onDone()
        }
    }

    fun clearCache() {
        api.clearCache()
    }

    fun dismissStepUp() {
        _state.value = _state.value.copy(stepUpRequired = false)
    }

    fun onStepUpVerified() {
        _state.value = _state.value.copy(stepUpRequired = false)
        viewModelScope.launch { loadMe(showBoot = false) }
    }

    fun setPlatformConsoleMode(enabled: Boolean) {
        _state.value = _state.value.copy(platformConsoleMode = enabled)
    }

    fun reportActivity() {
        viewModelScope.launch {
            repo.reportSessionActivity()
        }
    }

    fun refreshMe() {
        viewModelScope.launch { loadMe(showBoot = false) }
    }
}
