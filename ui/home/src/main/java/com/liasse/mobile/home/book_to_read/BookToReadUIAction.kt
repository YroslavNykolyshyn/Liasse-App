package com.liasse.mobile.home.book_to_read

import android.net.Uri
import com.liasse.mobile.model.BookGenre

sealed interface BookToReadUIAction {
    data object OnBackClicked : BookToReadUIAction

    data object OnScanIsbnClicked : BookToReadUIAction

    data object OnDismissOfflineDialog : BookToReadUIAction

    data class OnCoverSelected(
        val uri: Uri,
    ) : BookToReadUIAction

    data object OnCoverTooLargeShown : BookToReadUIAction

    data object OnSaveClicked : BookToReadUIAction

    data class OnTitleChanged(
        val value: String,
    ) : BookToReadUIAction

    data class OnAuthorChanged(
        val value: String,
    ) : BookToReadUIAction

    data class OnPageChanged(
        val value: String,
    ) : BookToReadUIAction

    data object OnShowGenreSheet : BookToReadUIAction

    data object OnHideGenreSheet : BookToReadUIAction

    data class OnGenreSelected(
        val value: BookGenre?,
    ) : BookToReadUIAction

    data class OnAddCustomGenre(
        val value: String,
    ) : BookToReadUIAction

    data class OnDeleteCustomGenre(
        val value: String,
    ) : BookToReadUIAction

    data object OnRetry : BookToReadUIAction

    data object OnErrorShown : BookToReadUIAction
}
