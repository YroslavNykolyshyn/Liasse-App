package com.liasse.mobile.database.genre

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookGenreDao {
    @Query("SELECT * FROM book_genres WHERE deletedAt IS NULL ORDER BY name COLLATE NOCASE ASC")
    fun observeGenres(): Flow<List<BookGenreEntity>>
}
