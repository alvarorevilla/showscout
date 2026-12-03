package com.alvarorevilla.showscout.core.network.di

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.After
import org.junit.Before
import org.junit.Test
import retrofit2.create
import retrofit2.http.GET

/** Spec A1–A2: the stack the module builds talks to the base URL, decodes leniently, logs in debug only. */
class NetworkModuleTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    @Test
    fun `GIVEN JSON with an unknown field WHEN a service calls the base URL THEN the body decodes`() =
        runTest {
            // Given
            server.enqueue(MockResponse.Builder().body(BODY_WITH_UNKNOWN_FIELD).build())
            val retrofit = NetworkModule.provideRetrofit(
                baseUrl = server.url(ROOT).toString(),
                client = buildOkHttpClient(isDebug = false),
                json = NetworkModule.provideJson()
            )

            // When
            val payload = retrofit.create<TestApi>().get()

            // Then
            assertEquals(TestPayload(NAME), payload)
            assertEquals(ENCODED_PATH, server.takeRequest().url.encodedPath)
        }

    @Test
    fun `GIVEN a debug build WHEN the client is built THEN it logs at BASIC level`() {
        // When
        val client = buildOkHttpClient(isDebug = true)

        // Then
        val logging = client.interceptors.filterIsInstance<HttpLoggingInterceptor>().single()
        assertEquals(HttpLoggingInterceptor.Level.BASIC, logging.level)
    }

    @Test
    fun `GIVEN the client WHEN built THEN it keeps OkHttp default timeouts`() {
        // When
        val client = buildOkHttpClient(isDebug = false)

        // Then: owner decision, the same defaults as Now in Android
        assertEquals(DEFAULT_TIMEOUT_MS, client.connectTimeoutMillis)
        assertEquals(DEFAULT_TIMEOUT_MS, client.readTimeoutMillis)
        assertEquals(DEFAULT_TIMEOUT_MS, client.writeTimeoutMillis)
        assertEquals(NO_CALL_TIMEOUT, client.callTimeoutMillis)
    }

    @Test
    fun `GIVEN a release build WHEN the client is built THEN it has no interceptor`() {
        // When
        val client = buildOkHttpClient(isDebug = false)

        // Then
        assertTrue(client.interceptors.isEmpty())
    }

    private interface TestApi {
        @GET(PATH)
        suspend fun get(): TestPayload
    }

    @Serializable
    private data class TestPayload(val name: String)

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 10_000
        const val NO_CALL_TIMEOUT = 0
        const val ROOT = "/"
        const val PATH = "shows"
        const val ENCODED_PATH = "/shows"
        const val NAME = "Girls"
        const val BODY_WITH_UNKNOWN_FIELD = """{"name":"Girls","unknownField":true}"""
    }
}
