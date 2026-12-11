package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.testing.Capture
import com.alvarorevilla.showscout.core.designsystem.testing.ScoutScreenshots
import com.alvarorevilla.showscout.core.designsystem.testing.captureScout
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.feature.shows.presentation.ScreenshotShows
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One reference per detail state, light and dark. The full show is Dark, with its real data and
 * poster ([ScreenshotShows], as in the README); the minimal one has no poster, so it shows the
 * placeholder.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScoutScreenshots.DEVICE_QUALIFIERS)
class DetailScreenScreenshotTest(private val darkTheme: Boolean) {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN Loading WHEN rendered THEN matches the reference`() =
        capture(LOADING, DetailState(DetailContent.Loading))

    @Test
    fun `GIVEN a network error WHEN rendered THEN matches the reference`() =
        capture(ERROR, DetailState(DetailContent.Error(DataError.Network.toErrorUi())))

    @Test
    fun `GIVEN not found WHEN rendered THEN matches the reference`() =
        capture(NOT_FOUND, DetailState(DetailContent.Error(DataError.NotFound.toErrorUi())))

    @Test
    fun `GIVEN a full show WHEN rendered THEN matches the reference`() =
        capture(FULL, DetailState(DetailContent.Success(ScreenshotShows.DARK_DETAIL)))

    @Test
    fun `GIVEN a show with only id and name WHEN rendered THEN matches the reference`() =
        capture(MINIMAL, DetailState(DetailContent.Success(MINIMAL_SHOW)))

    @Test
    @Config(qualifiers = ScoutScreenshots.DEVICE_QUALIFIERS, fontScale = LARGE_FONT)
    fun `GIVEN a full show at 200 percent font WHEN rendered THEN no word is broken`() =
        capture(FULL_LARGE_FONT, DetailState(DetailContent.Success(ScreenshotShows.DARK_DETAIL)))

    private fun capture(name: String, state: DetailState) =
        composeRule.captureScout(name, darkTheme, Capture.Screen, ScreenshotShows.POSTERS) {
            // The name known from the tapped row, as on the phone: shown while loading or on an
            // error.
            DetailScreen(title = NAME, state = state, onEvent = {})
        }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = ScoutScreenshots.THEME_PARAMETER)
        fun themes() = ScoutScreenshots.THEMES

        private const val LOADING = "detail_loading"
        private const val ERROR = "detail_error"
        private const val NOT_FOUND = "detail_not_found"
        private const val FULL = "detail_full"
        private const val MINIMAL = "detail_minimal"
        private const val FULL_LARGE_FONT = "detail_full_font_200"
        private const val LARGE_FONT = 2.0f
        private const val NAME = ScreenshotShows.DARK
        private const val MINIMAL_NAME = "Pictures from..."
        private const val NO_SUMMARY = ""
        private const val MINIMAL_ID = 62698

        /** Every optional field missing: nothing empty or "null" may appear. */
        private val MINIMAL_SHOW = aShow(
            id = MINIMAL_ID,
            name = MINIMAL_NAME,
            genres = emptyList(),
            premiered = null,
            ended = null,
            rating = null,
            schedule = null,
            status = null,
            language = null,
            runtimeMinutes = null,
            network = null,
            summary = NO_SUMMARY
        ).toDetailUiModel()
    }
}
