package com.bc.bookcritic.hilt.di

import com.bc.sharedapp.logger.ILogger
import com.bc.sharedapp.logger.LogcatLogger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LoggerModule {

    @Provides
    @Singleton
    fun provideLogger(): ILogger = LogcatLogger()
}
