package com.liasse.mobile.model.repository

import android.net.Uri
import android.util.Log
import com.liasse.mobile.api.utils.CoverDownloader
import com.liasse.mobile.database.BookDao
import com.liasse.mobile.database.genre.BookGenreDao
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.BookGenres
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.di.ApplicationScope
import com.liasse.mobile.model.image.BookCoverStorage
import com.liasse.mobile.model.toDomain
import com.liasse.mobile.model.toEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.io.File
import java.time.Clock
import java.util.UUID
import javax.inject.Inject

class BookRepository @Inject constructor(
    private val dao: BookDao,
    private val bookGenreDao: BookGenreDao,
    private val coverStorage: BookCoverStorage,
    private val coverDownloader: CoverDownloader,
    private val clock: Clock,
    @ApplicationScope appScope: CoroutineScope,
) : IBookRepository {
    override fun observeBooks(status: ReadingStatus): Flow<List<BookData>> = dao.observeBooksByStatus(status.value)
        .map { entities ->
            entities.map { it.toDomain(coverStorage::absolutePath) }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    override suspend fun observeBooksCount(status: ReadingStatus): Flow<Int> = dao.observeBookCount(status.value)

    override fun observeHasBooks(): Flow<Boolean> = dao.observeHasBooks()

    override suspend fun getBookById(id: String): BookData? = dao.getBookById(id)?.toDomain(coverStorage::absolutePath)

    override suspend fun isCoverTooLarge(uri: Uri): Boolean = coverStorage.isTooLarge(uri)

    override suspend fun saveBook(
        book: BookData,
        selectedCoverUri: Uri?,
    ) {
        val oldCoverPath = book.coverPath

        val savedCoverPath = selectedCoverUri?.let {
            coverStorage.save(it)
        }

        try {
            val bookToSave = book.copy(
                coverPath = savedCoverPath ?: oldCoverPath,
            )

            dao.insertBookEnsuringGenre(
                book = bookToSave.toEntity(),
                genre = bookToSave.genre?.toEntity(),
                now = now(),
                keepCover = savedCoverPath == null,
            )

            if (savedCoverPath != null && oldCoverPath != null) {
                runCatching {
                    coverStorage.delete(oldCoverPath)
                }.onFailure { cleanupError ->
                    Log.e(
                        TAG,
                        "Failed to delete old book cover",
                        cleanupError,
                    )
                }
            }
        } catch (e: Exception) {
            savedCoverPath?.let { path ->
                runCatching {
                    coverStorage.delete(path)
                }.onFailure { cleanupError ->
                    Log.e(
                        TAG,
                        "Failed to clean up new cover after save failure",
                        cleanupError,
                    )
                }
            }

            throw e
        }
    }

    override suspend fun deleteBook(book: BookData) = deleteBookById(book.id)

    override suspend fun deleteBookById(bookId: String) {
        val coverPath = dao.getCoverPath(bookId)

        dao.deleteBook(bookId, now())

        coverPath?.let { path ->
            runCatching { coverStorage.delete(path) }
                .onFailure { Log.e(TAG, "Failed to delete cover for book $bookId", it) }
        }
    }

    override suspend fun updateCurrentPage(
        bookId: String,
        page: Long,
    ) {
        dao.setCurrentPageClamped(bookId, page, now())
    }

    override suspend fun finishBook(book: BookData) {
        dao.finishBook(book.toEntity(), now())
    }

    override suspend fun toggleFavorite(bookId: String) {
        dao.toggleFavorite(bookId, now())
    }

    private val genreOrder = BookGenres.ordered.withIndex().associate { it.value to it.index }

    override val genres: StateFlow<List<BookGenre>> = bookGenreDao.observeGenres()
        .map { entities ->
            val (predefined, custom) = entities.map { it.toDomain() }.partition { !it.isCustom }
            predefined.sortedBy { genreOrder[it.id] } + custom.sortedBy { it.name.lowercase() }
        }
        .distinctUntilChanged()
        .stateIn(appScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    override suspend fun addCustomGenre(name: String): BookGenre {
        val normalizedName = name.trim()

        require(normalizedName.isNotBlank())

        val genre = BookGenre(
            id = UUID.randomUUID().toString(),
            name = normalizedName,
            isCustom = true,
        )

        return dao.addCustomGenre(genre.toEntity(), now()).toDomain()
    }

    override suspend fun seedPredefinedGenres() {
        // Same three genres as before, now with their real names. Rows written by older
        // versions (name = id, flagged custom) are repaired too.
        dao.syncBuiltInGenres(
            catalog = BookGenres.predefined.map { it.toEntity() },
            seedIds = BookGenres.ordered.toSet(),
            now = now(),
        )
    }

    override suspend fun deleteGenreById(genreId: String) {
        dao.deleteGenre(genreId, now())
    }

    override suspend fun addRecommendedBook(
        book: BookData,
        remoteCoverUrl: String?,
    ) {
        val tempCoverUri = remoteCoverUrl?.let { coverDownloader.download(it) }
        try {
            // If the download failed, tempCoverUri is null and the book is saved without a cover.
            saveBook(book, tempCoverUri)
        } finally {
            tempCoverUri?.path?.let { runCatching { File(it).delete() } }
        }
    }

    override suspend fun startReading(bookId: String) {
        dao.markAsReading(
            id = bookId,
            status = ReadingStatus.READING.value,
            now = now(),
        )
    }

    override suspend fun moveToShelf(bookId: String) {
        dao.moveToShelf(
            id = bookId,
            status = ReadingStatus.TO_READ.value,
            now = now(),
        )
    }

    private fun now() = clock.millis()

    companion object {
        private const val TAG = "BookRepository"
    }
}
