package com.liasse.mobile.di

import com.liasse.mobile.sharedapp.lifecycle.IAppLifecycle
import com.liasse.mobile.sharedapp.network.INetworkMonitor
import com.liasse.mobile.utils.AppLifecycleMonitor
import com.liasse.mobile.utils.NetworkMonitor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ApplicationBindingModule {

    @Binds
    abstract fun bindNetworkMonitor(impl: NetworkMonitor): INetworkMonitor

    @Binds
    abstract fun bindAppLifecycle(impl: AppLifecycleMonitor): IAppLifecycle
}
