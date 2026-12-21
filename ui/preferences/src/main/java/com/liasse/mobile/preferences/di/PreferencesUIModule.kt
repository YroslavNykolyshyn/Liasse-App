package com.liasse.mobile.preferences.di

import com.liasse.mobile.core.navigation.EntryProviderInstaller
import com.liasse.mobile.core.navigation.Preferences
import com.liasse.mobile.preferences.PreferencesRouter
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
