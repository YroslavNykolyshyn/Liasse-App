package com.liasse.mobile.model.repository

import android.net.Uri
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.ReadingStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface IBookRepository {
    fun observeBooks(status: ReadingStatus): Flow<List<BookData>>

    suspend fun observeBooksCount(status: ReadingStatus): Flow<Int>

    fun observeHasBooks(): Flow<Boolean>

    suspend fun getBookById(id: String): BookData?

    suspend fun isCoverTooLarge(uri: Uri): Boolean

    suspend fun saveBook(
        book: BookData,
        selectedCoverUri: Uri?,
    )

    suspend fun deleteBook(book: BookData)

    suspend fun deleteBookById(bookId: String)

    suspend fun updateCurrentPage(
        bookId: String,
        page: Long,
    )

    suspend fun finishBook(book: BookData)

    suspend fun toggleFavorite(bookId: String)

    suspend fun addRecommendedBook(
        book: BookData,
        remoteCoverUrl: String?,
    )

    suspend fun startReading(bookId: String)

    suspend fun moveToShelf(bookId: String)

    // Genre
    val genres: StateFlow<List<BookGenre>>

    suspend fun addCustomGenre(name: String): BookGenre

    suspend fun seedPredefinedGenres()

    suspend fun deleteGenreById(genreId: String)
}
