package com.liasse.mobile.scanner

import com.liasse.mobile.core.utils.BookValidationError
import com.liasse.mobile.model.ReadingStatus

data class ScanIsbnUIState(
    val targetStatus: ReadingStatus,
    val cameraPermission: CameraPermission = CameraPermission.UNKNOWN,
    val isCameraUnavailable: Boolean = false,
    val phase: ScanPhase = ScanPhase.Scanning,
    val scanHint: ScanHint? = null,
    val manualEntry: ManualIsbnEntry? = null,
) {
    val isCameraActive: Boolean
        get() = phase == ScanPhase.Scanning &&
            cameraPermission == CameraPermission.GRANTED &&
            !isCameraUnavailable &&
            manualEntry == null
}

enum class CameraPermission {
    UNKNOWN,
    GRANTED,
    DENIED,
    PERMANENTLY_DENIED,
}

enum class ScanHint {
    NOT_AN_ISBN,
    INVALID_CHECKSUM,
}

data class ManualIsbnEntry(
    val value: String = "",
    val error: IsbnInputError? = null,
)

enum class IsbnInputError {
    INVALID_FORMAT,
    INVALID_CHECKSUM,
    NOT_AN_ISBN,
}

sealed interface ScanPhase {
    data object Scanning : ScanPhase

    data class Loading(
        val isbn: String,
    ) : ScanPhase

    data class Results(
        val isbn: String,
        val books: List<IsbnBookUiModel>,
        val selection: BookSelection? = null,
    ) : ScanPhase

    data class Empty(
        val isbn: String,
    ) : ScanPhase

    data class Error(
        val isbn: String,
    ) : ScanPhase

    data class Success(
        val title: String,
        val status: ReadingStatus,
    ) : ScanPhase {
        val canAddAnother: Boolean
            get() = status != ReadingStatus.READING
    }
}

data class BookSelection(
    val bookId: String,
    val status: ReadingStatus,
    val totalPages: String,
    val isPageCountMissing: Boolean,
    val validationErrors: Set<BookValidationError> = emptySet(),
    val isSaving: Boolean = false,
    val hasSaveError: Boolean = false,
    val hasBookInProgressError: Boolean = false,
)

data class IsbnBookUiModel(
    val id: String,
    val title: String,
    val authors: String?,
    val publisher: String?,
    val publishedYear: String?,
    val isbn: String,
    val coverUrl: String?,
    val pageCount: String?,
)
