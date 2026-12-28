package com.liasse.mobile.scanner.cover

import java.io.File

sealed interface CoverScanUIAction {
    data object OnBarcodeSelected : CoverScanUIAction

    data object OnCoverSelected : CoverScanUIAction

    data object OnSignInClicked : CoverScanUIAction

    data object OnTurnOnAiClicked : CoverScanUIAction

    data object OnNotNowClicked : CoverScanUIAction

    data object OnCameraUnavailable : CoverScanUIAction

    data object OnCaptureStarted : CoverScanUIAction

    data class OnPhotoTaken(
        val photo: File,
    ) : CoverScanUIAction

    data object OnCaptureFailed : CoverScanUIAction

    data object OnRetryClicked : CoverScanUIAction

    data object OnTakeAnotherPhotoClicked : CoverScanUIAction

    data object OnAddManuallyClicked : CoverScanUIAction

    data object OnBooksShown : CoverScanUIAction
}
