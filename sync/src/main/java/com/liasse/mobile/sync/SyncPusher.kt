package com.liasse.mobile.sync

import androidx.room.withTransaction
import com.liasse.mobile.api.cloud.sync.RemoteRejectedException
import com.liasse.mobile.api.cloud.sync.RemoteSyncDataSource
import com.liasse.mobile.database.BookDatabase
import com.liasse.mobile.database.BookEntity
import com.liasse.mobile.database.genre.BookGenreEntity
import com.liasse.mobile.database.session.ReadingSessionEntity
import com.liasse.mobile.database.sync.SyncDao
import java.time.Clock
import java.time.Duration

internal class SyncPusher(
    private val db: BookDatabase,
    private val syncDao: SyncDao,
    private val remote: RemoteSyncDataSource,
    private val covers: SyncCovers,
    private val applier: RemoteRowApplier,
    private val clock: Clock,
    private val log: SyncLogger,
) {
    suspend fun push(userId: String): Int {
        val coversToDelete = mutableListOf<String>()
        covers.upload(userId)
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
            applyNewer = applier::applyGenre,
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
            applyNewer = { applier.applyBook(it)?.let(coversToDelete::add) },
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
            applyNewer = applier::applySession,
            resolve = ::resolveRejectedSession,
        )
        syncDao.purgeSyncedTombstones()
        covers.deleteLocal(coversToDelete)
        covers.removeForDeletedBooks(userId, deletedBooks)
        return rejected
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

    private fun nextAttempt(
        attempts: Int,
        rejectedVersion: Long?,
        updatedAt: Long,
    ): Int = if (rejectedVersion == updatedAt) attempts + 1 else 1

    private fun retryAt(attempt: Int): Long = clock.millis() + retryDelayMillis(attempt)

    private suspend fun resolveRejectedGenre(
        genre: BookGenreEntity,
        e: RemoteRejectedException,
    ): Boolean {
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

    private companion object {
        const val PUSH_BATCH_SIZE = 200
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
