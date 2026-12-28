package com.liasse.mobile.model.repository.goodreads

import android.net.Uri

interface IGoodreadsImportRepository {
    suspend fun importBooks(uri: Uri): GoodreadsImportResult
}

sealed interface GoodreadsImportResult {
    data class Imported(
        val added: Int,
        val alreadyInLibrary: Int,
        val unreadable: Int,
    ) : GoodreadsImportResult

    data object NotGoodreadsExport : GoodreadsImportResult
}
