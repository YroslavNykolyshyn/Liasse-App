package com.bc.sync

import android.util.Log
import androidx.room.withTransaction
import com.bc.api.cloud.sync.RemoteBook
import com.bc.api.cloud.sync.RemoteGenre
import com.bc.api.cloud.sync.RemoteReadingSession
import com.bc.api.cloud.sync.RemoteRejectedException
import com.bc.api.cloud.sync.RemoteSyncDataSource
import com.bc.api.cloud.sync.SyncCursor
import com.bc.database.BookDatabase
import com.bc.database.BookEntity
import com.bc.database.genre.BookGenreEntity
import com.bc.database.session.ReadingSessionEntity
import com.bc.database.sync.SyncDao
import com.bc.database.sync.SyncMetaEntity
import com.bc.model.BookGenres
import com.bc.model.image.BookCoverStorage
import com.bc.model.toEntity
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
    data class Synced(val rejectedRows: Int) : SyncResult
}

@Singleton
class SyncEngine @Inject constructor(
    private val db: BookDatabase,
    private val syncDao: SyncDao,
    private val remote: RemoteSyncDataSource,
    private val coverStorage: BookCoverStorage,
    private val clock: Clock,
) {
    private val mutex = Mutex()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _otherAccountData = MutableStateFlow(false)
    val otherAccountData: StateFlow<Boolean> = _otherAccountData.asStateFlow()

    internal var pageSize = PAGE_SIZE

    suspend fun sync(): SyncResult = mutex.withLock {
        val userId = remote.userId
        if (!remote.isAvailable || userId == null) return SyncResult.NotSignedIn

        val owner = syncDao.getMeta(SyncMetaKeys.OWNER)
        if (owner != null && owner != userId) {
            _otherAccountData.value = true
            return SyncResult.OtherAccountData
        }
        _otherAccountData.value = false
        if (owner == null) syncDao.putMeta(SyncMetaEntity(SyncMetaKeys.OWNER, userId))

        _isSyncing.value = true
        try {
            val rejected = push(userId)
            pull()
            downloadCovers()
            syncDao.putMeta(SyncMetaEntity(SyncMetaKeys.LAST_SYNCED_AT, clock.millis().toString()))
            SyncResult.Synced(rejected)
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
        val rejected = pushTable(
            rows = syncDao.dirtyGenres(),
            id = BookGenreEntity::id,
            upload = { rows -> remote.upsertGenres(rows.map { it.toRemote() }) },
            markClean = { syncDao.markGenreClean(it.id, it.updatedAt) },
            refetch = { ids -> applyAll(remote.genresByIds(ids)) { applyGenre(it) } },
            resolve = ::resolveRejectedGenre,
        ) + pushTable(
            rows = syncDao.dirtyBooks(),
            id = BookEntity::id,
            upload = { rows -> remote.upsertBooks(rows.map { it.toRemote() }) },
            markClean = { syncDao.markBookClean(it.id, it.updatedAt) },
            refetch = { ids ->
                applyAll(remote.booksByIds(ids)) { applyBook(it)?.let(coversToDelete::add) }
            },
            resolve = { _, _ -> false },
        ) + pushTable(
            rows = syncDao.dirtySessions(),
            id = ReadingSessionEntity::id,
            upload = { rows -> remote.upsertSessions(rows.map { it.toRemote() }) },
            markClean = { syncDao.markSessionClean(it.id, it.updatedAt) },
            refetch = { ids -> applyAll(remote.sessionsByIds(ids)) { applySession(it) } },
            resolve = ::resolveRejectedSession,
        )
        syncDao.purgeSyncedTombstones()
        deleteLocalCovers(coversToDelete)
        deleteRemoteCovers(deletedBooks.filter { syncDao.getBook(it.id) == null }.mapNotNull { it.coverObjectPath })
        return rejected
    }

    private suspend fun uploadCovers(userId: String) {
        for (book in syncDao.booksWithCoverToUpload()) {
            val coverPath = book.coverPath ?: continue
            val bytes = coverStorage.read(coverPath) ?: continue
            val objectPath = "$userId/${book.id}/${UUID.randomUUID()}.jpg"
            try {
                remote.uploadCover(objectPath, bytes)
            } catch (e: RemoteRejectedException) {
                Log.w(TAG, "Server rejected a cover, keeping the book without it", e)
                continue
            }
            if (syncDao.setCoverObjectPath(book.id, coverPath, objectPath) == 0) {
                deleteRemoteCovers(listOf(objectPath))
            }
        }
    }

    private suspend fun downloadCovers() {
        for (book in syncDao.booksWithCoverToDownload()) {
            val objectPath = book.coverObjectPath ?: continue
            val localPath = try {
                coverStorage.saveBytes(remote.downloadCover(objectPath))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to download a cover, will retry on the next sync", e)
                continue
            }
            if (syncDao.setCoverPath(book.id, objectPath, localPath) == 0) {
                deleteLocalCovers(listOf(localPath))
            }
        }
    }

    private suspend fun deleteRemoteCovers(objectPaths: List<String>) {
        if (objectPaths.isEmpty()) return
        try {
            remote.deleteCovers(objectPaths)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to delete remote covers", e)
        }
    }

    private suspend fun <T> pushTable(
        rows: List<T>,
        id: (T) -> String,
        upload: suspend (List<T>) -> Set<String>,
        markClean: suspend (T) -> Unit,
        refetch: suspend (List<String>) -> Unit,
        resolve: suspend (T, RemoteRejectedException) -> Boolean,
    ): Int {
        var rejected = 0
        val skippedByServer = mutableListOf<String>()

        for (batch in rows.chunked(PUSH_BATCH_SIZE)) {
            try {
                val written = upload(batch)
                db.withTransaction { batch.forEach { markClean(it) } }
                batch.map(id).filterNotTo(skippedByServer) { it in written }
            } catch (_: RemoteRejectedException) {
                for (row in batch) {
                    try {
                        val written = upload(listOf(row))
                        markClean(row)
                        if (id(row) !in written) skippedByServer += id(row)
                    } catch (e: RemoteRejectedException) {
                        if (!resolve(row, e)) {
                            rejected++
                            Log.w(TAG, "Server rejected a row, keeping it for the next sync", e)
                        }
                    }
                }
            }
        }

        if (skippedByServer.isNotEmpty()) refetch(skippedByServer)
        return rejected
    }

    private suspend fun <T> applyAll(rows: List<T>, apply: suspend (T) -> Unit) {
        db.withTransaction { rows.forEach { apply(it) } }
    }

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

        pullTable(GENRES_CURSOR, remote::genresChangedSince, RemoteGenre::updatedAt, RemoteGenre::id) {
            applyGenre(it)
        }
        pullTable(BOOKS_CURSOR, remote::booksChangedSince, RemoteBook::updatedAt, RemoteBook::id) {
            applyBook(it)?.let(coversToDelete::add)
        }
        pullTable(
            SESSIONS_CURSOR, remote::sessionsChangedSince,
            RemoteReadingSession::updatedAt, RemoteReadingSession::id,
        ) {
            applySession(it)
        }

        deleteLocalCovers(coversToDelete)
    }

    private suspend fun deleteLocalCovers(paths: List<String>) {
        paths.forEach { path ->
            runCatching { coverStorage.delete(path) }
                .onFailure { Log.w(TAG, "Failed to delete the cover of a deleted book", it) }
        }
    }

    private suspend fun <T> pullTable(
        cursorKey: String,
        fetch: suspend (SyncCursor?, Int) -> List<T>,
        updatedAt: (T) -> String?,
        id: (T) -> String,
        apply: suspend (T) -> Unit,
    ) {
        val saved = syncDao.getMeta(cursorKey)?.let(Instant::parse)
        var newest = saved
        var cursor = saved?.let { SyncCursor(it.minus(PULL_OVERLAP).toString()) }

        while (true) {
            val page = fetch(cursor, pageSize)
            if (page.isEmpty()) break

            val last = page.last()
            val lastUpdatedAt = requireNotNull(updatedAt(last)).toInstant()
            val pageNewest = newest?.takeIf { it > lastUpdatedAt } ?: lastUpdatedAt
            newest = pageNewest

            db.withTransaction {
                page.forEach { apply(it) }
                syncDao.putMeta(SyncMetaEntity(cursorKey, pageNewest.toString()))
            }

            if (page.size < pageSize) break
            cursor = SyncCursor(lastUpdatedAt.toString(), id(last))
        }
    }

    private suspend fun applyGenre(row: RemoteGenre) {
        val local = syncDao.getGenre(row.id)
        if (keepsLocal(local?.dirty, local?.updatedAt, row.clientUpdatedAt)) return

        if (row.deletedAt != null) {
            if (local != null) syncDao.deleteGenre(row.id)
            return
        }

        val sameName = syncDao.getOtherGenreByName(row.name, row.id)
        if (sameName != null) {
            syncDao.mergeGenreInto(sameName.id, row.toEntity(), clock.millis())
        } else {
            syncDao.upsertGenre(row.toEntity())
        }
    }

    private suspend fun applyBook(row: RemoteBook): String? {
        val local = syncDao.getBook(row.id)
        if (keepsLocal(local?.dirty, local?.updatedAt, row.clientUpdatedAt)) return null

        if (row.deletedAt != null) {
            if (local != null) syncDao.deleteBook(row.id)
            return local?.coverPath
        }

        val genreId = row.genreId?.takeIf { id ->
            syncDao.getGenre(id)?.let { it.deletedAt == null } == true
        }
        val coverChanged = local?.coverPath != null && local.coverObjectPath != row.coverObjectPath
        syncDao.upsertBook(
            row.copy(genreId = genreId)
                .toEntity(localCoverPath = local?.coverPath.takeUnless { coverChanged })
        )
        return local?.coverPath.takeIf { coverChanged }
    }

    private suspend fun applySession(row: RemoteReadingSession) {
        val local = syncDao.getSession(row.id)
        if (keepsLocal(local?.dirty, local?.updatedAt, row.clientUpdatedAt)) return

        if (row.deletedAt != null) {
            if (local != null) syncDao.deleteSession(row.id)
            return
        }

        val book = syncDao.getBook(row.bookId)
        if (book == null || book.deletedAt != null) return
        syncDao.upsertSession(row.toEntity())
    }

    private fun keepsLocal(dirty: Boolean?, updatedAt: Long?, remoteTime: Long) =
        dirty == true && updatedAt != null && updatedAt > remoteTime

    private fun String.toInstant(): Instant = OffsetDateTime.parse(this).toInstant()

    private companion object {
        const val TAG = "SyncEngine"
        const val PAGE_SIZE = 500
        const val PUSH_BATCH_SIZE = 200
        val PULL_OVERLAP: Duration = Duration.ofMinutes(2)
        const val GENRES_CURSOR = "pull_cursor_genres"
        const val BOOKS_CURSOR = "pull_cursor_books"
        const val SESSIONS_CURSOR = "pull_cursor_reading_sessions"
    }
}
