package com.liasse.mobile.scanner.cover

import com.liasse.mobile.model.cover.AiQuota
import com.liasse.mobile.model.isbn.IsbnBook

data class CoverScanUIState(
    val access: CoverAccess = CoverAccess.LOADING,
    val isCoverSelected: Boolean = false,
    val quota: AiQuota? = null,
    val phase: CoverPhase = CoverPhase.Camera,
    val isCapturing: Boolean = false,
    val isCameraUnavailable: Boolean = false,
    val foundBooks: List<IsbnBook> = emptyList(),
) {
    val isAvailable: Boolean
        get() = access != CoverAccess.UNAVAILABLE

    val isCoverVisible: Boolean
        get() = isAvailable && isCoverSelected

    val isModeSwitchVisible: Boolean
        get() = isAvailable && phase != CoverPhase.Searching && !isCapturing
}

enum class CoverAccess {
    LOADING,
    UNAVAILABLE,
    SIGNED_OUT,
    CONSENT_NEEDED,
    READY,
}

sealed interface CoverPhase {
    data object Camera : CoverPhase

    data object Searching : CoverPhase

    data object Unreadable : CoverPhase

    data object LimitReached : CoverPhase

    data class Failed(
        val isOffline: Boolean,
    ) : CoverPhase
}
