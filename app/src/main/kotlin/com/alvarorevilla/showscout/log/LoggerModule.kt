package com.alvarorevilla.showscout.log

import com.alvarorevilla.showscout.BuildConfig
import com.alvarorevilla.showscout.core.common.log.Logger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Binds the [Logger] port in `:app`, the only module that knows the build type (Logcat in debug,
 * nothing in release). Stateless, so not scoped.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object LoggerModule {
    @Provides
    fun provideLogger(): Logger = if (BuildConfig.DEBUG) LogcatLogger() else NoOpLogger
}
