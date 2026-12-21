package com.liasse.mobile.sync

import androidx.room.withTransaction
import com.liasse.mobile.api.cloud.sync.RemoteBook
import com.liasse.mobile.api.cloud.sync.RemoteGenre
import com.liasse.mobile.api.cloud.sync.RemoteNotAllowedException
import com.liasse.mobile.api.cloud.sync.RemoteReadingSession
import com.liasse.mobile.api.cloud.sync.RemoteRejectedException
import com.liasse.mobile.api.cloud.sync.RemoteSyncDataSource
import com.liasse.mobile.api.cloud.sync.SyncCursor
import com.liasse.mobile.database.BookDatabase
import com.liasse.mobile.database.BookEntity
import com.liasse.mobile.database.genre.BookGenreEntity
import com.liasse.mobile.database.session.ReadingSessionEntity
import com.liasse.mobile.database.sync.SyncDao
import com.liasse.mobile.database.sync.SyncMetaEntity
import com.liasse.mobile.model.BookGenres
import com.liasse.mobile.model.image.BookCoverStorage
import com.liasse.mobile.model.toEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SyncResult {
    data object NotSignedIn : SyncResult
    data object OtherAccountData : SyncResult
    data object NotAllowed : SyncResult
    data class Synced(val rejectedRows: Int) : SyncResult
}

@Singleton
class SyncEngine @Inject constructor(
    private val db: BookDatabase,
    private val syncDao: SyncDao,
    private val remote: RemoteSyncDataSource,
    private val coverStorage: BookCoverStorage,
    private val clock: Clock,
    private val log: SyncLogger,
) {
    private val mutex = Mutex()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _otherAccountData = MutableStateFlow(false)
    val otherAccountData: StateFlow<Boolean> = _otherAccountData.asStateFlow()

    internal var pageSize = PAGE_SIZE

    suspend fun sync(): SyncResult = mutex.withLock {
        val userId = remote.userId
        if (!remote.isAvailable || userId == null) {
            log.info(SyncFlow.Upload, "SKIP not signed in")
            return SyncResult.NotSignedIn
        }

        val owner = syncDao.getMeta(SyncMetaKeys.OWNER)
        if (owner != null && owner != userId) {
            _otherAccountData.value = true
            log.warn(SyncFlow.Upload, "SKIP this device holds another account's data")
            return SyncResult.OtherAccountData
        }
        _otherAccountData.value = false
        if (owner == null) syncDao.putMeta(SyncMetaEntity(SyncMetaKeys.OWNER, userId))

        _isSyncing.value = true
        try {
            log.start(SyncFlow.Upload, "pending=${syncDao.dirtyCount()}")
            val rejected = push(userId)
            log.end(SyncFlow.Upload, "rejected=$rejected")

            log.start(SyncFlow.Refresh, "all tables")
            pull()
            downloadCovers()
            log.end(SyncFlow.Refresh, "all tables")
            syncDao.putMeta(SyncMetaEntity(SyncMetaKeys.LAST_SYNCED_AT, clock.millis().toString()))
            SyncResult.Synced(rejected)
        } catch (e: RemoteNotAllowedException) {
            log.warn(SyncFlow.Upload, "STOP the server does not allow this account to sync", e)
            SyncResult.NotAllowed
        } finally {
            _isSyncing.value = false
        }
    }

    suspend fun unsyncedChanges(): Int = syncDao.dirtyCount()

    suspend fun clearLocalData() = mutex.withLock {
        withContext(Dispatchers.IO) { db.clearAllTables() }
        coverStorage.deleteAll()
        db.bookDao().syncBuiltInGenres(
            catalog = BookGenres.predefined.map { it.toEntity() },
            seedIds = BookGenres.ordered.toSet(),
            now = clock.millis(),
        )
        _otherAccountData.value = false
    }

    private suspend fun push(userId: String): Int {
        val coversToDelete = mutableListOf<String>()
        uploadCovers(userId)
        val deletedBooks = syncDao.dirtyBooks().filter { it.deletedAt != null && it.coverObjectPath != null }
        val now = clock.millis()
        val rejected = pushTable(
            name = "genres",
            rows = syncDao.genresToPush(now),
            id = BookGenreEntity::id,
            upload = { rows -> remote.upsertGenres(rows.map { it.toRemote() }) },
            markClean = { syncDao.markGenreClean(it.id, it.updatedAt) },
            markRejected = { row, e ->
                val attempt = nextAttempt(row.syncAttempts, row.rejectedVersion, row.updatedAt)
                syncDao.markGenreRejected(row.id, row.updatedAt, attempt, e.code, retryAt(attempt))
            },
            fetchNewer = remote::genresByIds,
            applyNewer = ::applyGenre,
            resolve = ::resolveRejectedGenre,
        ) + pushTable(
            name = "books",
            rows = syncDao.booksToPush(now),
            id = BookEntity::id,
            upload = { rows -> remote.upsertBooks(rows.map { it.toRemote() }) },
            markClean = { syncDao.markBookClean(it.id, it.updatedAt) },
            markRejected = { row, e ->
                val attempt = nextAttempt(row.syncAttempts, row.rejectedVersion, row.updatedAt)
                syncDao.markBookRejected(row.id, row.updatedAt, attempt, e.code, retryAt(attempt))
            },
            fetchNewer = remote::booksByIds,
            applyNewer = { applyBook(it)?.let(coversToDelete::add) },
            resolve = { _, _ -> false },
        ) + pushTable(
            name = "sessions",
            rows = syncDao.sessionsToPush(now),
            id = ReadingSessionEntity::id,
            upload = { rows -> remote.upsertSessions(rows.map { it.toRemote() }) },
            markClean = { syncDao.markSessionClean(it.id, it.updatedAt) },
            markRejected = { row, e ->
                val attempt = nextAttempt(row.syncAttempts, row.rejectedVersion, row.updatedAt)
                syncDao.markSessionRejected(row.id, row.updatedAt, attempt, e.code, retryAt(attempt))
            },
            fetchNewer = remote::sessionsByIds,
            applyNewer = ::applySession,
            resolve = ::resolveRejectedSession,
        )
        syncDao.purgeSyncedTombstones()
        deleteLocalCovers(coversToDelete)
        deletedBooks.filter { syncDao.getBook(it.id) == null }.forEach { book ->
            deleteRemoteCovers(listOfNotNull(book.coverObjectPath))
            removeStaleCovers(userId, book.id, keep = null)
        }
        return rejected
    }

    private suspend fun uploadCovers(userId: String) {
        for (book in syncDao.booksWithCoverToUpload()) {
            val coverPath = book.coverPath ?: continue
            val bytes = coverStorage.read(coverPath) ?: continue
            log.start(SyncFlow.Upload, "cover for book ${book.id} (${bytes.size} bytes)")
            val objectPath = "$userId/${book.id}/${UUID.randomUUID()}.jpg"
            try {
                remote.uploadCover(objectPath, bytes)
            } catch (e: RemoteRejectedException) {
                log.warn(SyncFlow.Upload, "cover for book ${book.id} rejected, keeping the book without it", e)
                continue
            }
            if (syncDao.setCoverObjectPath(book.id, coverPath, objectPath) == 0) {
                log.info(SyncFlow.Upload, "cover for book ${book.id} changed meanwhile, removing the upload")
                deleteRemoteCovers(listOf(objectPath))
            } else {
                removeStaleCovers(userId, book.id, keep = objectPath)
            }
            log.end(SyncFlow.Upload, "cover for book ${book.id}")
        }
    }

    private suspend fun downloadCovers() {
        for (book in syncDao.booksWithCoverToDownload(MAX_COVER_DOWNLOAD_FAILURES)) {
            val objectPath = book.coverObjectPath ?: continue
            log.start(SyncFlow.Refresh, "cover for book ${book.id}")
            val localPath = try {
                coverStorage.saveBytes(remote.downloadCover(objectPath))
            } catch (e: CancellationException) {
                throw e
            } catch (e: RemoteRejectedException) {
                syncDao.markCoverDownloadFailed(book.id, objectPath)
                val failures = book.coverDownloadFailures + 1
                val next = if (failures < MAX_COVER_DOWNLOAD_FAILURES) "will retry on the next sync" else "giving up"
                log.warn(SyncFlow.Refresh, "cover for book ${book.id} refused ($failures times), $next", e)
                continue
            } catch (e: Exception) {
                log.warn(SyncFlow.Refresh, "cover for book ${book.id} failed, will retry on the next sync", e)
                continue
            }
            if (syncDao.setCoverPath(book.id, objectPath, localPath) == 0) {
                deleteLocalCovers(listOf(localPath))
            }
            log.end(SyncFlow.Refresh, "cover for book ${book.id}")
        }
    }

    private suspend fun removeStaleCovers(userId: String, bookId: String, keep: String?) {
        try {
            val covers = remote.listCovers("$userId/$bookId")
            val stale = if (keep == null) {
                covers.map { it.objectPath }
            } else {
                val keptAt = covers.firstOrNull { it.objectPath == keep }?.createdAt ?: return
                covers.filter { cover -> cover.objectPath != keep && cover.createdAt?.let { it < keptAt } == true }
                    .map { it.objectPath }
            }
            if (stale.isNotEmpty()) log.info(SyncFlow.Upload, "removing ${stale.size} old covers of book $bookId")
            deleteRemoteCovers(stale)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn(SyncFlow.Upload, "failed to list the covers of book $bookId", e)
        }
    }

    private suspend fun deleteRemoteCovers(objectPaths: List<String>) {
        if (objectPaths.isEmpty()) return
        try {
            remote.deleteCovers(objectPaths)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn(SyncFlow.Upload, "failed to delete ${objectPaths.size} remote covers", e)
        }
    }

    private suspend fun <T, R> pushTable(
        name: String,
        rows: List<T>,
        id: (T) -> String,
        upload: suspend (List<T>) -> Set<String>,
        markClean: suspend (T) -> Unit,
        markRejected: suspend (T, RemoteRejectedException) -> Unit,
        fetchNewer: suspend (List<String>) -> List<R>,
        applyNewer: suspend (R) -> Unit,
        resolve: suspend (T, RemoteRejectedException) -> Boolean,
    ): Int {
        if (rows.isEmpty()) return 0
        log.start(SyncFlow.Upload, "$name count=${rows.size}")
        var rejected = 0

        for (batch in rows.chunked(PUSH_BATCH_SIZE)) {
            var accepted = batch
            val written = try {
                upload(batch)
            } catch (_: RemoteRejectedException) {
                val writtenOneByOne = mutableSetOf<String>()
                accepted = batch.filter { row ->
                    try {
                        writtenOneByOne += upload(listOf(row))
                        true
                    } catch (e: RemoteRejectedException) {
                        if (!resolve(row, e)) {
                            rejected++
                            markRejected(row, e)
                            log.warn(
                                SyncFlow.Upload,
                                "$name ${id(row)} rejected (code=${e.code}), retried later",
                                e,
                            )
                        } else {
                            log.item(SyncFlow.Upload, "$name ${id(row)} conflict resolved locally")
                        }
                        false
                    }
                }
                writtenOneByOne
            }

            val skipped = accepted.map(id).filterNot { it in written }
            if (skipped.isNotEmpty()) {
                log.warn(SyncFlow.Upload, "$name ${skipped.size} local changes lost, the server has newer versions")
            }
            val newer = skipped.chunked(FETCH_BATCH_SIZE).flatMap { fetchNewer(it) }
            db.withTransaction {
                accepted.filter { id(it) in written }.forEach { markClean(it) }
                newer.forEach { applyNewer(it) }
            }
        }

        log.end(SyncFlow.Upload, "$name rejected=$rejected")
        return rejected
    }

    private fun nextAttempt(attempts: Int, rejectedVersion: Long?, updatedAt: Long): Int =
        if (rejectedVersion == updatedAt) attempts + 1 else 1

    private fun retryAt(attempt: Int): Long = clock.millis() + retryDelayMillis(attempt)

    private suspend fun resolveRejectedGenre(genre: BookGenreEntity, e: RemoteRejectedException): Boolean {
        if (!e.isUniqueViolation || genre.deletedAt != null) return false
        val existing = remote.findGenreByName(genre.name) ?: return false
        if (existing.id == genre.id) return false

        syncDao.mergeGenreInto(genre.id, existing.toEntity(), clock.millis())
        return true
    }

    private suspend fun resolveRejectedSession(
        session: ReadingSessionEntity,
        e: RemoteRejectedException,
    ): Boolean {
        if (!e.isUniqueViolation || session.endedAt != null || session.deletedAt != null) return false

        syncDao.endSession(session.id, clock.millis())
        val ended = syncDao.getSession(session.id) ?: return false
        return try {
            remote.upsertSessions(listOf(ended.toRemote()))
            syncDao.markSessionClean(ended.id, ended.updatedAt)
            true
        } catch (_: RemoteRejectedException) {
            false
        }
    }

    private suspend fun pull() {
        val coversToDelete = mutableListOf<String>()

        pullTable("genres", GENRES_CURSOR, remote::genresChangedSince, RemoteGenre::updatedAt, RemoteGenre::id) {
            applyGenre(it)
        }
        pullTable(
            name = "books",
            cursorKey = BOOKS_CURSOR,
            fetch = remote::booksChangedSince,
            updatedAt = RemoteBook::updatedAt,
            id = RemoteBook::id,
            beforeApply = ::fetchMissingGenres,
        ) {
            applyBook(it)?.let(coversToDelete::add)
        }
        pullTable(
            name = "sessions",
            cursorKey = SESSIONS_CURSOR,
            fetch = remote::sessionsChangedSince,
            updatedAt = RemoteReadingSession::updatedAt,
            id = RemoteReadingSession::id,
            beforeApply = ::fetchMissingBooks,
        ) {
            applySession(it)
        }

        deleteLocalCovers(coversToDelete)
    }

    private suspend fun deleteLocalCovers(paths: List<String>) {
        paths.forEach { path ->
            runCatching { coverStorage.delete(path) }
                .onFailure { log.warn(SyncFlow.Refresh, "failed to delete a local cover file", it) }
        }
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
        db.withTransaction { genres.forEach { applyGenre(it) } }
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
        db.withTransaction { books.forEach { applyBook(it)?.let(coversToDelete::add) } }
        deleteLocalCovers(coversToDelete)
    }

    private suspend fun applyGenre(row: RemoteGenre) {
        val local = syncDao.getGenre(row.id)
        if (keepsLocal(local?.dirty, local?.updatedAt, row.clientUpdatedAt)) {
            log.item(SyncFlow.Refresh, "genre ${row.id} kept the newer local change")
            return
        }

        if (row.deletedAt != null) {
            if (local != null) syncDao.deleteGenre(row.id)
            log.item(SyncFlow.Refresh, "genre ${row.id} removed")
            return
        }
        log.item(SyncFlow.Refresh, "genre ${row.id} saved")

        val sameName = syncDao.getOtherGenreByName(row.name, row.id)
        if (sameName != null) {
            syncDao.mergeGenreInto(sameName.id, row.toEntity(), clock.millis())
        } else {
            syncDao.upsertGenre(row.toEntity())
        }
    }

    private suspend fun applyBook(row: RemoteBook): String? {
        val local = syncDao.getBook(row.id)
        if (keepsLocal(local?.dirty, local?.updatedAt, row.clientUpdatedAt)) {
            log.item(SyncFlow.Refresh, "book ${row.id} kept the newer local change")
            return null
        }

        if (row.deletedAt != null) {
            if (local != null) syncDao.deleteBook(row.id)
            log.item(SyncFlow.Refresh, "book ${row.id} removed")
            return local?.coverPath
        }
        log.item(SyncFlow.Refresh, "book ${row.id} saved")

        val genreId = row.genreId?.takeIf { id ->
            syncDao.getGenre(id)?.let { it.deletedAt == null } == true
        }
        val coverChanged = local?.coverPath != null && local.coverObjectPath != row.coverObjectPath
        val downloadFailures = local?.takeIf { it.coverObjectPath == row.coverObjectPath }?.coverDownloadFailures ?: 0
        syncDao.upsertBook(
            row.copy(genreId = genreId).toEntity(
                localCoverPath = local?.coverPath.takeUnless { coverChanged },
                coverDownloadFailures = downloadFailures,
            )
        )
        return local?.coverPath.takeIf { coverChanged }
    }

    private suspend fun applySession(row: RemoteReadingSession) {
        val local = syncDao.getSession(row.id)
        if (keepsLocal(local?.dirty, local?.updatedAt, row.clientUpdatedAt)) {
            log.item(SyncFlow.Refresh, "session ${row.id} kept the newer local change")
            return
        }

        if (row.deletedAt != null) {
            if (local != null) syncDao.deleteSession(row.id)
            log.item(SyncFlow.Refresh, "session ${row.id} removed")
            return
        }

        val book = syncDao.getBook(row.bookId)
        if (book == null || book.deletedAt != null) {
            log.item(SyncFlow.Refresh, "session ${row.id} skipped, its book ${row.bookId} is missing")
            return
        }
        log.item(SyncFlow.Refresh, "session ${row.id} saved")
        syncDao.upsertSession(row.toEntity())
    }

    private fun keepsLocal(dirty: Boolean?, updatedAt: Long?, remoteTime: Long) =
        dirty == true && updatedAt != null && updatedAt > remoteTime

    private fun String.toInstant(): Instant = OffsetDateTime.parse(this).toInstant()

    private companion object {
        const val PAGE_SIZE = 500
        const val PUSH_BATCH_SIZE = 200
        const val FETCH_BATCH_SIZE = 100
        const val MAX_COVER_DOWNLOAD_FAILURES = 3
        val PULL_OVERLAP: Duration = Duration.ofMinutes(2)
        const val GENRES_CURSOR = "pull_cursor_genres"
        const val BOOKS_CURSOR = "pull_cursor_books"
        const val SESSIONS_CURSOR = "pull_cursor_reading_sessions"
    }
}

internal fun retryDelayMillis(attempt: Int): Long {
    val first = FIRST_RETRY_DELAY.toMillis()
    val doublings = (attempt - 1).coerceIn(0, MAX_DOUBLINGS)
    return minOf(first shl doublings, MAX_RETRY_DELAY.toMillis())
}

private val FIRST_RETRY_DELAY: Duration = Duration.ofMinutes(1)
private val MAX_RETRY_DELAY: Duration = Duration.ofHours(24)
private const val MAX_DOUBLINGS = 20
