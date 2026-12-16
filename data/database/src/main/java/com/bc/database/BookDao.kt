package com.bc.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.bc.database.genre.BookGenreEntity
import kotlinx.coroutines.flow.Flow

/**
 * Books and genres.
 *
 * Every write is a local change for sync: it sets `updatedAt = now` and `dirty = 1`.
 * Deletes only set `deletedAt` (a tombstone), so the delete can reach other devices.
 * Reads skip tombstones unless the method says otherwise.
 *
 * `now` is passed in by the caller (epoch milliseconds) so writes are easy to test.
 */
@Dao
interface BookDao {

    // region Books: reads

    @Query("SELECT * FROM book WHERE id = :id AND deletedAt IS NULL")
    suspend fun getBookById(id: String): BookWithGenre?

    /** The row with this id, tombstone included. */
    @Query("SELECT * FROM book WHERE id = :id")
    suspend fun getBookEntity(id: String): BookEntity?

    @Query("SELECT COUNT(*) FROM book WHERE status = :status AND deletedAt IS NULL")
    fun observeBookCount(status: String): Flow<Int>

    @Query("SELECT * FROM book WHERE status = :status AND deletedAt IS NULL")
    fun observeBooksByStatus(status: String): Flow<List<BookWithGenre>>

    @Query("SELECT coverPath FROM book WHERE id = :id AND deletedAt IS NULL")
    suspend fun getCoverPath(id: String): String?

    // endregion

    // region Books: writes

    @Upsert
    suspend fun upsertBook(bookEntity: BookEntity)

    /**
     * Writes [book] as a local change. A deleted book with the same id comes back (a
     * recommended book added again keeps its Open Library id). The remote cover is kept
     * only while the local cover file is unchanged.
     */
    @Transaction
    suspend fun saveBook(book: BookEntity, now: Long) {
        val existing = getBookEntity(book.id)
        val coverObjectPath = existing?.coverObjectPath
            ?.takeIf { existing.coverPath == book.coverPath }

        upsertBook(
            book.copy(
                coverObjectPath = coverObjectPath,
                updatedAt = now,
                deletedAt = null,
                dirty = true,
            )
        )
    }

    /** Like [saveBook], but does nothing when the book does not exist or was deleted. */
    @Transaction
    suspend fun updateBook(book: BookEntity, now: Long) {
        val existing = getBookEntity(book.id)
        if (existing == null || existing.deletedAt != null) return
        saveBook(book, now)
    }

    /** Saves [book] with [genre], reusing a genre row with the same id or name. */
    @Transaction
    suspend fun insertBookEnsuringGenre(book: BookEntity, genre: BookGenreEntity?, now: Long) {
        val genreId = genre?.let { g ->
            val row = getGenreById(g.id)    // already there
                ?: getGenreByName(g.name)   // same name under another id: reuse that row
                ?: g.copy(updatedAt = now, deletedAt = null, dirty = true)
                    .also { insertGenre(it) } // genuinely new

            if (row.deletedAt != null) restoreGenre(row.id, now)
            row.id
        }
        saveBook(book.copy(genreId = genreId), now)
    }

    /** Deletes the book and its reading sessions. */
    @Transaction
    suspend fun deleteBook(id: String, now: Long) {
        tombstoneBook(id, now)
        tombstoneSessionsOfBook(id, now)
    }

    /** The local cover file is deleted with the book, so `coverPath` is cleared too. */
    @Query(
        """
    UPDATE book
    SET deletedAt = :now, coverPath = NULL, updatedAt = :now, dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """
    )
    suspend fun tombstoneBook(id: String, now: Long)

    @Query(
        """
    UPDATE reading_session
    SET deletedAt = :now, updatedAt = :now, dirty = 1
    WHERE bookId = :bookId AND deletedAt IS NULL
    """
    )
    suspend fun tombstoneSessionsOfBook(bookId: String, now: Long)

    @Query(
        """
    UPDATE book
    SET favorite = NOT COALESCE(favorite, 0), updatedAt = :now, dirty = 1
    WHERE id = :bookId AND deletedAt IS NULL
    """
    )
    suspend fun toggleFavorite(bookId: String, now: Long): Int

    @Query(
        """
    UPDATE book
    SET status = :status,
        startedDate = :now,
        currentPage = COALESCE(currentPage, 0),
        updatedAt = :now,
        dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """
    )
    suspend fun markAsReading(id: String, status: String, now: Long)

    @Query(
        """
    UPDATE book
    SET status = :status,
        startedDate = null,
        updatedAt = :now,
        dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """
    )
    suspend fun moveToShelf(id: String, status: String, now: Long)

    @Query(
        """
    UPDATE book
    SET currentPage = MAX(0, MIN(COALESCE(currentPage, 0) + :delta,
                                 COALESCE(totalPages, COALESCE(currentPage, 0) + :delta))),
        updatedAt = :now,
        dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """
    )
    suspend fun changeCurrentPage(id: String, delta: Long, now: Long)

    @Query(
        """
    UPDATE book
    SET currentPage = MAX(0, MIN(:page, COALESCE(totalPages, :page))),
        updatedAt = :now,
        dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """
    )
    suspend fun setCurrentPageClamped(id: String, page: Long, now: Long)

    // endregion

    // region Genres

    /** Tombstones included. */
    @Query("SELECT * FROM book_genres WHERE id = :id LIMIT 1")
    suspend fun getGenreById(id: String): BookGenreEntity?

    /** Tombstones included, so a deleted genre's name can be reused by restoring its row. */
    @Query("SELECT * FROM book_genres WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun getGenreByName(name: String): BookGenreEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGenre(genre: BookGenreEntity)

    @Query(
        """
    UPDATE book_genres
    SET deletedAt = NULL, updatedAt = :now, dirty = 1
    WHERE id = :id AND deletedAt IS NOT NULL
    """
    )
    suspend fun restoreGenre(id: String, now: Long)

    /**
     * Adds a custom genre and returns the row that holds its name. If a genre with that name
     * already exists, nothing is added and that genre is returned, restored if it was deleted.
     */
    @Transaction
    suspend fun addCustomGenre(genre: BookGenreEntity, now: Long): BookGenreEntity {
        getGenreByName(genre.name)?.let { existing ->
            if (existing.deletedAt != null) restoreGenre(existing.id, now)
            return existing.copy(deletedAt = null)
        }

        val row = genre.copy(updatedAt = now, deletedAt = null, dirty = true)
        insertGenre(row)
        return row
    }

    /** Deletes the genre. Its books are left without a genre. */
    @Transaction
    suspend fun deleteGenre(id: String, now: Long) {
        clearGenreOfBooks(id, now)
        tombstoneGenre(id, now)
    }

    @Query("UPDATE book SET genreId = NULL, updatedAt = :now, dirty = 1 WHERE genreId = :genreId")
    suspend fun clearGenreOfBooks(genreId: String, now: Long)

    @Query(
        """
    UPDATE book_genres
    SET deletedAt = :now, updatedAt = :now, dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """
    )
    suspend fun tombstoneGenre(id: String, now: Long)

    /** Only touches the row (and marks it dirty) when something actually changes. */
    @Query(
        """
    UPDATE book_genres
    SET name = :name, isCustom = :isCustom, deletedAt = NULL, updatedAt = :now, dirty = 1
    WHERE id = :id AND (name != :name OR isCustom != :isCustom OR deletedAt IS NOT NULL)
    """
    )
    suspend fun updateGenreDetails(id: String, name: String, isCustom: Boolean, now: Long)

    @Query("UPDATE book_genres SET name = :name, updatedAt = :now, dirty = 1 WHERE id = :id")
    suspend fun renameGenre(id: String, name: String, now: Long)

    @Query("UPDATE book SET genreId = :toId, updatedAt = :now, dirty = 1 WHERE genreId = :fromId")
    suspend fun moveBooksToGenre(fromId: String, toId: String, now: Long)

    @Query(
        """
    UPDATE book_genres
    SET isCustom = 1, updatedAt = :now, dirty = 1
    WHERE id NOT IN (:predefinedIds) AND isCustom = 0
    """
    )
    suspend fun markCustomGenres(predefinedIds: List<String>, now: Long)

    /**
     * Brings genre rows in line with [catalog], the built-in genres. Safe to run on every
     * start: rows that already match are not touched, so they are not marked dirty.
     *
     * - Rows of built-in genres get the right name and are marked as not custom.
     * - Genres in [seedIds] are added if missing.
     * - A genre the user created with the same name as a built-in one is merged into it:
     *   its books move over and the duplicate is deleted.
     * - Every other genre is marked as custom.
     */
    @Transaction
    suspend fun syncBuiltInGenres(catalog: List<BookGenreEntity>, seedIds: Set<String>, now: Long) {
        for (genre in catalog) {
            val existing = getGenreById(genre.id)
            if (existing == null && genre.id !in seedIds) continue

            val duplicate = getGenreByName(genre.name)?.takeIf { it.id != genre.id }
            // Free the name first, because genre names are unique.
            duplicate?.let { renameGenre(it.id, "${it.name} (${it.id})", now) }

            if (existing == null) {
                insertGenre(genre.copy(updatedAt = now, deletedAt = null, dirty = true))
            } else {
                updateGenreDetails(genre.id, genre.name, isCustom = false, now = now)
            }

            duplicate?.let {
                moveBooksToGenre(fromId = it.id, toId = genre.id, now = now)
                tombstoneGenre(it.id, now)
            }
        }
        markCustomGenres(catalog.map { it.id }, now)
    }

    // endregion
}
