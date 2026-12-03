package com.alvarorevilla.showscout.core.network.di

import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.network.monitor.ConnectivityManagerNetworkMonitor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Exposes the Android monitor behind the pure-Kotlin contract used by ViewModels. */
@Module
@InstallIn(SingletonComponent::class)
internal interface NetworkMonitorModule {
    @Binds
    fun bindNetworkMonitor(impl: ConnectivityManagerNetworkMonitor): NetworkMonitor
}
