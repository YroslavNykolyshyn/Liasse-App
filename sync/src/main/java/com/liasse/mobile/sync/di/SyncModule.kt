package com.liasse.mobile.sync.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
object SyncModule {

    @Provides
    fun provideClock(): Clock = Clock.systemUTC()
}
