package com.alvarorevilla.showscout

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.request.ImageRequest
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Coil uses the app's single `OkHttpClient` (decision "Coil and OkHttp"). Observable proof: after
 * an image request, the connection lives in the pool of the client Hilt injected into the real
 * application. With Coil's own client that pool would stay empty.
 */
@OptIn(DelicateCoilApi::class)
@RunWith(AndroidJUnit4::class)
class ImageLoaderTest {

    private val server = MockWebServer()

    /** Coil's image loader is a process-wide singleton: built here from this test's application. */
    @Before
    fun setUp() = SingletonImageLoader.reset()

    @After
    fun tearDown() {
        server.close()
        SingletonImageLoader.reset()
    }

    @Test
    fun `GIVEN a poster url WHEN Coil loads it THEN the request goes through the app's client`() {
        // Given
        server.start()
        server.enqueue(MockResponse.Builder().body(NOT_AN_IMAGE).build())
        val app = ApplicationProvider.getApplicationContext<ShowScoutApplication>()
        val request = ImageRequest.Builder(app).data(server.url(POSTER_PATH).toString()).build()

        // When: decoding fails (not an image); only the transport matters here. runBlocking, not
        // runTest: Coil works on its own dispatchers, which virtual time does not wait for.
        runBlocking { SingletonImageLoader.get(app).execute(request) }

        // Then
        assertEquals(1, server.requestCount)
        assertTrue(app.okHttpClient.get().connectionPool.connectionCount() > 0)
    }

    private companion object {
        const val NOT_AN_IMAGE = "x"
        const val POSTER_PATH = "/poster.jpg"
    }
}
