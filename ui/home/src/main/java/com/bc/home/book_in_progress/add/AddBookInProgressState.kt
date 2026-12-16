package com.bc.home.book_in_progress.add

import com.bc.core.utils.BookValidationError
import com.bc.model.BookGenre
import com.bc.model.ReadingStatus

data class BookInProgressState(
    val bookInProgressItem: BookInProgressItem = BookInProgressItem(),
    val isSaving: Boolean = false,
    val validationErrors: Set<BookValidationError> = emptySet(),
    val isGenreSheetVisible: Boolean = false,
    )

data class BookInProgressItem(
    val coverPath: String? = "",
    val name: String = "",
    val author: String = "",
    val currentPage: Int = 0,
    val totalPages: String = "",
    val bookStatus: ReadingStatus = ReadingStatus.READING,
    val selectedCoverUri: String? = null,
    val genre: BookGenre? = null,
)