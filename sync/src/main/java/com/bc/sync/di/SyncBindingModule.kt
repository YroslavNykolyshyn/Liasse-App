package com.bc.sync.di

import com.bc.model.repository.sync.ISyncController
import com.bc.sync.SyncController
import com.bc.sync.schedule.SyncScheduler
import com.bc.sync.schedule.WorkManagerSyncScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncBindingModule {

    @Binds
    abstract fun bindSyncScheduler(impl: WorkManagerSyncScheduler): SyncScheduler

    @Binds
    abstract fun bindSyncController(impl: SyncController): ISyncController
}
