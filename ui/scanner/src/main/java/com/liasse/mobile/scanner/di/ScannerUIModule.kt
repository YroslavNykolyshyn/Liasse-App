package com.liasse.mobile.scanner.di

import com.liasse.mobile.core.navigation.EntryProviderInstaller
import com.liasse.mobile.core.navigation.ScanIsbn
import com.liasse.mobile.scanner.ScanIsbnRouter
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
class ScannerUIModule {
    @IntoSet
    @Provides
    fun provideEntryProviderInstaller(): EntryProviderInstaller = {
        entry<ScanIsbn> { data ->
            ScanIsbnRouter(data = data)
        }
    }
}
