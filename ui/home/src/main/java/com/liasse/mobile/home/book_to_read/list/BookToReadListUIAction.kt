package com.liasse.mobile.home.book_to_read.list

import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.RecommendedBook

sealed interface BookToReadListUIAction {
    data object OnBackClicked : BookToReadListUIAction

    data object OnAddBookToRead : BookToReadListUIAction

    data object OnAddRecommendationBook : BookToReadListUIAction

    data class OnDeleteBookToRead(
        val book: BookData,
    ) : BookToReadListUIAction

    data class OnEditBookToRead(
        val id: String,
    ) : BookToReadListUIAction

    data object OnDismissRecommendations : BookToReadListUIAction

    data object OnSearchRecommendations : BookToReadListUIAction

    data class OnRecommendedBookPicked(
        val book: RecommendedBook,
    ) : BookToReadListUIAction

    data class OnGenreToggled(
        val genre: BookGenre,
    ) : BookToReadListUIAction

    data object OnAddCustomGenreClicked : BookToReadListUIAction

    data class OnCustomGenreInputChanged(
        val value: String,
    ) : BookToReadListUIAction

    data object OnConfirmCustomGenre : BookToReadListUIAction

    data object OnCancelCustomGenre : BookToReadListUIAction

    data object OnDismissOfflineDialog : BookToReadListUIAction

    data object OnRetry : BookToReadListUIAction

    data object OnErrorShown : BookToReadListUIAction
}
