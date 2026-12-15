package com.alvarorevilla.showscout.core.network.di

import javax.inject.Qualifier

/** The API base URL. Its own binding so E2E tests replace it with a MockWebServer URL. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class BaseUrl
