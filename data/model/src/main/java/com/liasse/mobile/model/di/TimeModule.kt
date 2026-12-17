package com.liasse.mobile.model.di

import com.liasse.mobile.model.time.ITimeSource
import com.liasse.mobile.model.time.SystemTimeSource
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
abstract class TimeModule {

    @Binds
    abstract fun bindTimeSource(implementation: SystemTimeSource): ITimeSource

    companion object {
        @Provides
        fun provideClock(): Clock = Clock.systemUTC()
    }
}
