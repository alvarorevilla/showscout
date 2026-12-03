package com.alvarorevilla.showscout.feature.shows.data.remote

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.testing.RecordingLogger
import com.alvarorevilla.showscout.core.testing.TestAppDispatchers
import com.alvarorevilla.showscout.feature.shows.data.TvMazeFixtures
import com.alvarorevilla.showscout.feature.shows.data.fixture
import com.alvarorevilla.showscout.feature.shows.data.testJson
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create

/** Spec A1–A6: the real HTTP stack against MockWebServer, with real TVMaze responses. */
@RunWith(AndroidJUnit4::class)
class ShowRemoteDataSourceImplTest {

    private val server = MockWebServer()
    private lateinit var dataSource: ShowRemoteDataSourceImpl

    @Before
    fun setUp() {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url(ROOT))
            .addConverterFactory(testJson.asConverterFactory(JSON.toMediaType()))
            .build()
            .create<TvMazeApi>()
        dataSource = ShowRemoteDataSourceImpl(
            api = api,
            dispatchers = TestAppDispatchers(UnconfinedTestDispatcher()),
            logger = RecordingLogger()
        )
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `GIVEN the real girls response WHEN searching THEN ten shows and the expected request`() =
        runTest {
            // Given
            server.enqueue(ok(fixture(TvMazeFixtures.SEARCH_GIRLS)))

            // When
            val result = dataSource.search(QUERY)

            // Then
            val shows = assertIs<Outcome.Success<List<Show>>>(result).value
            assertEquals(GIRLS_IDS, shows.map(Show::id))
            assertEquals(SEARCH_TARGET, server.takeRequest().target)
        }

    @Test
    fun `GIVEN special characters WHEN searching THEN the query arrives URL-encoded`() = runTest {
        // Given
        server.enqueue(ok(EMPTY_LIST))
        server.enqueue(ok(EMPTY_LIST))

        // When
        dataSource.search(LAW_AND_ORDER)
        dataSource.search(EMOJI_QUERY)

        // Then
        assertEquals(LAW_AND_ORDER_TARGET, server.takeRequest().target)
        assertEquals(EMOJI_TARGET, server.takeRequest().target)
    }

    @Test
    fun `GIVEN invalid items in the list WHEN searching THEN only the valid shows`() = runTest {
        // Given
        server.enqueue(ok(fixture(TvMazeFixtures.SEARCH_WITH_INVALID_ITEMS)))

        // When
        val result = dataSource.search(QUERY)

        // Then
        val shows = assertIs<Outcome.Success<List<Show>>>(result).value
        assertEquals(VALID_IDS_IN_INVALID_FIXTURE, shows.map(Show::id))
    }

    @Test
    fun `GIVEN HTTP 429 WHEN searching THEN RateLimited`() = runTest {
        // Given
        server.enqueue(MockResponse.Builder().code(TOO_MANY_REQUESTS).build())

        // When
        val result = dataSource.search(QUERY)

        // Then
        assertEquals(Outcome.Failure(DataError.RateLimited), result)
    }

    @Test
    fun `GIVEN the real detail WHEN getting show 139 THEN mapped and the expected request`() =
        runTest {
            // Given
            server.enqueue(ok(fixture(TvMazeFixtures.SHOW_139)))

            // When
            val result = dataSource.getById(SHOW_ID)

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
        val result = dataSource.getById(SHOW_ID)

        // Then
        assertEquals(Outcome.Failure(DataError.NotFound), result)
    }

    @Test
    fun `GIVEN a detail without a name WHEN getting it THEN Unknown, never a crash`() = runTest {
        // Given
        server.enqueue(ok(DETAIL_WITHOUT_NAME))

        // When
        val result = dataSource.getById(SHOW_ID)

        // Then
        assertEquals(Outcome.Failure(DataError.Unknown), result)
    }

    private fun ok(body: String) = MockResponse.Builder().body(body).build()

    private companion object {
        const val ROOT = "/"
        const val JSON = "application/json"
        const val EMPTY_LIST = "[]"
        const val QUERY = "girls"
        val GIRLS_IDS = listOf(139, 41734, 525, 33320, 49334, 42986, 23542, 27894, 1308, 93570)
        val VALID_IDS_IN_INVALID_FIXTURE = listOf(139, 41734)
        const val SEARCH_TARGET = "/search/shows?q=girls"
        const val LAW_AND_ORDER = "law & order"
        const val LAW_AND_ORDER_TARGET = "/search/shows?q=law%20%26%20order"
        const val EMOJI_QUERY = "📺"
        const val EMOJI_TARGET = "/search/shows?q=%F0%9F%93%BA"
        const val SHOW_ID = 139
        const val SHOW_NAME = "Girls"
        const val DETAIL_TARGET = "/shows/139"
        const val DETAIL_WITHOUT_NAME = """{"id":139}"""
        const val TOO_MANY_REQUESTS = 429
        const val NOT_FOUND = 404
    }
}
