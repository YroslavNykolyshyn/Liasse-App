package com.liasse.mobile.model.repository.isbn

import com.liasse.mobile.api.books.GoogleBooksApi
import com.liasse.mobile.api.books.GoogleBooksConfig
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
    private val logger: ILogger,
) : IIsbnBookRepository {

    override suspend fun findByIsbn(isbn: Isbn): Result<List<IsbnBook>> {
        logger.i(TAG, "START ISBN lookup")
        return try {
            val matches = IsbnBookMatcher.match(isbn, searchGoogleBooks(isbn))
            logger.i(TAG, "END ISBN lookup: ${matches.size} results")
            Result.success(matches)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.e(TAG, "END ISBN lookup: Google Books lookup failed", e)
            Result.failure(e)
        }
    }

    private suspend fun searchGoogleBooks(isbn: Isbn): List<IsbnBook> =
        googleBooksApi.searchVolumes(query = "isbn:${isbn.isbn13}", apiKey = googleBooksConfig.apiKey)
            .items.orEmpty()
            .mapNotNull { it.toIsbnBook() }

    companion object {
        private const val TAG = "IsbnBookRepository"
    }
}
