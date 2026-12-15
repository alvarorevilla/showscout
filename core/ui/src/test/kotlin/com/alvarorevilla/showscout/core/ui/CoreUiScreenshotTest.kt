package com.alvarorevilla.showscout.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.testing.Capture
import com.alvarorevilla.showscout.core.designsystem.testing.ScoutScreenshots
import com.alvarorevilla.showscout.core.designsystem.testing.captureScout
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.core.ui.state.ScoutEmpty
import com.alvarorevilla.showscout.core.ui.state.ScoutError
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Each screen state, full screen, light and dark. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScoutScreenshots.DEVICE_QUALIFIERS)
class CoreUiScreenshotTest(private val darkTheme: Boolean) {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN empty WHEN rendered THEN matches the reference`() = capture(EMPTY) {
        ScoutEmpty(message = NO_RESULTS)
    }

    @Test
    fun `GIVEN a network error while offline WHEN rendered THEN matches the reference`() =
        capture(ERROR_NETWORK) {
            ScoutError(
                error = DataError.Network.toErrorUi(),
                isOffline = true,
                onRetry = {},
                onBack = {}
            )
        }

    @Test
    fun `GIVEN a network error while online WHEN rendered THEN matches the reference`() =
        capture(ERROR_NETWORK_ONLINE) {
            ScoutError(
                error = DataError.Network.toErrorUi(),
                isOffline = false,
                onRetry = {},
                onBack = {}
            )
        }

    @Test
    fun `GIVEN not found WHEN rendered THEN matches the reference`() = capture(ERROR_NOT_FOUND) {
        ScoutError(
            error = DataError.NotFound.toErrorUi(),
            isOffline = false,
            onRetry = {},
            onBack = {}
        )
    }

    @Test
    fun `GIVEN a server error WHEN rendered THEN matches the reference`() = capture(ERROR_SERVER) {
        ScoutError(
            error = DataError.Server(INTERNAL_SERVER_ERROR).toErrorUi(),
            isOffline = false,
            onRetry = {},
            onBack = {}
        )
    }

    private fun capture(name: String, content: @Composable () -> Unit) =
        composeRule.captureScout(name, darkTheme, Capture.Screen, content = content)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = ScoutScreenshots.THEME_PARAMETER)
        fun themes() = ScoutScreenshots.THEMES

        private const val EMPTY = "scout_empty"
        private const val ERROR_NETWORK = "scout_error_network"
        private const val ERROR_NETWORK_ONLINE = "scout_error_network_online"
        private const val ERROR_NOT_FOUND = "scout_error_not_found"
        private const val ERROR_SERVER = "scout_error_server"
        private const val INTERNAL_SERVER_ERROR = 500
        private const val NO_RESULTS = "No shows found for “zzzz”."
    }
}
