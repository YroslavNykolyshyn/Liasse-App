package com.bc.preferences.di

import com.bc.core.navigation.EntryProviderInstaller
import com.bc.core.navigation.Preferences
import com.bc.preferences.PreferencesRouter
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
class PreferencesUIModule {
    @IntoSet
    @Provides
    fun provideEntryProviderInstaller(): EntryProviderInstaller = {
        entry<Preferences> {
            PreferencesRouter()
        }
    }
}