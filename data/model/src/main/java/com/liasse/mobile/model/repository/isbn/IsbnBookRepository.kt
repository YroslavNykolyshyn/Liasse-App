package com.liasse.mobile.model.repository.isbn

import com.liasse.mobile.api.books.GoogleBooksApi
import com.liasse.mobile.api.books.GoogleBooksConfig
import com.liasse.mobile.api.library.OpenLibraryApi
import com.liasse.mobile.model.isbn.Isbn
import com.liasse.mobile.model.isbn.IsbnBook
import com.liasse.mobile.model.isbn.IsbnBookMatcher
import com.liasse.mobile.model.isbn.toIsbnBook
import com.liasse.mobile.sharedapp.logger.ILogger
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class IsbnBookRepository @Inject constructor(
    private val googleBooksApi: GoogleBooksApi,
    private val googleBooksConfig: GoogleBooksConfig,
    private val openLibraryApi: OpenLibraryApi,
    private val logger: ILogger,
) : IIsbnBookRepository {

    override suspend fun findByIsbn(isbn: Isbn): Result<List<IsbnBook>> {
        logger.i(TAG, "START ISBN lookup")

        val google = if (googleBooksConfig.isConfigured) {
            fetch { searchGoogleBooks(isbn) }
                .onFailure { logger.w(TAG, "Google Books lookup failed", it) }
        } else {
            logger.i(TAG, "Google Books API key missing, using Open Library")
            Result.failure(IllegalStateException("Google Books API key missing"))
        }
        val googleMatches = google.getOrNull()?.let { IsbnBookMatcher.match(isbn, it) }.orEmpty()
        if (googleMatches.isNotEmpty()) {
            logger.i(TAG, "END ISBN lookup: ${googleMatches.size} Google Books results")
            return Result.success(googleMatches)
        }

        val openLibrary = fetch { searchOpenLibrary(isbn) }
            .onFailure { logger.w(TAG, "Open Library lookup failed", it) }
        val openLibraryMatches = openLibrary.getOrNull()?.let { IsbnBookMatcher.match(isbn, it) }

        return when {
            openLibraryMatches != null -> {
                logger.i(TAG, "END ISBN lookup: ${openLibraryMatches.size} Open Library results")
                Result.success(openLibraryMatches)
            }
            google.isSuccess -> {
                logger.i(TAG, "END ISBN lookup: no results")
                Result.success(emptyList())
            }
            else -> {
                logger.e(TAG, "END ISBN lookup: both sources failed")
                Result.failure(openLibrary.exceptionOrNull() ?: IllegalStateException("ISBN lookup failed"))
            }
        }
    }

    private suspend fun searchGoogleBooks(isbn: Isbn): List<IsbnBook> =
        googleBooksApi.searchVolumes(query = "isbn:${isbn.isbn13}", apiKey = googleBooksConfig.apiKey)
            .items.orEmpty()
            .mapNotNull { it.toIsbnBook() }

    private suspend fun searchOpenLibrary(isbn: Isbn): List<IsbnBook> {
        val bibKeys = listOfNotNull(isbn.isbn13, isbn.isbn10).joinToString(",") { "ISBN:$it" }
        return openLibraryApi.getEditionsByBibKeys(bibKeys)
            .mapNotNull { (key, edition) -> edition.toIsbnBook(fallbackId = key) }
    }

    private inline fun <T> fetch(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    companion object {
        private const val TAG = "IsbnBookRepository"
    }
}
