package com.alvarorevilla.showscout.e2e

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.alvarorevilla.showscout.MainActivity
import com.alvarorevilla.showscout.core.ui.R as CoreUiR
import com.alvarorevilla.showscout.feature.shows.presentation.detail.DetailTestTags
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchTestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertFails
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import org.junit.Rule
import org.junit.Test

/**
 * Spec A1–A3 on the connected phone: the app as in production (Hilt graph, Retrofit, DTOs, mappers,
 * cache, ViewModels, navigation, Compose), with MockWebServer serving real TVMaze responses as the
 * only fake. Not covered: the app's image loader (HiltTestApplication replaces ShowScoutApplication;
 * the fixtures have no posters, so the image preloader returns at once). Names use underscores: instrumented test names cannot have spaces.
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
class SearchToDetailTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // Before the activity: injection reads the server's URL.
    @get:Rule(order = 1)
    val serverRule = MockWebServerRule()

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val requests = mutableListOf<String>()

    /**
     * Answers by request: the index (start screen) always with page 0, then search by query and
     * detail by id; unknown requests are a 404.
     */
    private fun serve(answer: (String) -> MockResponse) {
        serverRule.server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val target = request.target
                synchronized(requests) { requests += target }
                return if (target == INDEX_TARGET) ok(INDEX_FIXTURE) else answer(target)
            }
        }
    }

    private fun recorded() = synchronized(requests) { requests.toList() }

    private fun ok(fixtureName: String) = MockResponse.Builder().body(fixture(fixtureName)).build()

    /** Replaces the whole query in one step, so no intermediate empty query is searched. */
    private fun search(query: String) =
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextReplacement(query)

    @Test
    fun GIVEN_launch_WHEN_the_start_screen_shows_THEN_top_rated_first_and_a_row_opens_its_detail() {
        // Given
        serve { target -> if (target == DETAIL_TARGET) ok(DETAIL_FIXTURE) else NOT_FOUND }

        // When
        composeRule.waitUntilExactlyOneExists(
            hasTestTag(SearchTestTags.TOP_RATED_HEADING),
            TIMEOUT_MS
        )

        // Then: Breaking Bad (9.2) leads; Utopia, without a rating, is left out
        composeRule.onNodeWithText(BREAKING_BAD).assertExists()
        composeRule.onNodeWithText(UTOPIA).assertDoesNotExist()

        // When
        composeRule.onNodeWithText(GIRLS).performClick()

        // Then
        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTestTags.TITLE), TIMEOUT_MS)
        assertEquals(listOf(INDEX_TARGET, DETAIL_TARGET), recorded())
    }

    @Test
    fun GIVEN_results_WHEN_a_show_is_tapped_THEN_its_detail_and_back_to_the_list() {
        // Given
        serve { target ->
            when (target) {
                GIRLS_TARGET -> ok(GIRLS_FIXTURE)
                DETAIL_TARGET -> ok(DETAIL_FIXTURE)
                else -> NOT_FOUND
            }
        }

        // When
        search(GIRLS_QUERY)
        composeRule.waitUntilExactlyOneExists(hasText(GIRLS_RESULT), TIMEOUT_MS)
        composeRule.onNodeWithText(GIRLS).performClick()

        // Then
        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTestTags.TITLE), TIMEOUT_MS)
        composeRule.onNodeWithTag(DetailTestTags.TITLE).assertTextEquals(GIRLS)
        assertEquals(listOf(INDEX_TARGET, GIRLS_TARGET, DETAIL_TARGET), recorded())

        // When: back
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        // Then: the results are still there, without a new request
        composeRule.waitUntilExactlyOneExists(hasText(GIRLS_RESULT), TIMEOUT_MS)
        assertEquals(3, serverRule.server.requestCount)
    }

    @Test
    fun GIVEN_a_server_error_WHEN_Retry_THEN_the_same_request_and_the_results() {
        // Given
        val attempts = AtomicInteger()
        serve { target ->
            if (target == GIRLS_TARGET &&
                attempts.getAndIncrement() == 0
            ) {
                SERVER_ERROR
            } else {
                ok(GIRLS_FIXTURE)
            }
        }
        search(GIRLS_QUERY)
        val retry = composeRule.activity.getString(CoreUiR.string.action_retry)
        composeRule.waitUntilExactlyOneExists(hasText(retry), TIMEOUT_MS)

        // When
        composeRule.onNodeWithText(retry).performClick()

        // Then
        composeRule.waitUntilExactlyOneExists(hasText(GIRLS_RESULT), TIMEOUT_MS)
        assertEquals(listOf(INDEX_TARGET, GIRLS_TARGET, GIRLS_TARGET), recorded())
    }

    @Test
    fun GIVEN_a_slow_search_WHEN_a_new_query_THEN_only_its_results_ever_show() {
        // Given: "girls" is held by the server until the test releases it; "lost" answers at once.
        // A latch, not a sleep: deterministic on any phone, however slow.
        val releaseGirls = CountDownLatch(1)
        serve { target ->
            when (target) {
                GIRLS_TARGET -> {
                    releaseGirls.await(HELD_ANSWER_MAX_S, TimeUnit.SECONDS)
                    ok(GIRLS_FIXTURE)
                }

                LOST_TARGET -> ok(LOST_FIXTURE)

                else -> NOT_FOUND
            }
        }
        search(GIRLS_QUERY)
        composeRule.waitUntil(TIMEOUT_MS) { GIRLS_TARGET in recorded() }

        try {
            // When
            search(LOST_QUERY)

            // Then: the new results appear while "girls" is still held, so it was not waited for.
            // Their first row: lower rows are not composed on a small screen (API 30 emulator).
            composeRule.waitUntilAtLeastOneExists(hasText(LOST), NEW_RESULTS_TIMEOUT_MS)
        } finally {
            releaseGirls.countDown()
        }

        // Then: once "girls" is answered, its results never replace the new ones (the request
        // was cancelled, not just overtaken)
        assertFails {
            composeRule.waitUntilAtLeastOneExists(hasText(GIRLS_RESULT), STALE_WINDOW_MS)
        }
        composeRule.onAllNodesWithText(LOST).onFirst().assertExists()
    }

    private companion object {
        const val GIRLS_FIXTURE = "search_girls.json"
        const val LOST_FIXTURE = "search_lost.json"
        const val DETAIL_FIXTURE = "show_139.json"
        const val INDEX_FIXTURE = "shows_page_0.json"
        const val INDEX_TARGET = "/shows?page=0"
        const val BREAKING_BAD = "Breaking Bad"
        const val UTOPIA = "Utopia"
        const val GIRLS_QUERY = "girls"
        const val LOST_QUERY = "lost"
        const val GIRLS_TARGET = "/search/shows?q=girls"
        const val LOST_TARGET = "/search/shows?q=lost"
        const val DETAIL_TARGET = "/shows/139"
        const val GIRLS = "Girls"

        /**
         * Second "girls" result, a different show titled in capitals: on screen whatever its size, and
         * only in those results ("Girls" is also on the start screen).
         */
        const val GIRLS_RESULT = "GIRLS"

        /** Title of the first "lost" result (three shows share it). */
        const val LOST = "Lost"
        const val TIMEOUT_MS = 10_000L

        /**
         * Must stay well below OkHttp's 10 s read timeout: a held "girls" request that is not cancelled
         * fails at 10 s and frees the queue, so waiting longer would let a non-cancelling pipeline pass.
         */
        const val NEW_RESULTS_TIMEOUT_MS = 5_000L

        /** Upper bound for a held answer, so a failing test never blocks a server thread forever. */
        const val HELD_ANSWER_MAX_S = 30L

        /** How long a stale result would need to show up after "girls" is released. */
        const val STALE_WINDOW_MS = 3_000L
        const val SERVER_ERROR_CODE = 500
        const val NOT_FOUND_CODE = 404
        val SERVER_ERROR: MockResponse = MockResponse.Builder().code(SERVER_ERROR_CODE).build()
        val NOT_FOUND: MockResponse = MockResponse.Builder().code(NOT_FOUND_CODE).build()
    }
}
