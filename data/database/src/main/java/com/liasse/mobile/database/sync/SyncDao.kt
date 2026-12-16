package com.liasse.mobile.database.sync

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.liasse.mobile.database.BookEntity
import com.liasse.mobile.database.genre.BookGenreEntity
import com.liasse.mobile.database.session.ReadingSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncDao {

    @Query("SELECT * FROM book_genres WHERE dirty = 1")
    suspend fun dirtyGenres(): List<BookGenreEntity>

    @Query("SELECT * FROM book WHERE dirty = 1")
    suspend fun dirtyBooks(): List<BookEntity>

    @Query("SELECT * FROM reading_session WHERE dirty = 1")
    suspend fun dirtySessions(): List<ReadingSessionEntity>

    @Query("UPDATE book_genres SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markGenreClean(id: String, updatedAt: Long)

    @Query("UPDATE book SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markBookClean(id: String, updatedAt: Long)

    @Query("UPDATE reading_session SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markSessionClean(id: String, updatedAt: Long)

    @Query("SELECT * FROM book_genres WHERE id = :id")
    suspend fun getGenre(id: String): BookGenreEntity?

    @Query("SELECT * FROM book_genres WHERE name = :name COLLATE NOCASE AND id != :exceptId LIMIT 1")
    suspend fun getOtherGenreByName(name: String, exceptId: String): BookGenreEntity?

    @Query("SELECT * FROM book WHERE coverPath IS NOT NULL AND coverObjectPath IS NULL AND deletedAt IS NULL")
    suspend fun booksWithCoverToUpload(): List<BookEntity>

    @Query("SELECT * FROM book WHERE coverObjectPath IS NOT NULL AND coverPath IS NULL AND deletedAt IS NULL")
    suspend fun booksWithCoverToDownload(): List<BookEntity>

    @Query(
        """
        UPDATE book SET coverObjectPath = :objectPath, dirty = 1
        WHERE id = :id AND coverPath = :coverPath AND coverObjectPath IS NULL AND deletedAt IS NULL
        """
    )
    suspend fun setCoverObjectPath(id: String, coverPath: String, objectPath: String): Int

    @Query(
        """
        UPDATE book SET coverPath = :coverPath
        WHERE id = :id AND coverObjectPath = :objectPath AND coverPath IS NULL AND deletedAt IS NULL
        """
    )
    suspend fun setCoverPath(id: String, objectPath: String, coverPath: String): Int

    @Query("SELECT * FROM book WHERE id = :id")
    suspend fun getBook(id: String): BookEntity?

    @Query("SELECT * FROM reading_session WHERE id = :id")
    suspend fun getSession(id: String): ReadingSessionEntity?

    @Upsert
    suspend fun upsertGenre(genre: BookGenreEntity)

    @Upsert
    suspend fun upsertBook(book: BookEntity)

    @Upsert
    suspend fun upsertSession(session: ReadingSessionEntity)

    @Query("DELETE FROM book_genres WHERE id = :id")
    suspend fun deleteGenre(id: String)

    @Query("DELETE FROM book WHERE id = :id")
    suspend fun deleteBook(id: String)

    @Query("DELETE FROM reading_session WHERE id = :id")
    suspend fun deleteSession(id: String)

    @Query("UPDATE book_genres SET name = :name WHERE id = :id")
    suspend fun renameGenre(id: String, name: String)

    @Query("UPDATE book SET genreId = :toId, updatedAt = :now, dirty = 1 WHERE genreId = :fromId")
    suspend fun moveBooksToGenre(fromId: String, toId: String, now: Long)

    @Query(
        """
    UPDATE reading_session
    SET endedAt = :now,
        endPage = (SELECT COALESCE(currentPage, 0) FROM book WHERE book.id = reading_session.bookId),
        updatedAt = :now,
        dirty = 1
    WHERE id = :id AND endedAt IS NULL
    """
    )
    suspend fun endSession(id: String, now: Long)

    @Transaction
    suspend fun mergeGenreInto(localId: String, target: BookGenreEntity, now: Long) {
        getGenre(localId)?.let { renameGenre(it.id, "${it.name}\u0000${it.id}") }
        upsertGenre(target)
        moveBooksToGenre(fromId = localId, toId = target.id, now = now)
        deleteGenre(localId)
    }

    @Query("DELETE FROM reading_session WHERE deletedAt IS NOT NULL AND dirty = 0")
    suspend fun purgeDeletedSessions()

    @Query(
        """
    DELETE FROM book
    WHERE deletedAt IS NOT NULL AND dirty = 0
      AND id NOT IN (SELECT bookId FROM reading_session WHERE dirty = 1)
    """
    )
    suspend fun purgeDeletedBooks()

    @Query("DELETE FROM book_genres WHERE deletedAt IS NOT NULL AND dirty = 0")
    suspend fun purgeDeletedGenres()

    @Transaction
    suspend fun purgeSyncedTombstones() {
        purgeDeletedSessions()
        purgeDeletedBooks()
        purgeDeletedGenres()
    }

    @Query("SELECT value FROM sync_meta WHERE `key` = :key")
    suspend fun getMeta(key: String): String?

    @Query("SELECT value FROM sync_meta WHERE `key` = :key")
    fun observeMeta(key: String): Flow<String?>

    @Query(DIRTY_COUNT)
    fun observeDirtyCount(): Flow<Int>

    @Query(DIRTY_COUNT)
    suspend fun dirtyCount(): Int

    @Upsert
    suspend fun putMeta(meta: SyncMetaEntity)

    private companion object {
        const val DIRTY_COUNT = """
    SELECT (SELECT COUNT(*) FROM book_genres WHERE dirty = 1)
         + (SELECT COUNT(*) FROM book WHERE dirty = 1)
         + (SELECT COUNT(*) FROM reading_session WHERE dirty = 1)
    """
    }
}
