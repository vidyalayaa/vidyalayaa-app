package com.vidyalayaa.app.nfc

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NfcCardTap(
    val cardUid: String,
    val scannedAt: Long = System.currentTimeMillis(),
)

/**
 * Event bus dispatching physical NFC smart card taps to active UI screens.
 */
object NfcBus {
    private val _lastTap = MutableStateFlow<NfcCardTap?>(null)
    val lastTap: StateFlow<NfcCardTap?> = _lastTap.asStateFlow()

    fun emit(cardUid: String) {
        _lastTap.value = NfcCardTap(cardUid.uppercase())
    }

    fun consume() {
        _lastTap.value = null
    }
}
