package com.liasse.mobile.sync

import androidx.room.withTransaction
import com.liasse.mobile.api.cloud.sync.RemoteBook
import com.liasse.mobile.api.cloud.sync.RemoteGenre
import com.liasse.mobile.api.cloud.sync.RemoteReadingSession
import com.liasse.mobile.api.cloud.sync.RemoteSyncDataSource
import com.liasse.mobile.api.cloud.sync.SyncCursor
import com.liasse.mobile.database.BookDatabase
import com.liasse.mobile.database.sync.SyncDao
import com.liasse.mobile.database.sync.SyncMetaEntity
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime

internal class SyncPuller(
    private val db: BookDatabase,
    private val syncDao: SyncDao,
    private val remote: RemoteSyncDataSource,
    private val covers: SyncCovers,
    private val applier: RemoteRowApplier,
    private val log: SyncLogger,
) {
    var pageSize = PAGE_SIZE

    suspend fun pull() {
        val coversToDelete = mutableListOf<String>()

        pullTable("genres", GENRES_CURSOR, remote::genresChangedSince, RemoteGenre::updatedAt, RemoteGenre::id) {
            applier.applyGenre(it)
        }
        pullTable(
            name = "books",
            cursorKey = BOOKS_CURSOR,
            fetch = remote::booksChangedSince,
            updatedAt = RemoteBook::updatedAt,
            id = RemoteBook::id,
            beforeApply = ::fetchMissingGenres,
        ) {
            applier.applyBook(it)?.let(coversToDelete::add)
        }
        pullTable(
            name = "sessions",
            cursorKey = SESSIONS_CURSOR,
            fetch = remote::sessionsChangedSince,
            updatedAt = RemoteReadingSession::updatedAt,
            id = RemoteReadingSession::id,
            beforeApply = ::fetchMissingBooks,
        ) {
            applier.applySession(it)
        }

        covers.deleteLocal(coversToDelete)
    }

    private suspend fun <T> pullTable(
        name: String,
        cursorKey: String,
        fetch: suspend (SyncCursor?, Int) -> List<T>,
        updatedAt: (T) -> String?,
        id: (T) -> String,
        beforeApply: suspend (List<T>) -> Unit = {},
        apply: suspend (T) -> Unit,
    ) {
        val saved = syncDao.getMeta(cursorKey)?.let(Instant::parse)
        var newest = saved
        var cursor = saved?.let { SyncCursor(it.minus(PULL_OVERLAP).toString()) }
        var total = 0
        log.start(SyncFlow.Refresh, "$name since=${saved ?: "beginning"}")

        while (true) {
            val page = fetch(cursor, pageSize)
            if (page.isEmpty()) break
            total += page.size

            val last = page.last()
            val lastUpdatedAt = requireNotNull(updatedAt(last)).toInstant()
            val pageNewest = newest?.takeIf { it > lastUpdatedAt } ?: lastUpdatedAt
            newest = pageNewest

            beforeApply(page)
            db.withTransaction {
                page.forEach { apply(it) }
                syncDao.putMeta(SyncMetaEntity(cursorKey, pageNewest.toString()))
            }

            if (page.size < pageSize) break
            cursor = SyncCursor(lastUpdatedAt.toString(), id(last))
        }
        log.end(SyncFlow.Refresh, "$name received=$total")
    }

    private suspend fun fetchMissingGenres(books: List<RemoteBook>) {
        val missing = books.filter { it.deletedAt == null }
            .mapNotNull { it.genreId }
            .distinct()
            .filter { syncDao.getGenre(it) == null }
        if (missing.isEmpty()) return
        log.item(SyncFlow.Refresh, "fetching ${missing.size} genres that books refer to")
        val genres = missing.chunked(FETCH_BATCH_SIZE).flatMap { remote.genresByIds(it) }
        db.withTransaction { genres.forEach { applier.applyGenre(it) } }
    }

    private suspend fun fetchMissingBooks(sessions: List<RemoteReadingSession>) {
        val missing = sessions.filter { it.deletedAt == null }
            .map { it.bookId }
            .distinct()
            .filter { syncDao.getBook(it) == null }
        if (missing.isEmpty()) return
        log.item(SyncFlow.Refresh, "fetching ${missing.size} books that sessions refer to")
        val books = missing.chunked(FETCH_BATCH_SIZE).flatMap { remote.booksByIds(it) }
        fetchMissingGenres(books)
        val coversToDelete = mutableListOf<String>()
        db.withTransaction { books.forEach { applier.applyBook(it)?.let(coversToDelete::add) } }
        covers.deleteLocal(coversToDelete)
    }

    private fun String.toInstant(): Instant = OffsetDateTime.parse(this).toInstant()

    private companion object {
        const val PAGE_SIZE = 500
        val PULL_OVERLAP: Duration = Duration.ofMinutes(2)
        const val GENRES_CURSOR = "pull_cursor_genres"
        const val BOOKS_CURSOR = "pull_cursor_books"
        const val SESSIONS_CURSOR = "pull_cursor_reading_sessions"
    }
}

internal const val FETCH_BATCH_SIZE = 100
