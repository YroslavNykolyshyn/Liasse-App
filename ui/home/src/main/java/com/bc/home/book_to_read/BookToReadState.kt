package com.bc.home.book_to_read

import com.bc.core.utils.BookValidationError
import com.bc.model.BookGenre
import com.bc.model.ReadingStatus

data class BookToReadState(
    val bookToReadItem: BookToReadItem = BookToReadItem(),
    val isSaving: Boolean = false,
    val validationErrors: Set<BookValidationError> = emptySet(),
    val isGenreSheetVisible: Boolean = false,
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