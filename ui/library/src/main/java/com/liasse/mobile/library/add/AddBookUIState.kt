package com.liasse.mobile.library.add

import androidx.annotation.StringRes
import com.liasse.mobile.core.utils.BookValidationError
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.ReadingStatus

data class AddBookUiState(
    val isSaving: Boolean = false,
    val bookItem: AddBookItem = AddBookItem(),
    val readBookCount: Int = 0,
    val validationErrors: Set<BookValidationError> = emptySet(),
    val isGenreSheetVisible: Boolean = false,
    val isCoverTooLarge: Boolean = false,
    val isOfflineDialogVisible: Boolean = false,
    @StringRes val error: Int? = null,
)

data class AddBookItem(
    val title: String = "",
    val author: String = "",
    val genre: BookGenre? = null,
    val status: ReadingStatus = ReadingStatus.ALREADY_READ,
    val rating: Float = 0f,
    val startedDate: Long? = null,
    val finishedDate: Long? = null,
    val totalPages: String = "",
    val summary: String = "",
    val note: String = "",
    val selectedCoverUri: String? = null,
)
