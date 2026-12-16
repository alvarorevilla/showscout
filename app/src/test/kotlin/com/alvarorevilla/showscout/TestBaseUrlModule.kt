package com.alvarorevilla.showscout

import com.alvarorevilla.showscout.core.network.di.BaseUrl
import com.alvarorevilla.showscout.core.network.di.BaseUrlModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest

private const val ROOT_PATH = "/"
private const val EMPTY_LIST = "[]"

/** Replaces only the base URL, with a local server answering an empty list: no live API. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [BaseUrlModule::class])
internal object TestBaseUrlModule {

    /** Started on first use and shared by the test JVM; a test that needs answers uses its own. */
    private val server by lazy {
        MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse =
                    MockResponse.Builder().body(EMPTY_LIST).build()
            }
            start()
        }
    }

    @Provides
    @BaseUrl
    fun provideBaseUrl(): String = server.url(ROOT_PATH).toString()
}
