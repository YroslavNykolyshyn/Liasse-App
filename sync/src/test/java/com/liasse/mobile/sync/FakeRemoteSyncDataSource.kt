package com.liasse.mobile.sync

import com.liasse.mobile.api.cloud.sync.RemoteBook
import com.liasse.mobile.api.cloud.sync.RemoteCover
import com.liasse.mobile.api.cloud.sync.RemoteGenre
import com.liasse.mobile.api.cloud.sync.RemoteNotAllowedException
import com.liasse.mobile.api.cloud.sync.RemoteReadingSession
import com.liasse.mobile.api.cloud.sync.RemoteRejectedException
import com.liasse.mobile.api.cloud.sync.RemoteSyncDataSource
import com.liasse.mobile.api.cloud.sync.SyncCursor
import java.time.Instant

class FakeRemoteSyncDataSource : RemoteSyncDataSource {
    override var isAvailable = true
    override var userId: String? = "user-a"

    val genres = linkedMapOf<String, RemoteGenre>()
    val books = linkedMapOf<String, RemoteBook>()
    val sessions = linkedMapOf<String, RemoteReadingSession>()

    val rejectedBookIds = mutableSetOf<String>()
    val pushedBookIds = mutableListOf<String>()
    var coverLimitBytes = Int.MAX_VALUE
    var coverUploadAttempts = 0
    var offline = false
    var notAllowed = false
    var fetchByIdsFails = false
    val fetchedIdRequestSizes = mutableListOf<Int>()
    var beforeBookUpsert: suspend () -> Unit = {}
    var beforeBooksChangedSince: () -> Unit = {}
    var beforeSessionsChangedSince: () -> Unit = {}

    private var clock = Instant.parse("2027-01-01T00:00:00Z")

    fun advanceMinutes(minutes: Long) {
        clock = clock.plusSeconds(minutes * 60)
    }

    fun nextTimestamp(): String {
        clock = clock.plusMillis(1)
        return clock.toString()
    }

    override suspend fun upsertGenres(rows: List<RemoteGenre>): Set<String> {
        failIfUnreachable()
        val stamp = nextTimestamp()
        for (row in rows) {
            val clash = genres.values.any {
                it.id != row.id &&
                    it.name.equals(row.name, ignoreCase = true) &&
                    it.deletedAt == null &&
                    row.deletedAt == null
            }
            if (clash) throw rejected("23505")
        }
        return write(genres, rows, RemoteGenre::id, RemoteGenre::clientUpdatedAt) { it.copy(updatedAt = stamp) }
    }

    override suspend fun upsertBooks(rows: List<RemoteBook>): Set<String> {
        failIfUnreachable()
        beforeBookUpsert()
        rows.mapTo(pushedBookIds) { it.id }
        if (rows.any { it.id in rejectedBookIds }) throw rejected("23514")
        val stamp = nextTimestamp()
        return write(books, rows, RemoteBook::id, RemoteBook::clientUpdatedAt) { it.copy(updatedAt = stamp) }
    }

    override suspend fun upsertSessions(rows: List<RemoteReadingSession>): Set<String> {
        failIfUnreachable()
        val after = sessions + rows.associateBy { it.id }
        if (after.values.count { it.endedAt == null && it.deletedAt == null } > 1) throw rejected("23505")
        val stamp = nextTimestamp()
        return write(sessions, rows, RemoteReadingSession::id, RemoteReadingSession::clientUpdatedAt) {
            it.copy(updatedAt = stamp)
        }
    }

    override suspend fun genresChangedSince(
        cursor: SyncCursor?,
        limit: Int,
    ): List<RemoteGenre> {
        failIfUnreachable()
        return changedSince(genres.values, cursor, limit, RemoteGenre::updatedAt, RemoteGenre::id)
    }

    override suspend fun booksChangedSince(
        cursor: SyncCursor?,
        limit: Int,
    ): List<RemoteBook> {
        failIfUnreachable()
        beforeBooksChangedSince().also { beforeBooksChangedSince = {} }
        return changedSince(books.values, cursor, limit, RemoteBook::updatedAt, RemoteBook::id)
    }

    override suspend fun sessionsChangedSince(
        cursor: SyncCursor?,
        limit: Int,
    ): List<RemoteReadingSession> {
        failIfUnreachable()
        beforeSessionsChangedSince().also { beforeSessionsChangedSince = {} }
        return changedSince(
            sessions.values,
            cursor,
            limit,
            RemoteReadingSession::updatedAt,
            RemoteReadingSession::id,
        )
    }

    override suspend fun genresByIds(ids: Collection<String>) = byIds(genres, ids)

    override suspend fun booksByIds(ids: Collection<String>) = byIds(books, ids)

    override suspend fun sessionsByIds(ids: Collection<String>) = byIds(sessions, ids)

    private fun <T> byIds(
        table: Map<String, T>,
        ids: Collection<String>,
    ): List<T> {
        failIfUnreachable()
        if (fetchByIdsFails) throw java.io.IOException("fetch failed")
        fetchedIdRequestSizes += ids.size
        return ids.mapNotNull { table[it] }
    }

    override suspend fun findGenreByName(name: String) =
        genres.values.firstOrNull { it.name.equals(name, ignoreCase = true) && it.deletedAt == null }

    val covers = mutableMapOf<String, ByteArray>()
    val coverCreatedAt = mutableMapOf<String, Long>()
    val downloadedCovers = mutableListOf<String>()
    var afterCoverUpload: (String) -> Unit = {}

    override suspend fun uploadCover(
        objectPath: String,
        bytes: ByteArray,
    ) {
        failIfUnreachable()
        coverUploadAttempts++
        if (bytes.size > coverLimitBytes) throw rejected("413")
        covers[objectPath] = bytes
        coverCreatedAt[objectPath] = Instant.parse(nextTimestamp()).toEpochMilli()
        afterCoverUpload(objectPath)
    }

    override suspend fun downloadCover(objectPath: String): ByteArray {
        failIfUnreachable()
        downloadedCovers += objectPath
        return covers[objectPath] ?: throw rejected("404")
    }

    override suspend fun listCovers(folder: String): List<RemoteCover> {
        failIfUnreachable()
        return covers.keys.filter { it.startsWith("$folder/") }.map { RemoteCover(it, coverCreatedAt[it]) }
    }

    override suspend fun deleteCovers(objectPaths: List<String>) {
        failIfUnreachable()
        objectPaths.forEach(covers::remove)
    }

    private fun <T> write(
        table: MutableMap<String, T>,
        rows: List<T>,
        id: (T) -> String,
        clientTime: (T) -> Long,
        stamp: (T) -> T,
    ): Set<String> {
        val written = mutableSetOf<String>()
        for (row in rows) {
            val stored = table[id(row)]
            if (stored != null && clientTime(row) < clientTime(stored)) continue
            table[id(row)] = stamp(row)
            written += id(row)
        }
        return written
    }

    private fun <T> changedSince(
        rows: Collection<T>,
        cursor: SyncCursor?,
        limit: Int,
        updatedAt: (T) -> String?,
        id: (T) -> String,
    ): List<T> = rows
        .sortedWith(compareBy<T>({ Instant.parse(updatedAt(it)) }, { id(it) }))
        .filter { row ->
            if (cursor == null) return@filter true
            val time = Instant.parse(updatedAt(row))
            val since = Instant.parse(cursor.updatedAt)
            time > since || (time == since && id(row) > cursor.afterId)
        }
        .take(limit)

    private fun failIfUnreachable() {
        if (offline) throw java.io.IOException("offline")
        if (notAllowed) throw RemoteNotAllowedException("JWT expired", RuntimeException())
    }

    private fun rejected(code: String) = RemoteRejectedException(code, "rejected $code", RuntimeException())
}
