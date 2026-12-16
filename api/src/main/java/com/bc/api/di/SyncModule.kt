package com.bc.api.di

import com.bc.api.cloud.sync.RemoteSyncDataSource
import com.bc.api.cloud.sync.SupabaseSyncDataSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {

    @Binds
    abstract fun bindRemoteSyncDataSource(impl: SupabaseSyncDataSource): RemoteSyncDataSource
}
