package com.liasse.mobile.home

import androidx.annotation.StringRes
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.repository.session.ReadingSession

data class HomeUIState(
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val bookInProgress: BookData? = null,
    val booksToRead: List<BookData> = emptyList(),
    @StringRes val error: Int? = null,
    val isShelfPickerVisible: Boolean = false,
    val isStartingBook: Boolean = false,
    val activeSession: ReadingSession? = null,
    val isStartingSession: Boolean = false,
) {
    val isFinishEnable: Boolean
        get() = bookInProgress?.let {
            it.totalPages != null &&
                it.currentPage != null &&
                it.totalPages == it.currentPage
        } == true
}
