package com.alvarorevilla.showscout.e2e

import com.alvarorevilla.showscout.core.network.di.BaseUrl
import com.alvarorevilla.showscout.core.network.di.BaseUrlModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn

private const val ROOT_PATH = "/"
private const val NO_SERVER = "MockWebServerRule must run before the activity (rule order 1)"

/** Replaces only the base URL: every other binding of the app stays real. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [BaseUrlModule::class])
internal object TestBaseUrlModule {
    @Provides
    @BaseUrl
    fun provideBaseUrl(): String = checkNotNull(MockWebServerRule.current) {
        NO_SERVER
    }.server.url(ROOT_PATH).toString()
}
