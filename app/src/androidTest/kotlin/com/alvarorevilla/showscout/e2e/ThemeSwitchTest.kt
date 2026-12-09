package com.alvarorevilla.showscout.e2e

import android.content.res.Resources
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.alvarorevilla.showscout.MainActivity
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchTestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlin.test.assertSame
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Spec R7 on the phone: switching the theme redraws the screen in place. The activity is not
 * recreated, so nothing flickers and the typed query stays; switching back leaves it as it was.
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
class ThemeSwitchTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val serverRule = MockWebServerRule()

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        serverRule.server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse.Builder().body(EMPTY_LIST).build()
        }
        // The phone's language; the labels below are the English ones.
        assumeTrue(Resources.getSystem().configuration.locales[0].language == ENGLISH)
    }

    @Test
    fun GIVEN_a_query_WHEN_the_theme_is_switched_twice_THEN_same_activity_and_query() {
        // Given: whichever theme is shown
        composeRule.waitUntilAtLeastOneExists(
            hasContentDescription(THEME_PREFIX, substring = true),
            TIMEOUT_MS
        )
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextReplacement(QUERY)
        val before = composeRule.activity
        val shownLight = composeRule.onAllNodesWithContentDescription(
            LIGHT_LABEL
        ).fetchSemanticsNodes().isNotEmpty()
        val (first, second) = if (shownLight) {
            DARK_LABEL to LIGHT_LABEL
        } else {
            LIGHT_LABEL to
                DARK_LABEL
        }

        // When / Then
        composeRule.onNodeWithContentDescription(
            if (shownLight) LIGHT_LABEL else DARK_LABEL
        ).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription(first), TIMEOUT_MS)
        composeRule.onNodeWithContentDescription(first).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription(second), TIMEOUT_MS)

        // Then
        composeRule.waitUntilExactlyOneExists(hasText(QUERY), TIMEOUT_MS)
        assertSame(before, composeRule.activity)
    }

    private companion object {
        const val ENGLISH = "en"
        const val QUERY = "girls"
        const val EMPTY_LIST = "[]"
        const val THEME_PREFIX = "Theme:"
        const val LIGHT_LABEL = "Theme: light. Switch to dark"
        const val DARK_LABEL = "Theme: dark. Switch to light"
        const val TIMEOUT_MS = 10_000L
    }
}
