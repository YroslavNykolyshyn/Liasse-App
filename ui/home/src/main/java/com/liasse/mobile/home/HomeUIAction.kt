package com.liasse.mobile.home

import com.liasse.mobile.model.BookData

sealed interface HomeUIAction {
    data object OnAddBookInProgress : HomeUIAction

    data class OnFinishBookInProgress(
        val id: String,
    ) : HomeUIAction

    data class OnEditBookInProgress(
        val id: String,
    ) : HomeUIAction

    data class OnCurrentPageChanged(
        val value: Long,
    ) : HomeUIAction

    data object OnAddBookToRead : HomeUIAction

    data object OnViewAllBooks : HomeUIAction

    data class OnEditBookToRead(
        val id: String,
    ) : HomeUIAction

    data class OnDeleteBookToRead(
        val book: BookData,
    ) : HomeUIAction

    data object OnPickFromShelf : HomeUIAction

    data object OnDismissShelfPicker : HomeUIAction

    data class OnStartBookFromShelf(
        val bookId: String,
    ) : HomeUIAction

    data class OnMoveToShelf(
        val book: BookData,
    ) : HomeUIAction

    data class OnStartSession(
        val id: String,
    ) : HomeUIAction

    data object OnEndSession : HomeUIAction

    data object OnRetry : HomeUIAction

    data object OnErrorShown : HomeUIAction
}
