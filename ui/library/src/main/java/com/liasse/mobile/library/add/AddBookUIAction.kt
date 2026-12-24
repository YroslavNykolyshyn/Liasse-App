package com.liasse.mobile.library.add

import android.net.Uri
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.ReadingStatus

sealed interface AddBookUIAction {
    data object OnBackClicked : AddBookUIAction

    data object OnScanIsbnClicked : AddBookUIAction

    data object OnDismissOfflineDialog : AddBookUIAction

    data class OnCoverSelected(
        val uri: Uri,
    ) : AddBookUIAction

    data object OnCoverTooLargeShown : AddBookUIAction

    data object OnSaveClicked : AddBookUIAction

    data class OnTitleChanged(
        val value: String,
    ) : AddBookUIAction

    data class OnAuthorChanged(
        val value: String,
    ) : AddBookUIAction

    data class OnStatusChanged(
        val value: ReadingStatus,
    ) : AddBookUIAction

    data class OnRatingChanged(
        val value: Float,
    ) : AddBookUIAction

    data class OnStartedDateChanged(
        val value: Long?,
    ) : AddBookUIAction

    data class OnFinishedDateChanged(
        val value: Long?,
    ) : AddBookUIAction

    data class OnTotalPagesChanged(
        val value: String,
    ) : AddBookUIAction

    data class OnSummaryChanged(
        val value: String,
    ) : AddBookUIAction

    data class OnNoteChanged(
        val value: String,
    ) : AddBookUIAction

    data object OnShowGenreSheet : AddBookUIAction

    data object OnHideGenreSheet : AddBookUIAction

    data class OnGenreChanged(
        val genre: BookGenre?,
    ) : AddBookUIAction

    data class OnCustomGenreAdded(
        val name: String,
    ) : AddBookUIAction

    data class OnDeleteCustomGenre(
        val value: String,
    ) : AddBookUIAction

    data object OnErrorShown : AddBookUIAction
}
