package com.liasse.mobile.preferences.goodreads

import android.net.Uri

sealed interface GoodreadsImportUIAction {
    data object OnOpen : GoodreadsImportUIAction

    data class OnFilePicked(
        val uri: Uri,
    ) : GoodreadsImportUIAction

    data object OnDismiss : GoodreadsImportUIAction
}
