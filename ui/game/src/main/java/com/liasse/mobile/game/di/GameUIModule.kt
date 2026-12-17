package com.liasse.mobile.game.di

import com.liasse.mobile.core.navigation.BookFlight
import com.liasse.mobile.core.navigation.EntryProviderInstaller
import com.liasse.mobile.game.BookFlightRouter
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
