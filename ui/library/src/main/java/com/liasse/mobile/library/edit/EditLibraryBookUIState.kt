package com.liasse.mobile.library.edit

import androidx.annotation.StringRes
import com.liasse.mobile.core.utils.BookValidationError
import com.liasse.mobile.model.BookGenre

data class EditLibraryBookUIState(
    val isLoading: Boolean = false,
    val isLoadFailed: Boolean = false,
    val isSaving: Boolean = false,
    val bookItem: EditLibraryBookItem = EditLibraryBookItem(),
    val isEditing: Boolean = false,
    val validationErrors: Set<BookValidationError> = emptySet(),
    val isGenreSheetVisible: Boolean = false,
    val isCoverTooLarge: Boolean = false,
    @StringRes val error: Int? = null,
)

data class EditLibraryBookItem(
    val title: String = "",
    val author: String = "",
    val genre: BookGenre? = null,
    val rating: Float = 0f,
    val startedDate: Long? = null,
    val finishedDate: Long? = null,
    val totalPages: String = "",
    val summary: String = "",
    val note: String = "",
    val selectedCoverUri: String? = null,
    val bookCover: String? = null,
    val isFavorite: Boolean = false,
)
