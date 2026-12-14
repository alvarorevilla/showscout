package com.alvarorevilla.showscout

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Smoke test for the app shell: the real `MainActivity`, with the app's Hilt graph, starts on the
 * JVM through Robolectric and renders the start screen. Its requests go to a local server
 * ([TestBaseUrlModule]), never to the live API.
 */
@OptIn(DelicateCoilApi::class)
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class MainActivityTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    /** Coil's image loader is a process-wide singleton: each test starts and ends without one. */
    @Before
    fun setUp() = SingletonImageLoader.reset()

    @After
    fun tearDown() = SingletonImageLoader.reset()

    @Test
    fun `GIVEN the app is installed WHEN MainActivity starts THEN the app name is displayed`() {
        // Given
        val appName = composeRule.activity.getString(R.string.app_name)

        // When: the activity was launched by the rule; it draws once the settings are read
        // (DataStore)
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(appName).fetchSemanticsNodes().isNotEmpty()
        }

        // Then
        composeRule.onNodeWithText(appName).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
