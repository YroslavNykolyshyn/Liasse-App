package com.liasse.mobile.home.book_in_progress.finish

import androidx.annotation.StringRes
import com.liasse.mobile.core.utils.BookValidationError
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.BookGenre

data class FinishBookUIState(
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val isSaving: Boolean = false,
    val book: BookData? = null,
    val rating: Float = 0f,
    val summary: String = "",
    val note: String = "",
    val genre: BookGenre? = null,
    val totalPages: String = "",
    val validationErrors: Set<BookValidationError> = emptySet(),
    val isGenreSheetVisible: Boolean = false,
    @StringRes val error: Int? = null,
)
