package com.alvarorevilla.showscout.e2e

import androidx.compose.ui.test.ComposeTimeoutException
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
import kotlin.test.assertFailsWith
import mockwebserver3.MockResponse
import org.junit.Rule
import org.junit.Test

/**
 * The app as in production (Hilt graph, Retrofit, DTOs, mappers, cache, ViewModels, navigation,
 * Compose), with MockWebServer serving real TVMaze responses as the only fake. Not covered: the
 * app's image loader (HiltTestApplication replaces ShowScoutApplication; the fixtures have no
 * posters, so the image preloader returns at once). Names use underscores: instrumented test names
 * cannot have spaces.
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
internal class SearchToDetailTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // Before the activity: injection reads the server's URL, and the start screen asks at once.
    @get:Rule(order = 1)
    val serverRule = MockWebServerRule(startScreen = { ok(INDEX_FIXTURE) })

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    /**
     * Answers search by query and detail by id (the rule answers the start screen with page 0),
     * then waits for the start screen's request, so typing never races it.
     */
    private fun serve(answer: (String) -> MockResponse) {
        serverRule.answer = answer
        composeRule.waitUntil(TIMEOUT_MS) { INDEX_TARGET in recorded() }
    }

    private fun recorded() = serverRule.requests

    private fun ok(fixtureName: String) = MockResponse.Builder().body(fixture(fixtureName)).build()

    /** Replaces the whole query in one step, so no intermediate empty query is searched. */
    private fun search(query: String) =
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextReplacement(query)

    @Test
    fun GIVEN_launch_WHEN_shown_THEN_highly_rated_shows_and_a_tap_opens_one() {
        // Given
        serve { target ->
            if (target == HIGHLY_RATED_DETAIL_TARGET) ok(HIGHLY_RATED_DETAIL_FIXTURE) else NOT_FOUND
        }

        // When
        composeRule.waitUntilExactlyOneExists(
            hasTestTag(SearchTestTags.HIGHLY_RATED_HEADING),
            TIMEOUT_MS
        )

        // Then: Breaking Bad (9.2) is listed; Utopia, without a rating, is left out
        composeRule.onNodeWithText(BREAKING_BAD).assertExists()
        composeRule.onNodeWithText(UTOPIA).assertDoesNotExist()

        // When: the first row, on screen whatever its size
        composeRule.onNodeWithText(BREAKING_BAD).performClick()

        // Then
        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTestTags.NAME), TIMEOUT_MS)
        composeRule.onNodeWithTag(DetailTestTags.NAME).assertTextEquals(BREAKING_BAD)
        assertEquals(listOf(INDEX_TARGET, HIGHLY_RATED_DETAIL_TARGET), recorded())
    }

    @Test
    fun GIVEN_results_WHEN_a_row_is_tapped_THEN_its_detail_and_back_shows_the_results() {
        // Given
        serve { target ->
            when (target) {
                FROM_TARGET -> ok(FROM_FIXTURE)
                DETAIL_TARGET -> ok(DETAIL_FIXTURE)
                else -> NOT_FOUND
            }
        }

        // When
        search(FROM_QUERY)
        composeRule.waitUntilExactlyOneExists(hasText(FROM), TIMEOUT_MS)
        composeRule.onNodeWithText(FROM).performClick()

        // Then
        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTestTags.NAME), TIMEOUT_MS)
        composeRule.onNodeWithTag(DetailTestTags.NAME).assertTextEquals(FROM)
        assertEquals(listOf(INDEX_TARGET, FROM_TARGET, DETAIL_TARGET), recorded())

        // When: back
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        // Then: the results are still there, without a new request. The detail is gone first: its
        // name is "FROM" too, so it must not be the node found.
        composeRule.waitUntilDoesNotExist(hasTestTag(DetailTestTags.NAME), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText(FROM), TIMEOUT_MS)
        assertEquals(listOf(INDEX_TARGET, FROM_TARGET, DETAIL_TARGET), recorded())
    }

    @Test
    fun GIVEN_a_server_error_WHEN_Retry_THEN_the_same_request_and_the_results() {
        // Given
        val attempts = AtomicInteger()
        serve { target ->
            val firstFromRequest = target == FROM_TARGET && attempts.getAndIncrement() == 0
            if (firstFromRequest) {
                SERVER_ERROR
            } else {
                ok(FROM_FIXTURE)
            }
        }
        search(FROM_QUERY)
        val retry = composeRule.activity.getString(CoreUiR.string.action_retry)
        composeRule.waitUntilExactlyOneExists(hasText(retry), TIMEOUT_MS)

        // When
        composeRule.onNodeWithText(retry).performClick()

        // Then
        composeRule.waitUntilExactlyOneExists(hasText(FROM), TIMEOUT_MS)
        assertEquals(listOf(INDEX_TARGET, FROM_TARGET, FROM_TARGET), recorded())
    }

    @Test
    fun GIVEN_a_slow_search_WHEN_a_new_query_THEN_only_its_results_ever_show() {
        // Given: "from" is held by the server until the test releases it; "lost" answers at once.
        // A latch, not a sleep: deterministic on any phone, however slow.
        val releaseFrom = CountDownLatch(1)
        serve { target ->
            when (target) {
                FROM_TARGET -> {
                    releaseFrom.await(HELD_ANSWER_MAX_S, TimeUnit.SECONDS)
                    ok(FROM_FIXTURE)
                }

                LOST_TARGET -> ok(LOST_FIXTURE)

                else -> NOT_FOUND
            }
        }
        search(FROM_QUERY)
        composeRule.waitUntil(TIMEOUT_MS) { FROM_TARGET in recorded() }

        try {
            // When
            search(LOST_QUERY)

            // Then: the new results appear while "from" is still held, so it was not waited for.
            // Their first row: lower rows are not composed on a small screen (API 30 emulator).
            composeRule.waitUntilAtLeastOneExists(hasText(LOST), NEW_RESULTS_TIMEOUT_MS)
        } finally {
            releaseFrom.countDown()
        }

        // Then: once "from" is answered, its results never replace the new ones. That its request
        // is cancelled is proven on the JVM (SearchCancellationTest, ShowRemoteDataSourceImplTest).
        assertFailsWith<ComposeTimeoutException> {
            composeRule.waitUntilAtLeastOneExists(hasText(FROM), STALE_WINDOW_MS)
        }
        composeRule.onAllNodesWithText(LOST).onFirst().assertExists()
    }

    @Test
    fun GIVEN_a_query_searched_before_WHEN_searched_again_THEN_its_results_without_a_request() {
        // Given: "from", then "lost", both answered by the server
        serve { target ->
            when (target) {
                FROM_TARGET -> ok(FROM_FIXTURE)
                LOST_TARGET -> ok(LOST_FIXTURE)
                else -> NOT_FOUND
            }
        }
        search(FROM_QUERY)
        composeRule.waitUntilExactlyOneExists(hasText(FROM), TIMEOUT_MS)
        search(LOST_QUERY)
        composeRule.waitUntilAtLeastOneExists(hasText(LOST), TIMEOUT_MS)

        // When: "from" again, within the cache's 5 minutes
        search(FROM_QUERY)

        // Then: its results, from the cache
        composeRule.waitUntilExactlyOneExists(hasText(FROM), TIMEOUT_MS)
        assertEquals(listOf(INDEX_TARGET, FROM_TARGET, LOST_TARGET), recorded())
    }

    private companion object {
        const val FROM_FIXTURE = "search_from.json"
        const val LOST_FIXTURE = "search_lost.json"
        const val DETAIL_FIXTURE = "show_54723.json"

        /** Breaking Bad's detail: the start screen's first row, the one its test opens. */
        const val HIGHLY_RATED_DETAIL_FIXTURE = "show_169.json"
        const val INDEX_FIXTURE = "shows_page_0.json"
        const val BREAKING_BAD = "Breaking Bad"
        const val UTOPIA = "Utopia"
        const val FROM_QUERY = "from"
        const val LOST_QUERY = "lost"
        const val FROM_TARGET = "/search/shows?q=from"
        const val LOST_TARGET = "/search/shows?q=lost"
        const val DETAIL_TARGET = "/shows/54723"
        const val HIGHLY_RATED_DETAIL_TARGET = "/shows/169"

        /**
         * First "from" result, named in capitals: on screen whatever its size, and only in those
         * results (not on the start screen nor in the "lost" results; the other "from" names, such
         * as "From Darkness", differ as a whole text).
         */
        const val FROM = "FROM"

        /** Name of the first "lost" result (three shows share it). */
        const val LOST = "Lost"
        const val TIMEOUT_MS = 10_000L

        /**
         * Must stay well below OkHttp's 10 s read timeout: a held "from" request that is not
         * cancelled fails at 10 s and frees the queue, so waiting longer would let a non-canceling
         * pipeline pass.
         */
        const val NEW_RESULTS_TIMEOUT_MS = 5_000L

        /**
         * Upper bound for a held answer, so a failing test never blocks a server thread forever.
         */
        const val HELD_ANSWER_MAX_S = 30L

        /** How long a stale result would need to show up after "from" is released. */
        const val STALE_WINDOW_MS = 3_000L
        const val SERVER_ERROR_CODE = 500
        const val NOT_FOUND_CODE = 404
        val SERVER_ERROR: MockResponse = MockResponse.Builder().code(SERVER_ERROR_CODE).build()
        val NOT_FOUND: MockResponse = MockResponse.Builder().code(NOT_FOUND_CODE).build()
    }
}
