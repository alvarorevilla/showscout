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
    fun provideLogger(): Logger = loggerFor(isDebug = BuildConfig.DEBUG)
}

/** Logcat in debug builds; nothing in release, so no user query reaches a release log. */
internal fun loggerFor(isDebug: Boolean): Logger = if (isDebug) LogcatLogger() else NoOpLogger
