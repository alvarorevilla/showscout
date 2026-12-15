package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.testing.Capture
import com.alvarorevilla.showscout.core.designsystem.testing.ScoutScreenshots
import com.alvarorevilla.showscout.core.designsystem.testing.captureScout
import com.alvarorevilla.showscout.feature.shows.presentation.ScreenshotShows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One reference per search state, light and dark. The start screen and the results use real TVMaze
 * data and posters ([ScreenshotShows], as in the README); the rows' edge cases (no rating, genres
 * or poster, a name too long) and the results at 200 % font have their own reference.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScoutScreenshots.DEVICE_QUALIFIERS)
class SearchScreenScreenshotTest(private val darkTheme: Boolean) {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN no rated shows WHEN rendered THEN matches the reference`() =
        capture(HIGHLY_RATED_EMPTY, SearchState(content = SearchContent.HighlyRated(emptyList())))

    @Test
    fun `GIVEN HighlyRated WHEN rendered THEN matches the reference`() = capture(
        HIGHLY_RATED,
        SearchState(content = SearchContent.HighlyRated(ScreenshotShows.HIGHLY_RATED))
    )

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
    fun `GIVEN a network error while offline WHEN rendered THEN matches the reference`() = capture(
        ERROR,
        SearchState(
            query = QUERY,
            content = SearchContent.Error(DataError.Network),
            isOffline = true
        )
    )

    @Test
    fun `GIVEN Success WHEN rendered THEN matches the reference`() = capture(
        SUCCESS,
        SearchState(
            query = QUERY,
            content = SearchContent.Success(ScreenshotShows.DARK_RESULTS)
        )
    )

    @Test
    @Config(qualifiers = ScoutScreenshots.DEVICE_QUALIFIERS, fontScale = LARGE_FONT)
    fun `GIVEN Success at 200 percent font WHEN rendered THEN each subtitle wraps, not cut`() =
        capture(
            SUCCESS_LARGE_FONT,
            SearchState(
                query = QUERY,
                content = SearchContent.Success(ScreenshotShows.DARK_RESULTS)
            )
        )

    @Test
    fun `GIVEN rows missing optional fields WHEN rendered THEN matches the reference`() =
        capture(EDGE_CASES, SearchState(query = FROM_QUERY, content = SearchContent.Success(ROWS)))

    private fun capture(name: String, state: SearchState) =
        composeRule.captureScout(name, darkTheme, Capture.Screen, ScreenshotShows.POSTERS) {
            SearchScreen(query = TextFieldState(state.query), state = state, onEvent = {})
        }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = ScoutScreenshots.THEME_PARAMETER)
        fun themes() = ScoutScreenshots.THEMES

        private const val HIGHLY_RATED_EMPTY = "search_highly_rated_empty"
        private const val HIGHLY_RATED = "search_highly_rated"
        private const val TOO_SHORT = "search_too_short"
        private const val LOADING = "search_loading"
        private const val EMPTY = "search_empty"
        private const val ERROR = "search_error"
        private const val SUCCESS = "search_success"
        private const val SUCCESS_LARGE_FONT = "search_success_font_200"
        private const val LARGE_FONT = 2.0f
        private const val QUERY = ScreenshotShows.DARK_QUERY
        private const val FROM_QUERY = "from"
        private const val EDGE_CASES = "search_rows_edge_cases"
        private const val ONE_CHARACTER = "f"
        private const val NO_RESULTS_QUERY = "zzzz"
        private const val FROM = "FROM"
        private const val STRANGERS = "Strangers from Hell"
        private const val FROM_SCRATCH = "From Scratch"
        private const val PICTURES_FROM = "Pictures from..."
        private const val LONG_NAME = "A show with a name too long for one line of the list"
        private const val DRAMA = "Drama"
        private const val COMEDY = "Comedy"
        private const val HORROR = "Horror"
        private const val THRILLER = "Thriller"
        private const val FAMILY = "Family"
        private const val MYSTERY = "Mystery"
        private const val SCIENCE_FICTION = "Science-Fiction"
        private const val FROM_RATING = 7.8
        private const val STRANGERS_RATING = 7.7
        private const val LONG_RATING = 5.4

        /**
         * Full row, no rating, no genres, nothing optional, no poster, and text that must
         * ellipsize.
         */
        private val ROWS = listOf(
            ShowUiModel(
                54723,
                FROM,
                year = 2022,
                genres = listOf(DRAMA, HORROR, SCIENCE_FICTION),
                FROM_RATING,
                posterUrl = null
            ),
            ShowUiModel(
                id = 40651,
                name = STRANGERS,
                year = 2019,
                genres = listOf(DRAMA, THRILLER, MYSTERY),
                rating = STRANGERS_RATING,
                posterUrl = null
            ),
            ShowUiModel(
                59029,
                FROM_SCRATCH,
                year = 2020,
                genres = emptyList(),
                rating = null,
                posterUrl = null
            ),
            ShowUiModel(
                62698,
                PICTURES_FROM,
                year = null,
                genres = emptyList(),
                rating = null,
                posterUrl = null
            ),
            ShowUiModel(
                id = 37989,
                name = LONG_NAME,
                year = 2020,
                genres = listOf(COMEDY, DRAMA, FAMILY, MYSTERY, SCIENCE_FICTION),
                rating = LONG_RATING,
                posterUrl = null
            )
        )
    }
}
