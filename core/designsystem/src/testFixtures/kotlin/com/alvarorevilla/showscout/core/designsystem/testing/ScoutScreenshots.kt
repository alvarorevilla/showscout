package com.alvarorevilla.showscout.core.designsystem.testing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.github.takahirom.roborazzi.captureRoboImage

private const val DIR = "src/test/screenshots/"
private const val PNG = ".png"
private const val LIGHT = "_light"
private const val DARK = "_dark"
private const val CAPTURED = "captured"
private const val SHIMMER_HALF_SWEEP_MS = 600L
private val ComponentPadding = 8.dp

/**
 * Shared setup of the screenshot tests: one fixed device, light and dark, and the capture itself.
 * Every screenshot test is a `ParameterizedRobolectricTestRunner` over [THEMES].
 */
object ScoutScreenshots {
    /** Fixed device: deterministic output. */
    const val DEVICE_QUALIFIERS: String = "w411dp-h891dp-xxhdpi"

    /** Parameter name shown in the test report. */
    const val THEME_PARAMETER: String = "dark={0}"

    /** Light, then dark. */
    val THEMES: List<Array<Any>> = listOf(arrayOf(false), arrayOf(true))
}

/**
 * Renders [content] in `ScoutTheme` (light or dark, fixed by [darkTheme]: never the machine's
 * setting), freezes the clock half a shimmer sweep in for both capture modes (deterministic, and
 * the highlight is visible; screens without animations are unaffected), puts the [posters] (test
 * resource paths, used as image URLs by the test data) in the memory cache of an image loader set
 * for this capture, and saves `src/test/screenshots/<name>_<light|dark>.png`. Coil's loader is
 * process-wide, so it is reset after the capture: no later test in the JVM inherits it.
 * Re-record with `recordRoborazziDebug` only after an intended visual change.
 */
@OptIn(DelicateCoilApi::class) // SingletonImageLoader.reset
fun ComposeContentTestRule.captureScout(
    name: String,
    darkTheme: Boolean,
    capture: Capture = Capture.Screen,
    posters: List<String> = emptyList(),
    content: @Composable () -> Unit
) {
    mainClock.autoAdvance = false
    // Before the first image is composed, so posters draw on the first frame.
    ScoutPosters.seed(ApplicationProvider.getApplicationContext(), posters)
    try {
        setContent {
            ScoutTheme(darkTheme = darkTheme) {
                when (capture) {
                    Capture.Component -> Surface(Modifier.testTag(CAPTURED)) {
                        Column(Modifier.padding(ComponentPadding)) { content() }
                    }

                    Capture.Screen -> Surface { content() }
                }
            }
        }
        mainClock.advanceTimeBy(SHIMMER_HALF_SWEEP_MS)
        val node = if (capture == Capture.Component) onNodeWithTag(CAPTURED) else onRoot()
        node.captureRoboImage("$DIR$name${if (darkTheme) DARK else LIGHT}$PNG")
    } finally {
        // The capture's loader is process-wide: the next test in this JVM starts without it.
        SingletonImageLoader.reset()
    }
}
