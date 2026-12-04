package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Fixed device: deterministic output. */
private const val DEVICE_QUALIFIERS = "w411dp-h891dp-xxhdpi"

/** Spec A9: one reference per detail state, light and dark. The poster uses the placeholder. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DEVICE_QUALIFIERS)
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
        capture(FULL, DetailState(DetailContent.Success(FULL_SHOW)))

    @Test
    fun `GIVEN a show with only id and name WHEN rendered THEN matches the reference`() =
        capture(MINIMAL, DetailState(DetailContent.Success(MINIMAL_SHOW)))

    @Test
    @Config(qualifiers = DEVICE_QUALIFIERS, fontScale = LARGE_FONT)
    fun `GIVEN a full show at 200 percent font WHEN rendered THEN no word is broken`() =
        capture(FULL_LARGE_FONT, DetailState(DetailContent.Success(FULL_SHOW)))

    private fun capture(name: String, state: DetailState) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScoutTheme(darkTheme = darkTheme, dynamicColor = false) {
                DetailScreen(state = state, onEvent = {})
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
        private const val LOADING = "detail_loading"
        private const val ERROR = "detail_error"
        private const val NOT_FOUND = "detail_not_found"
        private const val FULL = "detail_full"
        private const val MINIMAL = "detail_minimal"
        private const val FULL_LARGE_FONT = "detail_full_font_200"
        private const val LARGE_FONT = 2.0f
        private const val NAME = "Girls"
        private const val MINIMAL_NAME = "Sunshine Girls"
        private const val NO_SUMMARY = ""
        private const val DRAMA = "Drama"
        private const val ROMANCE = "Romance"
        private const val SITE = "https://www.hbo.com/girls"
        private const val IMDB = "tt1723816"
        private const val SUMMARY =
            "This Emmy winning series is a comic look at the assorted humiliations " +
                "and rare triumphs of a group of girls in their 20s."
        private const val RATING = 6.4
        private const val ID = 139
        private const val MINIMAL_ID = 93570

        private val FULL_SHOW = aShow(
            id = ID,
            name = NAME,
            genres = listOf(DRAMA, ROMANCE),
            premiered = LocalDate.of(2012, 4, 15),
            ended = LocalDate.of(2017, 4, 16),
            rating = RATING,
            schedule = Schedule(days = listOf(DayOfWeek.SUNDAY), time = LocalTime.of(22, 0)),
            officialSite = SITE,
            imdbId = IMDB,
            summary = SUMMARY
        ).toDetailUiModel()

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
