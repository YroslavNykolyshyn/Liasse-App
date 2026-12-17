package com.liasse.mobile.sync.di

import com.liasse.mobile.model.repository.sync.ISyncController
import com.liasse.mobile.sync.SyncController
import com.liasse.mobile.sync.schedule.SyncScheduler
import com.liasse.mobile.sync.schedule.WorkManagerSyncScheduler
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
