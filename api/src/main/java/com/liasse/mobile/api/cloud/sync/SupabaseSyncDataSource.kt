package com.liasse.mobile.api.cloud.sync

import com.liasse.mobile.api.cloud.CloudConfig
import dagger.Lazy
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.Serializable
import io.github.jan.supabase.storage.storage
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

    override suspend fun genresChangedSince(cursor: SyncCursor?, limit: Int): List<RemoteGenre> =
        changedSince(GENRES, cursor, limit)

    override suspend fun booksChangedSince(cursor: SyncCursor?, limit: Int): List<RemoteBook> =
        changedSince(BOOKS, cursor, limit)

    override suspend fun sessionsChangedSince(cursor: SyncCursor?, limit: Int): List<RemoteReadingSession> =
        changedSince(SESSIONS, cursor, limit)

    override suspend fun genresByIds(ids: Collection<String>): List<RemoteGenre> = byIds(GENRES, ids)

    override suspend fun booksByIds(ids: Collection<String>): List<RemoteBook> = byIds(BOOKS, ids)

    override suspend fun sessionsByIds(ids: Collection<String>): List<RemoteReadingSession> =
        byIds(SESSIONS, ids)

    override suspend fun findGenreByName(name: String): RemoteGenre? =
        client.get().from(GENRES).select {
            filter {
                eq("name", name)
                exact("deleted_at", null)
            }
            limit(1)
        }.decodeSingleOrNull()

    override suspend fun uploadCover(objectPath: String, bytes: ByteArray) {
        covers().upload(objectPath, bytes) { upsert = true }
    }

    override suspend fun downloadCover(objectPath: String): ByteArray =
        covers().downloadAuthenticated(objectPath)

    override suspend fun listCovers(folder: String): List<String> =
        covers().list(folder).filter { it.id != null }.map { "$folder/${it.name}" }

    override suspend fun deleteCovers(objectPaths: List<String>) {
        if (objectPaths.isNotEmpty()) covers().delete(objectPaths)
    }

    private suspend inline fun <reified T : Any> upsert(table: String, rows: List<T>): Set<String> {
        if (rows.isEmpty()) return emptySet()
        return try {
            client.get().from(table).upsert(rows) {
                onConflict = "user_id,id"
                defaultToNull = false
                select(Columns.list("id"))
            }.decodeList<RowId>().mapTo(mutableSetOf()) { it.id }
        } catch (e: PostgrestRestException) {
            throw RemoteRejectedException(e.code, e.message, e)
        }
    }

    private suspend inline fun <reified T : Any> byIds(table: String, ids: Collection<String>): List<T> {
        if (ids.isEmpty()) return emptyList()
        return client.get().from(table).select {
            filter { isIn("id", ids.toList()) }
        }.decodeList()
    }

    @Serializable
    private data class RowId(val id: String)

    private suspend inline fun <reified T : Any> changedSince(
        table: String,
        cursor: SyncCursor?,
        limit: Int,
    ): List<T> =
        client.get().from(table).select {
            if (cursor != null) filter {
                or {
                    gt("updated_at", cursor.updatedAt)
                    and {
                        eq("updated_at", cursor.updatedAt)
                        gt("id", cursor.afterId)
                    }
                }
            }
            order("updated_at", Order.ASCENDING)
            order("id", Order.ASCENDING)
            limit(limit.toLong())
        }.decodeList()

    private fun covers() = client.get().storage.from(COVERS_BUCKET)

    private companion object {
        const val GENRES = "genres"
        const val BOOKS = "books"
        const val SESSIONS = "reading_sessions"
        const val COVERS_BUCKET = "book-covers"
    }
}
