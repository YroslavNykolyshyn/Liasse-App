package di

import android.content.Context
import androidx.room.Room
import com.bc.database.BookDao
import com.bc.database.BookDatabase
import com.bc.database.genre.BookGenreDao
import com.bc.database.session.ReadingSessionDao
import com.bc.database.sync.SyncDao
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
}
