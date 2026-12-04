package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Fixed device: deterministic output. */
private const val DEVICE_QUALIFIERS = "w411dp-h891dp-xxhdpi"

/**
 * Spec A10: one reference per search state, light and dark. Posters use the placeholder (no
 * network).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DEVICE_QUALIFIERS)
class SearchScreenScreenshotTest(private val darkTheme: Boolean) {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN Idle WHEN rendered THEN matches the reference`() = capture(IDLE, SearchState())

    @Test
    fun `GIVEN TooShort WHEN rendered THEN matches the reference`() =
        capture(TOO_SHORT, SearchState(query = ONE_CHARACTER, content = SearchContent.TooShort))

    @Test
    fun `GIVEN Loading WHEN rendered THEN matches the reference`() =
        capture(LOADING, SearchState(query = QUERY, content = SearchContent.Loading))

    @Test
    fun `GIVEN Empty WHEN rendered THEN matches the reference`() = capture(
        EMPTY,
        SearchState(query = NO_RESULTS_QUERY, content = SearchContent.Empty(NO_RESULTS_QUERY))
    )

    @Test
    fun `GIVEN Error WHEN rendered THEN matches the reference`() = capture(
        ERROR,
        SearchState(query = QUERY, content = SearchContent.Error(DataError.Network.toErrorUi()))
    )

    @Test
    fun `GIVEN Success WHEN rendered THEN matches the reference`() =
        capture(SUCCESS, SearchState(query = QUERY, content = SearchContent.Success(ROWS)))

    private fun capture(name: String, state: SearchState) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScoutTheme(darkTheme = darkTheme, dynamicColor = false) {
                SearchScreen(state = state, onEvent = {})
            }
        }
        // Frozen clock moved half a shimmer sweep: deterministic, and the highlight is visible.
        composeRule.mainClock.advanceTimeBy(SHIMMER_HALF_SWEEP_MS)
        val theme = if (darkTheme) DARK else LIGHT
        composeRule.onRoot().captureRoboImage("$DIR$name$theme$PNG")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = PARAMETER_NAME)
        fun themes() = listOf(arrayOf<Any>(false), arrayOf<Any>(true))

        private const val PARAMETER_NAME = "dark={0}"
        private const val DIR = "src/test/screenshots/"
        private const val PNG = ".png"
        private const val LIGHT = "_light"
        private const val DARK = "_dark"
        private const val SHIMMER_HALF_SWEEP_MS = 600L
        private const val IDLE = "search_idle"
        private const val TOO_SHORT = "search_too_short"
        private const val LOADING = "search_loading"
        private const val EMPTY = "search_empty"
        private const val ERROR = "search_error"
        private const val SUCCESS = "search_success"
        private const val QUERY = "girls"
        private const val ONE_CHARACTER = "g"
        private const val NO_RESULTS_QUERY = "zzzz"
        private const val GIRLS = "Girls"
        private const val GILMORE = "Gilmore Girls"
        private const val UPPER_GIRLS = "GIRLS"
        private const val SUNSHINE = "Sunshine Girls"
        private const val LONG_NAME = "A show with a name too long for one line of the list"
        private const val DRAMA = "Drama"
        private const val COMEDY = "Comedy"
        private const val ROMANCE = "Romance"
        private const val FAMILY = "Family"
        private const val MYSTERY = "Mystery"
        private const val SCIENCE_FICTION = "Science-Fiction"
        private const val GIRLS_RATING = 6.4
        private const val GILMORE_RATING = 8.0
        private const val LONG_RATING = 7.8

        /** Full row, no rating, no genres, nothing optional, and text that must ellipsize. */
        private val ROWS = listOf(
            ShowUiModel(
                139,
                GIRLS,
                year = 2012,
                genres = listOf(DRAMA, ROMANCE),
                GIRLS_RATING,
                posterUrl = null
            ),
            ShowUiModel(
                id = 525,
                name = GILMORE,
                year = 2000,
                genres = listOf(DRAMA, COMEDY, ROMANCE),
                rating = GILMORE_RATING,
                posterUrl = null
            ),
            ShowUiModel(
                41734,
                UPPER_GIRLS,
                year = 2018,
                genres = emptyList(),
                rating = null,
                posterUrl = null
            ),
            ShowUiModel(
                93570,
                SUNSHINE,
                year = null,
                genres = emptyList(),
                rating = null,
                posterUrl = null
            ),
            ShowUiModel(
                id = 33320,
                name = LONG_NAME,
                year = 2018,
                genres = listOf(COMEDY, DRAMA, FAMILY, MYSTERY, SCIENCE_FICTION),
                rating = LONG_RATING,
                posterUrl = null
            )
        )
    }
}
