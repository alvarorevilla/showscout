package com.alvarorevilla.showscout.core.architecture.data.di

import com.alvarorevilla.showscout.core.common.dispatchers.AppDispatchers
import com.alvarorevilla.showscout.core.common.dispatchers.DefaultAppDispatchers
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlin.time.TimeSource

/**
 * Core bindings used by every data module: production dispatchers and the monotonic clock that
 * drives cache TTLs. Tests replace both (`TestAppDispatchers`, `TestTimeSource`).
 */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class CoreDataModule {

    @Binds
    abstract fun bindAppDispatchers(impl: DefaultAppDispatchers): AppDispatchers

    companion object {
        /** Monotonic: immune to the user changing the device clock. */
        @Provides
        fun provideTimeSource(): TimeSource.WithComparableMarks = TimeSource.Monotonic
    }
}
