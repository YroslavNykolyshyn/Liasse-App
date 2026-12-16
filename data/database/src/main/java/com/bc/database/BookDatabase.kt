package com.bc.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.bc.database.genre.BookGenreDao
import com.bc.database.genre.BookGenreEntity
import com.bc.database.session.ReadingSessionDao
import com.bc.database.session.ReadingSessionEntity
import com.bc.database.sync.SyncDao
import com.bc.database.sync.SyncMetaEntity

@Database(
    entities = [BookEntity::class, BookGenreEntity::class, ReadingSessionEntity::class, SyncMetaEntity::class], version = 1, exportSchema = true
)
abstract class BookDatabase : RoomDatabase() {

    abstract fun bookDao(): BookDao
    abstract fun bookGenreDao(): BookGenreDao

    abstract fun readingSessionDao(): ReadingSessionDao

    abstract fun syncDao(): SyncDao
}