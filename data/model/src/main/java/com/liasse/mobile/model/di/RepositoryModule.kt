package com.liasse.mobile.model.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.liasse.mobile.model.repository.BookRepository
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.model.repository.auth.AuthRepository
import com.liasse.mobile.model.repository.auth.IAuthRepository
import com.liasse.mobile.model.repository.cover.CoverBookRepository
import com.liasse.mobile.model.repository.cover.ICoverBookRepository
import com.liasse.mobile.model.repository.game.GameRepository
import com.liasse.mobile.model.repository.game.IGameRepository
import com.liasse.mobile.model.repository.goodreads.GoodreadsImportRepository
import com.liasse.mobile.model.repository.goodreads.IGoodreadsImportRepository
import com.liasse.mobile.model.repository.isbn.IIsbnBookRepository
import com.liasse.mobile.model.repository.isbn.IsbnBookRepository
import com.liasse.mobile.model.repository.recommendation.IRecommendationRepository
import com.liasse.mobile.model.repository.recommendation.RecommendationRepository
import com.liasse.mobile.model.repository.session.IReadingSessionRepository
import com.liasse.mobile.model.repository.session.ReadingSessionRepository
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.model.repository.settings.SettingsRepository
import com.liasse.mobile.model.repository.settings.settingsDataStore
import com.liasse.mobile.model.repository.stats.AchievementRepository
import com.liasse.mobile.model.repository.stats.IAchievementRepository
import com.liasse.mobile.model.repository.stats.IReadingGoalRepository
import com.liasse.mobile.model.repository.stats.IReadingStatsRepository
import com.liasse.mobile.model.repository.stats.ReadingGoalRepository
import com.liasse.mobile.model.repository.stats.ReadingStatsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindBookRepository(implementation: BookRepository): IBookRepository

    @Binds
    @Singleton
    abstract fun bindRecommendationBookRepository(implementation: RecommendationRepository): IRecommendationRepository

    @Binds
    abstract fun bindIsbnBookRepository(implementation: IsbnBookRepository): IIsbnBookRepository

    @Binds
    abstract fun bindCoverBookRepository(implementation: CoverBookRepository): ICoverBookRepository

    @Binds
    abstract fun bindGoodreadsImportRepository(implementation: GoodreadsImportRepository): IGoodreadsImportRepository

    @Binds
    @Singleton
    abstract fun bindReadingSessionRepository(implementation: ReadingSessionRepository): IReadingSessionRepository

    @Binds
    abstract fun bindGameRepository(implementation: GameRepository): IGameRepository

    @Binds
    abstract fun bindAuthRepository(implementation: AuthRepository): IAuthRepository

    @Binds
    abstract fun bindSettingsRepository(impl: SettingsRepository): ISettingsRepository

    @Binds
    abstract fun bindReadingStatsRepository(implementation: ReadingStatsRepository): IReadingStatsRepository

    @Binds
    abstract fun bindReadingGoalRepository(implementation: ReadingGoalRepository): IReadingGoalRepository

    @Binds
    abstract fun bindAchievementRepository(implementation: AchievementRepository): IAchievementRepository

    companion object {
        @Provides
        @Singleton
        fun provideSettingsDataStore(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> = context.settingsDataStore
    }
}
