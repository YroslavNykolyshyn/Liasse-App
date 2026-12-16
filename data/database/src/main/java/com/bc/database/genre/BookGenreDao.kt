package com.bc.database.genre

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Genre reads. Genre writes live in [com.bc.database.BookDao], because they touch books too. */
@Dao
interface BookGenreDao {

    @Query("SELECT * FROM book_genres WHERE deletedAt IS NULL ORDER BY name COLLATE NOCASE ASC")
    fun observeGenres(): Flow<List<BookGenreEntity>>
}
