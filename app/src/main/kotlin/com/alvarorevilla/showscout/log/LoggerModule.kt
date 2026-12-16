package com.alvarorevilla.showscout.log

import com.alvarorevilla.showscout.BuildConfig
import com.alvarorevilla.showscout.core.common.log.Logger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** In `:app`, the only module that knows the build type. See decision "Logger binding". */
@Module
@InstallIn(SingletonComponent::class)
internal object LoggerModule {
    @Provides
    fun provideLogger(): Logger = loggerFor(isDebug = BuildConfig.DEBUG)
}

/** Nothing in release, so no user query reaches a release log. */
internal fun loggerFor(isDebug: Boolean): Logger = if (isDebug) LogcatLogger() else NoOpLogger
