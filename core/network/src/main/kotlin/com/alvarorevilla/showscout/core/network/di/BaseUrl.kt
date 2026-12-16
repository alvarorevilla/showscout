package com.alvarorevilla.showscout.core.network.di

import javax.inject.Qualifier

/** The API base URL, a binding of its own so E2E tests point it at MockWebServer. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class BaseUrl
