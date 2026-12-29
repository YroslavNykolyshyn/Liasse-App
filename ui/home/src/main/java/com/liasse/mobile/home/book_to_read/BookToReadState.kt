package com.liasse.mobile.home.book_to_read

import androidx.annotation.StringRes
import com.liasse.mobile.core.utils.BookValidationError
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.ReadingStatus

data class BookToReadState(
    val bookToReadItem: BookToReadItem = BookToReadItem(),
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadFailed: Boolean = false,
    val isSaving: Boolean = false,
    val validationErrors: Set<BookValidationError> = emptySet(),
    val isGenreSheetVisible: Boolean = false,
    val isCoverTooLarge: Boolean = false,
    val isOfflineDialogVisible: Boolean = false,
    @StringRes val error: Int? = null,
)

data class BookToReadItem(
    val coverPath: String? = "",
    val name: String = "",
    val author: String = "",
    val totalPages: String = "",
    val bookStatus: ReadingStatus = ReadingStatus.TO_READ,
    val selectedCoverUri: String? = null,
    val genre: BookGenre? = null,
)
