package com.alvarorevilla.showscout.core.architecture.data.di

import com.alvarorevilla.showscout.core.architecture.data.cache.ElapsedRealtimeTimeSource
import com.alvarorevilla.showscout.core.common.dispatchers.AppDispatchers
import com.alvarorevilla.showscout.core.common.dispatchers.DefaultAppDispatchers
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlin.time.TimeSource

@Module
@InstallIn(SingletonComponent::class)
internal interface CoreDataModule {

    @Binds
    fun bindAppDispatchers(impl: DefaultAppDispatchers): AppDispatchers

    companion object {
        @Provides
        fun provideTimeSource(): TimeSource.WithComparableMarks = ElapsedRealtimeTimeSource
    }
}
