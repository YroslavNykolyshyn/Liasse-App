package com.liasse.mobile.home.book_in_progress.finish

import com.liasse.mobile.model.BookGenre

sealed interface FinishBookUIAction {
    data class OnRatingChanged(
        val rating: Float,
    ) : FinishBookUIAction

    data class OnSummaryChanged(
        val summary: String,
    ) : FinishBookUIAction

    data class OnNoteChanged(
        val note: String,
    ) : FinishBookUIAction

    data object OnConfirm : FinishBookUIAction

    data object OnBackPressed : FinishBookUIAction

    data object OnShowGenreSheet : FinishBookUIAction

    data object OnHideGenreSheet : FinishBookUIAction

    data class OnGenreChanged(
        val genre: BookGenre?,
    ) : FinishBookUIAction

    data class OnCustomGenreAdded(
        val name: String,
    ) : FinishBookUIAction

    data class OnDeleteCustomGenre(
        val value: String,
    ) : FinishBookUIAction

    data class OnTotalPagesChanged(
        val value: String,
    ) : FinishBookUIAction

    data object OnRetry : FinishBookUIAction

    data object OnErrorShown : FinishBookUIAction
}
