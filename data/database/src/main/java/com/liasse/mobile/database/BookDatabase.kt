package com.liasse.mobile.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.liasse.mobile.database.genre.BookGenreDao
import com.liasse.mobile.database.genre.BookGenreEntity
import com.liasse.mobile.database.session.ReadingSessionDao
import com.liasse.mobile.database.session.ReadingSessionEntity
import com.liasse.mobile.database.sync.SyncDao
import com.liasse.mobile.database.sync.SyncMetaEntity

@Database(
    entities = [BookEntity::class, BookGenreEntity::class, ReadingSessionEntity::class, SyncMetaEntity::class], version = 1, exportSchema = true
)
abstract class BookDatabase : RoomDatabase() {

    abstract fun bookDao(): BookDao
    abstract fun bookGenreDao(): BookGenreDao

    abstract fun readingSessionDao(): ReadingSessionDao

    abstract fun syncDao(): SyncDao
}