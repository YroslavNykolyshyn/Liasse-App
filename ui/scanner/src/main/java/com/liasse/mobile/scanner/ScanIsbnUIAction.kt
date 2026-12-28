package com.liasse.mobile.scanner

import com.liasse.mobile.model.isbn.IsbnBook

sealed interface ScanIsbnUIAction {
    data object OnBackClicked : ScanIsbnUIAction

    data object OnAddManuallyClicked : ScanIsbnUIAction

    data class OnCameraPermissionResult(
        val isGranted: Boolean,
        val canAskAgain: Boolean,
    ) : ScanIsbnUIAction

    data object OnCameraUnavailable : ScanIsbnUIAction

    data class OnBarcodeDetected(
        val rawValue: String,
    ) : ScanIsbnUIAction

    data class OnCoverBooksFound(
        val books: List<IsbnBook>,
    ) : ScanIsbnUIAction

    data object OnEnterIsbnClicked : ScanIsbnUIAction

    data class OnManualIsbnChanged(
        val value: String,
    ) : ScanIsbnUIAction

    data object OnManualIsbnSubmitted : ScanIsbnUIAction

    data object OnManualEntryDismissed : ScanIsbnUIAction

    data class OnBookSelected(
        val bookId: String,
    ) : ScanIsbnUIAction

    data class OnTotalPagesChanged(
        val value: String,
    ) : ScanIsbnUIAction

    data object OnConfirmAddClicked : ScanIsbnUIAction

    data object OnSelectionDismissed : ScanIsbnUIAction

    data object OnRetryClicked : ScanIsbnUIAction

    data object OnScanAgainClicked : ScanIsbnUIAction

    data object OnDoneClicked : ScanIsbnUIAction
}
