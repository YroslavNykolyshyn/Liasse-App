package com.liasse.mobile.home.book_to_read.list

import androidx.annotation.StringRes
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.RecommendedBook

data class BookToReadListUiState(
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val books: List<BookData> = emptyList(),
    val recommendation: RecommendationUIState = RecommendationUIState(),
    val isOnline: Boolean = true,
    val isOfflineDialogVisible: Boolean = false,
    @StringRes val error: Int? = null,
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
    @StringRes val error: Int? = null,
)
