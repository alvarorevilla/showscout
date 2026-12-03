package com.alvarorevilla.showscout.core.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.core.ui.state.ScoutEmpty
import com.alvarorevilla.showscout.core.ui.state.ScoutError
import com.alvarorevilla.showscout.core.ui.state.ScoutLoading
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Fixed device: deterministic output. */
private const val DEVICE_QUALIFIERS = "w411dp-h891dp-xxhdpi"

/** Spec A8: each screen state, full screen, light and dark. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DEVICE_QUALIFIERS)
class CoreUiScreenshotTest(private val darkTheme: Boolean) {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN loading WHEN rendered THEN matches the reference`() = capture(LOADING) {
        ScoutLoading()
    }

    @Test
    fun `GIVEN empty WHEN rendered THEN matches the reference`() = capture(EMPTY) {
        ScoutEmpty(message = NO_RESULTS)
    }

    @Test
    fun `GIVEN a network error WHEN rendered THEN matches the reference`() =
        capture(ERROR_NETWORK) {
            ScoutError(error = DataError.Network.toErrorUi(), onRetry = {}, onBack = {})
        }

    @Test
    fun `GIVEN not found WHEN rendered THEN matches the reference`() = capture(ERROR_NOT_FOUND) {
        ScoutError(error = DataError.NotFound.toErrorUi(), onRetry = {}, onBack = {})
    }

    private fun capture(name: String, content: @Composable () -> Unit) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScoutTheme(darkTheme = darkTheme, dynamicColor = false) { Surface { content() } }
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
        private const val SHIMMER_HALF_SWEEP_MS = 600L
        private const val LIGHT = "_light"
        private const val DARK = "_dark"
        private const val LOADING = "scout_loading"
        private const val EMPTY = "scout_empty"
        private const val ERROR_NETWORK = "scout_error_network"
        private const val ERROR_NOT_FOUND = "scout_error_not_found"
        private const val NO_RESULTS = "No shows found for \"zzzz\""
    }
}
