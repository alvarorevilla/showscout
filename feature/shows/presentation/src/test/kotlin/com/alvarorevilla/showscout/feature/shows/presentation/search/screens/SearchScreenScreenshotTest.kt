package com.alvarorevilla.showscout.feature.shows.presentation.search.screens

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.testing.Capture
import com.alvarorevilla.showscout.core.designsystem.testing.ScoutScreenshots
import com.alvarorevilla.showscout.core.designsystem.testing.captureScout
import com.alvarorevilla.showscout.feature.shows.presentation.ScreenshotShows
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchContent
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchState
import com.alvarorevilla.showscout.feature.shows.presentation.search.models.ShowUiModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** One reference per search state and row edge case, light and dark, with real TVMaze data. */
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
    @Config(
        qualifiers = ScoutScreenshots.DEVICE_QUALIFIERS,
        fontScale = ScoutScreenshots.LARGE_FONT_SCALE
    )
    fun `GIVEN Success at 200 percent font WHEN rendered THEN matches the reference`() = capture(
        SUCCESS_LARGE_FONT,
        SearchState(
            query = QUERY,
            content = SearchContent.Success(ScreenshotShows.DARK_RESULTS)
        )
    )

    @Test
    fun `GIVEN rows missing optional fields WHEN rendered THEN matches the reference`() = capture(
        EDGE_CASES,
        SearchState(query = EDGE_CASES_QUERY, content = SearchContent.Success(ROWS))
    )

    private fun capture(name: String, state: SearchState) =
        composeRule.captureScout(name, darkTheme, Capture.Screen, ScreenshotShows.POSTERS) {
            SearchScreen(searchField = TextFieldState(state.query), state = state, onEvent = {})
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
        private const val QUERY = ScreenshotShows.DARK_QUERY
        private const val EDGE_CASES_QUERY = "from"
        private const val EDGE_CASES = "search_rows_edge_cases"
        private const val ONE_CHARACTER = "f"
        private const val NO_RESULTS_QUERY = "zzzz"
        private const val FULL_ROW_NAME = "FROM"
        private const val OTHER_FULL_ROW_NAME = "Strangers from Hell"
        private const val YEAR_ONLY_NAME = "From Scratch"
        private const val BARE_ROW_NAME = "Pictures from..."
        private const val LONG_NAME = "A show with a name too long for one line of the list"
        private const val DRAMA = "Drama"
        private const val COMEDY = "Comedy"
        private const val HORROR = "Horror"
        private const val THRILLER = "Thriller"
        private const val FAMILY = "Family"
        private const val MYSTERY = "Mystery"
        private const val SCIENCE_FICTION = "Science-Fiction"
        private const val FULL_ROW_RATING = 7.8
        private const val OTHER_FULL_ROW_RATING = 7.7
        private const val LONG_RATING = 5.4

        /** Two full rows, one with only a year, one with nothing optional, one that ellipsizes. */
        private val ROWS = listOf(
            ShowUiModel(
                54723,
                FULL_ROW_NAME,
                year = 2022,
                genres = listOf(DRAMA, HORROR, SCIENCE_FICTION),
                FULL_ROW_RATING,
                posterUrl = null
            ),
            ShowUiModel(
                id = 40651,
                name = OTHER_FULL_ROW_NAME,
                year = 2019,
                genres = listOf(DRAMA, THRILLER, MYSTERY),
                rating = OTHER_FULL_ROW_RATING,
                posterUrl = null
            ),
            ShowUiModel(
                59029,
                YEAR_ONLY_NAME,
                year = 2020,
                genres = emptyList(),
                rating = null,
                posterUrl = null
            ),
            ShowUiModel(
                62698,
                BARE_ROW_NAME,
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
