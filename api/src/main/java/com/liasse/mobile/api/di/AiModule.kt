package com.liasse.mobile.api.di

import com.liasse.mobile.api.cloud.ai.CoverRecognitionDataSource
import com.liasse.mobile.api.cloud.ai.SupabaseCoverRecognitionDataSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class AiModule {
    @Binds
    abstract fun bindCoverRecognitionDataSource(impl: SupabaseCoverRecognitionDataSource): CoverRecognitionDataSource
}
