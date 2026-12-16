package com.bc.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.bc.database.genre.BookGenreEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM book WHERE id = :id")
    suspend fun getBookById(id: String): BookWithGenre?

    @Upsert
    suspend fun insertBook(bookEntity: BookEntity)

    @Update
    suspend fun updateBook(bookEntity: BookEntity)

    @Query("DELETE FROM book WHERE id = :id")
    suspend fun deleteBook(id: String)

    @Query("DELETE FROM book")
    suspend fun deleteAllBooks()

    @Query("SELECT COUNT(*) FROM book WHERE status = :status")
    fun observeBookCount(status: String): Flow<Int>

    @Query("""
    UPDATE book
    SET favorite = NOT favorite
    WHERE id = :bookId
""")
    suspend fun toggleFavorite(bookId: String): Int

    @Query("SELECT * FROM book WHERE status = :status")
    fun observeBooksByStatus(status: String): Flow<List<BookWithGenre>>

    @Query("SELECT * FROM book_genres WHERE id = :id LIMIT 1")
    suspend fun getGenreById(id: String): BookGenreEntity?

    @Query("SELECT * FROM book_genres WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun getGenreByName(name: String): BookGenreEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGenre(genre: BookGenreEntity)

    @Query("UPDATE book_genres SET name = :name, isCustom = :isCustom WHERE id = :id")
    suspend fun updateGenreDetails(id: String, name: String, isCustom: Boolean)

    @Query("UPDATE book_genres SET name = :name WHERE id = :id")
    suspend fun renameGenre(id: String, name: String)

    @Query("UPDATE book SET genreId = :toId WHERE genreId = :fromId")
    suspend fun moveBooksToGenre(fromId: String, toId: String)

    @Query("DELETE FROM book_genres WHERE id = :id")
    suspend fun deleteGenreById(id: String)

    @Query("UPDATE book_genres SET isCustom = 1 WHERE id NOT IN (:predefinedIds) AND isCustom = 0")
    suspend fun markCustomGenres(predefinedIds: List<String>)

    /**
     * Brings genre rows in line with [catalog], the built-in genres. Safe to run on every start.
     *
     * - Rows of built-in genres get the right name and are marked as not custom.
     * - Genres in [seedIds] are added if missing.
     * - A genre the user created with the same name as a built-in one is merged into it:
     *   its books move over and the duplicate is removed.
     * - Every other genre is marked as custom.
     */
    @Transaction
    suspend fun syncBuiltInGenres(catalog: List<BookGenreEntity>, seedIds: Set<String>) {
        for (genre in catalog) {
            val existing = getGenreById(genre.id)
            if (existing == null && genre.id !in seedIds) continue

            val duplicate = getGenreByName(genre.name)?.takeIf { it.id != genre.id }
            // Free the name first, because genre names are unique.
            duplicate?.let { renameGenre(it.id, "${it.name} (${it.id})") }

            if (existing == null) insertGenre(genre) else updateGenreDetails(genre.id, genre.name, isCustom = false)

            duplicate?.let {
                moveBooksToGenre(fromId = it.id, toId = genre.id)
                deleteGenreById(it.id)
            }
        }
        markCustomGenres(catalog.map { it.id })
    }

    @Query(
        """
    UPDATE book
    SET status = :status,
        startedDate = :startedDate,
        currentPage = COALESCE(currentPage, 0)
    WHERE id = :id
    """
    )
    suspend fun markAsReading(id: String, status: String, startedDate: Long)

    @Query(
        """
    UPDATE book
    SET status = :status,
        startedDate = null
    WHERE id = :id
    """
    )
    suspend fun moveToShelf(id: String, status: String)

    @Query("SELECT coverPath FROM book WHERE id = :id")
    suspend fun getCoverPath(id: String): String?

    @Query("""UPDATE book SET currentPage =
          MAX(0, MIN(COALESCE(currentPage, 0) + :delta, COALESCE(totalPages, COALESCE(currentPage, 0) + :delta)))
          WHERE id = :id""")
    suspend fun changeCurrentPage(id: String, delta: Long)

    @Query("UPDATE book SET currentPage = :page WHERE id = :id")
    suspend fun updateCurrentPage(id: String, page: Long)

    @Query("""UPDATE book SET currentPage =
          MAX(0, MIN(:page, COALESCE(totalPages, :page)))
          WHERE id = :id""")
    suspend fun setCurrentPageClamped(id: String, page: Long)

    @Transaction
    suspend fun insertBookEnsuringGenre(book: BookEntity, genre: BookGenreEntity?) {
        val genreId = genre?.let { g ->
            getGenreById(g.id)?.id              // already there
                ?: getGenreByName(g.name)?.id   // same name under another id: reuse that row
                ?: run { insertGenre(g); g.id } // genuinely new
        }
        insertBook(book.copy(genreId = genreId))
    }
}