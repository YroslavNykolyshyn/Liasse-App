package com.liasse.mobile.home.book_in_progress

import android.net.Uri
import com.liasse.mobile.model.BookGenre

sealed interface BookInProgressUIAction {
    data object OnBackClicked : BookInProgressUIAction

    data object OnScanIsbnClicked : BookInProgressUIAction

    data object OnDismissOfflineDialog : BookInProgressUIAction

    data class OnCoverSelected(
        val uri: Uri,
    ) : BookInProgressUIAction

    data object OnCoverTooLargeShown : BookInProgressUIAction

    data object OnSaveClicked : BookInProgressUIAction

    data class OnTitleChanged(
        val value: String,
    ) : BookInProgressUIAction

    data class OnAuthorChanged(
        val value: String,
    ) : BookInProgressUIAction

    data class OnPageChanged(
        val value: String,
    ) : BookInProgressUIAction

    data object OnShowGenreSheet : BookInProgressUIAction

    data object OnHideGenreSheet : BookInProgressUIAction

    data class OnGenreSelected(
        val value: BookGenre?,
    ) : BookInProgressUIAction

    data class OnAddCustomGenre(
        val value: String,
    ) : BookInProgressUIAction

    data class OnDeleteCustomGenre(
        val value: String,
    ) : BookInProgressUIAction

    data object OnRetry : BookInProgressUIAction

    data object OnErrorShown : BookInProgressUIAction
}
