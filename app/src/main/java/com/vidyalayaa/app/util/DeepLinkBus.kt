package com.vidyalayaa.app.util

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Carries auth callbacks and notification deep links into the Compose tree. */
object DeepLinkBus {
    private val _uri = MutableStateFlow<Uri?>(null)
    val uri: StateFlow<Uri?> = _uri.asStateFlow()

    fun emit(value: Uri?) {
        _uri.value = value
    }

    fun consume() {
        _uri.value = null
    }
}
