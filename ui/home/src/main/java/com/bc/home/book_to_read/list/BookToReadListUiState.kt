package com.bc.home.book_to_read.list

import com.bc.model.BookData
import com.bc.model.BookGenre
import com.bc.model.RecommendedBook

data class BookToReadListUiState(
    val books: List<BookData> = emptyList(),
    val recommendation: RecommendationUIState = RecommendationUIState(),
    val isOnline: Boolean = true,
    val isOfflineDialogVisible: Boolean = false,
    )

data class RecommendationUIState(
    val isVisible: Boolean = false,
    val selectedGenres: List<BookGenre> = emptyList(),
    val isAddingCustomGenre: Boolean = false,
    val customGenreInput: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val books: List<RecommendedBook> = emptyList(),
    val hasSearched: Boolean = false,
    val error: String? = null,
)