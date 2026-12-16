package com.bc.model.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.bc.model.repository.BookRepository
import com.bc.model.repository.IBookRepository
import com.bc.model.repository.auth.AuthRepository
import com.bc.model.repository.auth.IAuthRepository
import com.bc.model.repository.game.GameRepository
import com.bc.model.repository.game.IGameRepository
import com.bc.model.repository.recommendation.IRecommendationRepository
import com.bc.model.repository.recommendation.RecommendationRepository
import com.bc.model.repository.session.IReadingSessionRepository
import com.bc.model.repository.session.ReadingSessionRepository
import com.bc.model.repository.settings.ISettingsRepository
import com.bc.model.repository.settings.SettingsRepository
import com.bc.model.repository.settings.settingsDataStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindBookRepository(
        implementation: BookRepository,
    ): IBookRepository

    @Binds
    @Singleton
    abstract fun bindRecommendationBookRepository(
        implementation: RecommendationRepository,
    ): IRecommendationRepository

    @Binds
    @Singleton
    abstract fun bindReadingSessionRepository(implementation: ReadingSessionRepository): IReadingSessionRepository

    @Binds
    abstract fun bindGameRepository(implementation: GameRepository): IGameRepository

    @Binds
    abstract fun bindAuthRepository(implementation: AuthRepository): IAuthRepository

    @Binds
    abstract fun bindSettingsRepository(impl: SettingsRepository): ISettingsRepository

    companion object {
        @Provides
        @Singleton
        fun provideSettingsDataStore(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> = context.settingsDataStore

        @Provides
        fun provideClock(): Clock = Clock.systemUTC()
    }
}