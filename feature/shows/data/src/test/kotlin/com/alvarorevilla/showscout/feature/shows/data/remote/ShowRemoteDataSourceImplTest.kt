package com.alvarorevilla.showscout.feature.shows.data.remote

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.network.json.NetworkJson
import com.alvarorevilla.showscout.core.testing.RecordingLogger
import com.alvarorevilla.showscout.core.testing.TestAppDispatchers
import com.alvarorevilla.showscout.feature.shows.data.TvMazeFixtures
import com.alvarorevilla.showscout.feature.shows.data.fixture
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create

/** The real HTTP stack against MockWebServer, with real TVMaze responses. */
@RunWith(AndroidJUnit4::class)
class ShowRemoteDataSourceImplTest {

    private val server = MockWebServer()
    private val logger = RecordingLogger()
    private lateinit var dataSource: ShowRemoteDataSourceImpl

    /** HTTP calls OkHttp reports as cancelled. */
    private val cancelledCalls = AtomicInteger()
    private val client = OkHttpClient.Builder()
        .eventListener(
            object : EventListener() {
                override fun canceled(call: Call) {
                    cancelledCalls.incrementAndGet()
                }
            }
        )
        .build()

    @Before
    fun setUp() {
        server.start()
        dataSource = ShowRemoteDataSourceImpl(
            api = apiWith(client),
            dispatchers = TestAppDispatchers(UnconfinedTestDispatcher()),
            logger = logger
        )
    }

    @After
    fun tearDown() = server.close()

    /** The real Retrofit API over [httpClient], pointed at the mock server. */
    private fun apiWith(httpClient: OkHttpClient) = Retrofit.Builder()
        .baseUrl(server.url(ROOT))
        .client(httpClient)
        .addConverterFactory(NetworkJson.asConverterFactory(JSON.toMediaType()))
        .build()
        .create<TvMazeApi>()

    @Test
    fun `GIVEN the real from response WHEN searching THEN ten shows and the expected request`() =
        runTest {
            // Given
            server.enqueue(ok(fixture(TvMazeFixtures.SEARCH_FROM)))

            // When
            val result = dataSource.searchShows(QUERY)

            // Then
            val shows = assertIs<Outcome.Success<List<Show>>>(result).value
            assertEquals(FROM_IDS, shows.map(Show::id))
            assertEquals(SEARCH_TARGET, server.takeRequest().target)
        }

    @Test
    fun `GIVEN a held response WHEN the search is cancelled THEN the HTTP call is cancelled too`() =
        runTest {
            // Given: the server holds the answer; only the test can release it
            val release = CountDownLatch(1)
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    release.await(HELD_ANSWER_MAX_S, TimeUnit.SECONDS)
                    return ok(EMPTY_LIST)
                }
            }
            val search = launch { dataSource.searchShows(QUERY) }
            try {
                runCurrent()
                // OkHttp runs on its own threads: wait for the request on a real thread, not
                // virtual time.
                val arrived =
                    withContext(Dispatchers.IO) {
                        server.takeRequest(WAIT_MS, TimeUnit.MILLISECONDS)
                    }
                assertNotNull(arrived)

                // When: a newer query cancels this search (flatMapLatest does exactly this)
                search.cancelAndJoin()
            } finally {
                release.countDown()
            }

            // Then: not only the result is dropped, the request itself is cut
            assertTrue(search.isCancelled)
            assertEquals(1, cancelledCalls.get())
        }

    @Test
    fun `GIVEN special characters WHEN searching THEN the query arrives URL-encoded`() = runTest {
        // Given
        server.enqueue(ok(EMPTY_LIST))
        server.enqueue(ok(EMPTY_LIST))

        // When
        dataSource.searchShows(LAW_AND_ORDER)
        dataSource.searchShows(EMOJI_QUERY)

        // Then
        assertEquals(LAW_AND_ORDER_TARGET, server.takeRequest().target)
        assertEquals(EMOJI_TARGET, server.takeRequest().target)
    }

    @Test
    fun `GIVEN invalid items in the list WHEN searching THEN only the valid shows`() = runTest {
        // Given
        server.enqueue(ok(fixture(TvMazeFixtures.SEARCH_WITH_INVALID_ITEMS)))

        // When
        val result = dataSource.searchShows(QUERY)

        // Then
        val shows = assertIs<Outcome.Success<List<Show>>>(result).value
        assertEquals(VALID_IDS_IN_INVALID_FIXTURE, shows.map(Show::id))
    }

    @Test
    fun `GIVEN invalid items in the list WHEN searching THEN one warning with the dropped count`() =
        runTest {
            // Given
            server.enqueue(ok(fixture(TvMazeFixtures.SEARCH_WITH_INVALID_ITEMS)))

            // When
            dataSource.searchShows(QUERY)

            // Then
            assertEquals(listOf(DROPPED_3_OF_5), logger.warnings.map { it.message })
        }

    @Test
    fun `GIVEN only valid items WHEN searching THEN nothing is logged`() = runTest {
        // Given
        server.enqueue(ok(fixture(TvMazeFixtures.SEARCH_FROM)))

        // When
        dataSource.searchShows(QUERY)

        // Then
        assertEquals(emptyList(), logger.warnings)
    }

    @Test
    fun `GIVEN an invalid item in the index WHEN loading it THEN only the valid shows`() = runTest {
        // Given
        server.enqueue(ok(INDEX_WITH_INVALID_ITEM))

        // When
        val result = dataSource.getShowIndex()

        // Then
        val shows = assertIs<Outcome.Success<List<Show>>>(result).value
        assertEquals(listOf(SHOW_ID), shows.map(Show::id))
    }

    @Test
    fun `GIVEN an invalid item in the index WHEN loading it THEN one warning`() = runTest {
        // Given
        server.enqueue(ok(INDEX_WITH_INVALID_ITEM))

        // When
        dataSource.getShowIndex()

        // Then
        assertEquals(listOf(DROPPED_1_OF_2), logger.warnings.map { it.message })
    }

    @Test
    fun `GIVEN an empty answer WHEN searching THEN an empty list`() = runTest {
        // Given
        server.enqueue(ok(EMPTY_LIST))

        // When
        val result = dataSource.searchShows(QUERY)

        // Then
        assertEquals(Outcome.Success(emptyList()), result)
    }

    @Test
    fun `GIVEN an id twice in the answer WHEN searching THEN once, the first copy, in order`() =
        runTest {
            // Given: FROM, another show, then a second copy of FROM's id with other fields
            server.enqueue(ok(SEARCH_WITH_REPEATED_ID))

            // When
            val result = dataSource.searchShows(QUERY)

            // Then
            val shows = assertIs<Outcome.Success<List<Show>>>(result).value
            assertEquals(FIRST_COPIES, shows.map { show -> show.id to show.name })
        }

    @Test
    fun `GIVEN an id twice in the index WHEN loading it THEN once, the first copy, in order`() =
        runTest {
            // Given: FROM, another show, then a second copy of FROM's id with other fields
            server.enqueue(ok(INDEX_WITH_REPEATED_ID))

            // When
            val result = dataSource.getShowIndex()

            // Then
            val shows = assertIs<Outcome.Success<List<Show>>>(result).value
            assertEquals(FIRST_COPIES, shows.map { show -> show.id to show.name })
        }

    @Test
    fun `GIVEN HTTP 429 WHEN searching THEN RateLimited`() = runTest {
        // Given
        server.enqueue(MockResponse.Builder().code(TOO_MANY_REQUESTS).build())

        // When
        val result = dataSource.searchShows(QUERY)

        // Then
        assertEquals(Outcome.Failure(DataError.RateLimited), result)
    }

    @Test
    fun `GIVEN the real detail WHEN getting show 54723 THEN mapped and the expected request`() =
        runTest {
            // Given
            server.enqueue(ok(fixture(TvMazeFixtures.SHOW_54723)))

            // When
            val result = dataSource.getShowById(SHOW_ID)

            // Then
            val show = assertIs<Outcome.Success<Show>>(result).value
            assertEquals(SHOW_ID, show.id)
            assertEquals(SHOW_NAME, show.name)
            assertEquals(DETAIL_TARGET, server.takeRequest().target)
        }

    @Test
    fun `GIVEN HTTP 404 WHEN getting a show THEN NotFound`() = runTest {
        // Given
        server.enqueue(MockResponse.Builder().code(NOT_FOUND).build())

        // When
        val result = dataSource.getShowById(SHOW_ID)

        // Then
        assertEquals(Outcome.Failure(DataError.NotFound), result)
    }

    @Test
    fun `GIVEN a detail without a name WHEN getting it THEN Unknown, never a crash`() = runTest {
        // Given
        server.enqueue(ok(DETAIL_WITHOUT_NAME))

        // When
        val result = dataSource.getShowById(SHOW_ID)

        // Then
        assertEquals(Outcome.Failure(DataError.Unknown), result)
    }

    @Test
    fun `GIVEN the real index page WHEN loading it THEN its shows and the expected request`() =
        runTest {
            // Given
            server.enqueue(ok(fixture(TvMazeFixtures.SHOWS_PAGE_0)))

            // When
            val result = dataSource.getShowIndex()

            // Then
            val shows = assertIs<Outcome.Success<List<Show>>>(result).value
            assertEquals(INDEX_IDS, shows.map(Show::id))
            assertEquals(INDEX_TARGET, server.takeRequest().target)
        }

    @Test
    fun `GIVEN HTTP 503 WHEN loading the index THEN Server`() = runTest {
        // Given
        server.enqueue(MockResponse.Builder().code(SERVICE_UNAVAILABLE).build())

        // When
        val result = dataSource.getShowIndex()

        // Then
        assertEquals(Outcome.Failure(DataError.Server(SERVICE_UNAVAILABLE)), result)
    }

    @Test
    fun `GIVEN a malformed JSON body WHEN searching THEN Unknown, never a crash`() = runTest {
        // Given
        server.enqueue(ok(MALFORMED_JSON))

        // When
        val result = dataSource.searchShows(QUERY)

        // Then
        assertEquals(Outcome.Failure(DataError.Unknown), result)
    }

    @Test
    fun `GIVEN a server that never answers WHEN searching THEN Timeout from the read timeout`() =
        runTest {
            // Given: the request arrives and the server stalls; OkHttp's read timeout ends the wait
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val impatient = ShowRemoteDataSourceImpl(
                api = apiWith(
                    client.newBuilder()
                        .readTimeout(READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                        .build()
                ),
                dispatchers = TestAppDispatchers(UnconfinedTestDispatcher()),
                logger = logger
            )

            // When
            val result = impatient.searchShows(QUERY)

            // Then
            assertEquals(Outcome.Failure(DataError.Timeout), result)
        }

    private fun ok(body: String) = MockResponse.Builder().body(body).build()

    private companion object {
        const val ROOT = "/"
        const val HELD_ANSWER_MAX_S = 30L
        const val WAIT_MS = 5_000L
        const val JSON = "application/json"
        const val EMPTY_LIST = "[]"
        const val MALFORMED_JSON = "[{\"id\":1,"
        const val READ_TIMEOUT_MS = 200L
        const val QUERY = "from"
        val FROM_IDS = listOf(54723, 4771, 39523, 56857, 59029, 62698, 44917, 64860, 37989, 40651)
        val VALID_IDS_IN_INVALID_FIXTURE = listOf(54723, 4771)
        const val SEARCH_TARGET = "/search/shows?q=from"
        const val LAW_AND_ORDER = "law & order"
        const val LAW_AND_ORDER_TARGET = "/search/shows?q=law%20%26%20order"
        const val EMOJI_QUERY = "📺"
        const val EMOJI_TARGET = "/search/shows?q=%F0%9F%93%BA"
        const val SHOW_ID = 54723
        const val SHOW_NAME = "FROM"
        const val DETAIL_TARGET = "/shows/54723"
        const val DETAIL_WITHOUT_NAME = """{"id":54723}"""
        const val TOO_MANY_REQUESTS = 429
        const val NOT_FOUND = 404
        const val SERVICE_UNAVAILABLE = 503
        const val INDEX_TARGET = "/shows?page=0"
        const val OTHER_ID = 4771
        const val OTHER_NAME = "Smallville"
        val FIRST_COPIES = listOf(SHOW_ID to SHOW_NAME, OTHER_ID to OTHER_NAME)
        const val INDEX_WITH_REPEATED_ID =
            """[{"id":$SHOW_ID,"name":"$SHOW_NAME"},{"id":$OTHER_ID,"name":"$OTHER_NAME"},""" +
                """{"id":$SHOW_ID,"name":"$SHOW_NAME (copy)"}]"""
        const val SEARCH_WITH_REPEATED_ID =
            """[{"show":{"id":$SHOW_ID,"name":"$SHOW_NAME"}},""" +
                """{"show":{"id":$OTHER_ID,"name":"$OTHER_NAME"}},""" +
                """{"show":{"id":$SHOW_ID,"name":"$SHOW_NAME (copy)"}}]"""
        const val INDEX_WITH_INVALID_ITEM = """[{"id":1},{"id":54723,"name":"FROM"}]"""
        const val DROPPED_3_OF_5 = "Invalid TVMaze items dropped: 3 of 5"
        const val DROPPED_1_OF_2 = "Invalid TVMaze items dropped: 1 of 2"
        val INDEX_IDS = listOf(1, 82, 144, 153, 169)
    }
}
