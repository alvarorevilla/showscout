package com.alvarorevilla.showscout.core.network.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Public TVMaze API: no key, ~20 calls / 10 s per IP (HTTP 429 beyond that). */
private const val TVMAZE_BASE_URL = "https://api.tvmaze.com/"

/** Replaced in E2E by a `@TestInstallIn` module that returns the MockWebServer URL. */
@Module
@InstallIn(SingletonComponent::class)
public object BaseUrlModule {
    @Provides
    @BaseUrl
    public fun provideBaseUrl(): String = TVMAZE_BASE_URL
}
