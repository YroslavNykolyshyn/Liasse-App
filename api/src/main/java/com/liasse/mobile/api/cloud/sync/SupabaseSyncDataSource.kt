package com.liasse.mobile.api.cloud.sync

import com.liasse.mobile.api.cloud.CloudConfig
import dagger.Lazy
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.StorageRestException
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseSyncDataSource @Inject constructor(
    private val config: CloudConfig,
    private val client: Lazy<SupabaseClient>,
) : RemoteSyncDataSource {
    override val isAvailable: Boolean
        get() = config.isConfigured

    override val userId: String?
        get() = if (isAvailable) client.get().auth.currentUserOrNull()?.id else null

    override suspend fun upsertGenres(rows: List<RemoteGenre>) = upsert(GENRES, rows)

    override suspend fun upsertBooks(rows: List<RemoteBook>) = upsert(BOOKS, rows)

    override suspend fun upsertSessions(rows: List<RemoteReadingSession>) = upsert(SESSIONS, rows)

    override suspend fun genresChangedSince(
        cursor: SyncCursor?,
        limit: Int,
    ): List<RemoteGenre> = changedSince(GENRES, cursor, limit)

    override suspend fun booksChangedSince(
        cursor: SyncCursor?,
        limit: Int,
    ): List<RemoteBook> = changedSince(BOOKS, cursor, limit)

    override suspend fun sessionsChangedSince(
        cursor: SyncCursor?,
        limit: Int,
    ): List<RemoteReadingSession> = changedSince(SESSIONS, cursor, limit)

    override suspend fun genresByIds(ids: Collection<String>): List<RemoteGenre> = byIds(GENRES, ids)

    override suspend fun booksByIds(ids: Collection<String>): List<RemoteBook> = byIds(BOOKS, ids)

    override suspend fun sessionsByIds(ids: Collection<String>): List<RemoteReadingSession> = byIds(SESSIONS, ids)

    override suspend fun findGenreByName(name: String): RemoteGenre? = postgrest(rejectsRows = false) {
        client.get().from(GENRES).select {
            filter {
                ilike("name", likeEscaped(name))
                exact("deleted_at", null)
            }
        }.decodeList<RemoteGenre>().firstOrNull { it.name.equals(name, ignoreCase = true) }
    }

    override suspend fun uploadCover(
        objectPath: String,
        bytes: ByteArray,
    ) {
        objectStorage { covers().upload(objectPath, bytes) { upsert = true } }
    }

    override suspend fun downloadCover(objectPath: String): ByteArray =
        objectStorage { covers().downloadAuthenticated(objectPath) }

    override suspend fun listCovers(folder: String): List<RemoteCover> =
        covers().list(folder).filter { it.id != null }.map {
            RemoteCover("$folder/${it.name}", it.createdAt?.toEpochMilliseconds())
        }

    override suspend fun deleteCovers(objectPaths: List<String>) {
        if (objectPaths.isNotEmpty()) covers().delete(objectPaths)
    }

    private suspend inline fun <reified T : Any> upsert(
        table: String,
        rows: List<T>,
    ): Set<String> {
        if (rows.isEmpty()) return emptySet()
        return postgrest(rejectsRows = true) {
            client.get().from(table).upsert(rows) {
                onConflict = "user_id,id"
                defaultToNull = false
                select(Columns.list("id"))
            }.decodeList<RowId>().mapTo(mutableSetOf()) { it.id }
        }
    }

    private suspend inline fun <reified T : Any> byIds(
        table: String,
        ids: Collection<String>,
    ): List<T> {
        if (ids.isEmpty()) return emptyList()
        return postgrest(rejectsRows = false) {
            client.get().from(table).select {
                filter { isIn("id", ids.toList()) }
            }.decodeList()
        }
    }

    @Serializable
    private data class RowId(
        val id: String,
    )

    private suspend inline fun <reified T : Any> changedSince(
        table: String,
        cursor: SyncCursor?,
        limit: Int,
    ): List<T> = postgrest(rejectsRows = false) {
        client.get().from(table).select {
            if (cursor != null) {
                filter {
                    or {
                        gt("updated_at", cursor.updatedAt)
                        and {
                            eq("updated_at", cursor.updatedAt)
                            gt("id", cursor.afterId)
                        }
                    }
                }
            }
            order("updated_at", Order.ASCENDING)
            order("id", Order.ASCENDING)
            limit(limit.toLong())
        }.decodeList()
    }

    private fun covers() = client.get().storage.from(COVERS_BUCKET)

    private inline fun <T> objectStorage(block: () -> T): T = try {
        block()
    } catch (e: RestException) {
        when (storageErrorKind(e.statusCode)) {
            RemoteErrorKind.NotAllowed -> throw RemoteNotAllowedException(e.message, e)

            RemoteErrorKind.RowRejected -> throw RemoteRejectedException(
                (e as? StorageRestException)?.code ?: e.statusCode.toString(),
                e.message,
                e,
            )

            RemoteErrorKind.Temporary -> throw e
        }
    }

    private inline fun <T> postgrest(
        rejectsRows: Boolean,
        block: () -> T,
    ): T = try {
        block()
    } catch (e: PostgrestRestException) {
        when (postgrestErrorKind(e.code, e.statusCode)) {
            RemoteErrorKind.NotAllowed -> throw RemoteNotAllowedException(e.message, e)

            RemoteErrorKind.RowRejected ->
                if (rejectsRows) throw RemoteRejectedException(e.code, e.message, e) else throw e

            RemoteErrorKind.Temporary -> throw e
        }
    }

    private companion object {
        const val GENRES = "genres"
        const val BOOKS = "books"
        const val SESSIONS = "reading_sessions"
        const val COVERS_BUCKET = "book-covers"
    }
}

internal fun isRefusedObjectStatus(statusCode: Int): Boolean =
    statusCode in 400..499 && statusCode != 401 && statusCode != 403

internal fun likeEscaped(text: String): String = text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
