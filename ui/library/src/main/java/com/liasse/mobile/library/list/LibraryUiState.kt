package com.liasse.mobile.library.list

import androidx.annotation.StringRes
import com.liasse.mobile.model.BookGenre

data class LibraryUiState(
    val books: List<LibraryBookUiModel> = emptyList(),
    val isLibraryEmpty: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val searchQuery: String = "",
    @StringRes val error: Int? = null,
)

data class LibraryBookUiModel(
    val id: String,
    val title: String,
    val author: String,
    val genre: BookGenre?,
    val rating: Float?,
    val coverPath: String?,
    val bookSummary: String,
    val bookOptionalSummary: String,
    val isFavorite: Boolean = false,
)
