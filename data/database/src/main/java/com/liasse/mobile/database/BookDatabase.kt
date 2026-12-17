package com.liasse.mobile.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.liasse.mobile.database.genre.BookGenreDao
import com.liasse.mobile.database.genre.BookGenreEntity
import com.liasse.mobile.database.session.ReadingSessionDao
import com.liasse.mobile.database.session.ReadingSessionEntity
import com.liasse.mobile.database.stats.AchievementDao
import com.liasse.mobile.database.stats.AchievementEntity
import com.liasse.mobile.database.stats.ReadingGoalDao
import com.liasse.mobile.database.stats.ReadingGoalEntity
import com.liasse.mobile.database.sync.SyncDao
import com.liasse.mobile.database.sync.SyncMetaEntity

@Database(
    entities = [
        BookEntity::class,
        BookGenreEntity::class,
        ReadingSessionEntity::class,
        SyncMetaEntity::class,
        ReadingGoalEntity::class,
        AchievementEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class BookDatabase : RoomDatabase() {

    abstract fun bookDao(): BookDao
    abstract fun bookGenreDao(): BookGenreDao

    abstract fun readingSessionDao(): ReadingSessionDao

    abstract fun syncDao(): SyncDao

    abstract fun readingGoalDao(): ReadingGoalDao

    abstract fun achievementDao(): AchievementDao
}