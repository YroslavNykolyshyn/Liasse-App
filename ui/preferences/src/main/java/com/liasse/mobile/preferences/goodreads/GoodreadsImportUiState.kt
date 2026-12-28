package com.liasse.mobile.preferences.goodreads

import androidx.annotation.StringRes

sealed interface GoodreadsImportUiState {
    data object Hidden : GoodreadsImportUiState

    data object Instructions : GoodreadsImportUiState

    data object Importing : GoodreadsImportUiState

    data class Finished(
        val added: Int,
        val alreadyInLibrary: Int,
        val unreadable: Int,
    ) : GoodreadsImportUiState

    data class Failed(
        @StringRes val message: Int,
    ) : GoodreadsImportUiState
}
