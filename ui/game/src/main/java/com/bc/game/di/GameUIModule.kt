package com.bc.game.di

import com.bc.core.navigation.BookFlight
import com.bc.core.navigation.EntryProviderInstaller
import com.bc.game.BookFlightRouter
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
class GameUIModule {
    @IntoSet
    @Provides
    fun provideEntryProviderInstaller(): EntryProviderInstaller = {
        entry<BookFlight> {
            BookFlightRouter()
        }
    }
}
