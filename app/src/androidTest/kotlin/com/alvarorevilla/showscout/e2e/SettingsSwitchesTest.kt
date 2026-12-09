package com.alvarorevilla.showscout.e2e

import android.content.res.Resources
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.core.os.LocaleListCompat
import com.alvarorevilla.showscout.MainActivity
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchTestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlin.test.assertSame
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Spec R7 on the phone: switching the language redraws only the texts. The activity is not
 * recreated (so nothing flickers and the screen keeps its state), and the typed query stays.
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
class SettingsSwitchesTest {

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
        // Following the phone, as on a fresh install: the first switch is the one that used to
        // recreate the activity (its screenLayout changes too), flashing a black frame.
        setAppLanguage(FOLLOW_PHONE)
        // The phone's language; the labels below are the English ones.
        assumeTrue(Resources.getSystem().configuration.locales[0].language == ENGLISH)
    }

    /** Back to following the phone, so other tests and the device keep their language. */
    @After
    fun tearDown() = setAppLanguage(FOLLOW_PHONE)

    private fun setAppLanguage(tags: String) = composeRule.runOnUiThread {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags))
    }

    @Test
    fun GIVEN_English_and_a_query_WHEN_the_flag_is_tapped_THEN_Spanish_same_activity_and_query() {
        // Given
        composeRule.waitUntilExactlyOneExists(hasContentDescription(ENGLISH_FLAG), TIMEOUT_MS)
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextReplacement(QUERY)
        val before = composeRule.activity

        // When
        composeRule.onNodeWithContentDescription(ENGLISH_FLAG).performClick()

        // Then
        composeRule.waitUntilExactlyOneExists(hasContentDescription(SPANISH_FLAG), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText(QUERY), TIMEOUT_MS)
        // Android 13+ switches in place; before, AppCompat's in-app switch needs a new activity.
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {
            assertSame(before, composeRule.activity)
        }
    }

    private companion object {
        const val ENGLISH = "en"
        const val FOLLOW_PHONE = ""
        const val QUERY = "girls"
        const val EMPTY_LIST = "[]"
        const val ENGLISH_FLAG = "Language: English. Switch to Spanish"
        const val SPANISH_FLAG = "Idioma: español. Cambiar a inglés"
        const val TIMEOUT_MS = 10_000L
    }
}
