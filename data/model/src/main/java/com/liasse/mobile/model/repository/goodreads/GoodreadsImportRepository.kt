package com.liasse.mobile.model.repository.goodreads

import android.content.Context
import android.net.Uri
import com.liasse.mobile.database.BookDao
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.goodreads.GoodreadsBook
import com.liasse.mobile.model.goodreads.GoodreadsExport
import com.liasse.mobile.model.goodreads.GoodreadsParser
import com.liasse.mobile.model.goodreads.GoodreadsShelf
import com.liasse.mobile.model.goodreads.editionKey
import com.liasse.mobile.model.goodreads.toBookData
import com.liasse.mobile.model.goodreads.usablePages
import com.liasse.mobile.model.time.ITimeSource
import com.liasse.mobile.model.toEntity
import com.liasse.mobile.sharedapp.logger.ILogger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

class GoodreadsImportRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: BookDao,
    private val time: ITimeSource,
    private val logger: ILogger,
) : IGoodreadsImportRepository {
    override suspend fun importBooks(uri: Uri): GoodreadsImportResult = withContext(Dispatchers.IO) {
        logger.i(TAG, "START Goodreads import")
        val export = readExport(uri)
        if (export == null) {
            logger.w(TAG, "END Goodreads import: not a Goodreads export")
            return@withContext GoodreadsImportResult.NotGoodreadsExport
        }

        val newBooks = findNewBooks(export.books)
        dao.importBooks(newBooks.map { it.toEntity() }, time.nowMillis())

        val result = GoodreadsImportResult.Imported(
            added = newBooks.size,
            alreadyInLibrary = export.books.size - newBooks.size,
            unreadable = export.unreadableRows,
        )
        logger.i(
            TAG,
            "END Goodreads import: added=${result.added} " +
                "existing=${result.alreadyInLibrary} unreadable=${result.unreadable}",
        )
        result
    }

    private fun readExport(uri: Uri): GoodreadsExport? {
        val input = requireNotNull(context.contentResolver.openInputStream(uri)) { "Unable to open the selected file" }
        return input.bufferedReader().use(GoodreadsParser::parse)
    }

    private suspend fun findNewBooks(books: List<GoodreadsBook>): List<BookData> {
        val library = dao.getLibraryBooks()
        val knownIds = library.map { it.id }.toMutableSet()
        val knownKeys = library.map { editionKey(it.title, it.author) }.toMutableSet()
        val currentBook = findCurrentBook(books)
        val zone = time.zone()

        return books
            .sortedBy { it.shelf }
            .map { it.toBookData(status = it.statusWith(currentBook), zone = zone) }
            .filter { knownIds.add(it.id) && knownKeys.add(editionKey(it.title, it.author)) }
    }

    private suspend fun findCurrentBook(books: List<GoodreadsBook>): GoodreadsBook? {
        if (dao.observeBookCount(ReadingStatus.READING.value).first() > 0) return null
        return books
            .filter { it.shelf == GoodreadsShelf.CURRENTLY_READING && it.usablePages != null }
            .maxByOrNull { it.dateAdded?.toEpochDay() ?: Long.MIN_VALUE }
    }

    private fun GoodreadsBook.statusWith(currentBook: GoodreadsBook?): ReadingStatus = when (shelf) {
        GoodreadsShelf.READ -> ReadingStatus.ALREADY_READ
        GoodreadsShelf.CURRENTLY_READING -> if (this == currentBook) ReadingStatus.READING else ReadingStatus.TO_READ
        GoodreadsShelf.TO_READ -> ReadingStatus.TO_READ
    }

    private companion object {
        const val TAG = "GoodreadsImportRepository"
    }
}
