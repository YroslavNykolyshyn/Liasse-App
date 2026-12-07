package com.bc.preferences.di

import com.bc.core.navigation.EntryProviderInstaller
import com.bc.core.navigation.INavigation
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
    fun provideEntryProviderInstaller(
        navigation: INavigation,
    ): EntryProviderInstaller = {
        entry<Preferences> {
            val openUri = navigation.openUri()
            PreferencesRouter(
                onNavigateToPrivacy = { openUri("https://github.com/YroslavNykolyshyn/BookCritic/pulls") },
                onNavigateToAbout = { openUri("https://github.com/YroslavNykolyshyn/BookCritic/pulls") },
            )
        }
    }
}