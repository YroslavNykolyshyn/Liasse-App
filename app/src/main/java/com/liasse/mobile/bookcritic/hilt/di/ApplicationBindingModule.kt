package com.liasse.mobile.bookcritic.hilt.di

import com.liasse.mobile.sharedapp.network.INetworkMonitor
import com.liasse.mobile.bookcritic.utils.NetworkMonitor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ApplicationBindingModule {

    @Binds
    abstract fun bindNetworkMonitor(impl: NetworkMonitor): INetworkMonitor
}