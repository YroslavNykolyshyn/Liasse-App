package di

import android.content.Context
import androidx.room.Room
import com.liasse.mobile.database.BookDao
import com.liasse.mobile.database.BookDatabase
import com.liasse.mobile.database.genre.BookGenreDao
import com.liasse.mobile.database.session.ReadingSessionDao
import com.liasse.mobile.database.stats.AchievementDao
import com.liasse.mobile.database.stats.ReadingGoalDao
import com.liasse.mobile.database.sync.SyncDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): BookDatabase {
        return Room.databaseBuilder(
            context,
            BookDatabase::class.java,
            "books.db"
        ).build()
    }

    @Provides
    fun provideBookDao(
        database: BookDatabase
    ): BookDao = database.bookDao()

    @Provides
    fun provideBookGenreDao(
        database: BookDatabase
    ): BookGenreDao = database.bookGenreDao()

    @Provides
    fun provideReadingSessionDao(database: BookDatabase): ReadingSessionDao =
        database.readingSessionDao()

    @Provides
    fun provideSyncDao(database: BookDatabase): SyncDao = database.syncDao()

    @Provides
    fun provideReadingGoalDao(database: BookDatabase): ReadingGoalDao = database.readingGoalDao()

    @Provides
    fun provideAchievementDao(database: BookDatabase): AchievementDao = database.achievementDao()
}
