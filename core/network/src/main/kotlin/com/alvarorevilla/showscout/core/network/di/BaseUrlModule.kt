package com.alvarorevilla.showscout.core.network.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** No key; about 20 calls per 10 s per IP, HTTP 429 beyond that. */
private const val TVMAZE_BASE_URL = "https://api.tvmaze.com/"

@Module
@InstallIn(SingletonComponent::class)
object BaseUrlModule {
    @Provides
    @BaseUrl
    fun provideBaseUrl(): String = TVMAZE_BASE_URL
}
