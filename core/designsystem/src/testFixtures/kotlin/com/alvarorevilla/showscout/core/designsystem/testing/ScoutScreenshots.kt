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

private const val REFERENCE_DIR = "src/test/screenshots/"
private const val REFERENCE_EXTENSION = ".png"
private const val LIGHT_SUFFIX = "_light"
private const val DARK_SUFFIX = "_dark"
private const val CAPTURED_TAG = "captured"
private const val SHIMMER_HALF_SWEEP_MS = 600L
private val ComponentPadding = 8.dp

/** Shared setup of the screenshot tests: one fixed device, light and dark, and the capture. */
object ScoutScreenshots {
    /** Fixed device: deterministic output. */
    const val DEVICE_QUALIFIERS: String = "w411dp-h891dp-xxhdpi"

    const val THEME_PARAMETER: String = "dark={0}"

    /** The largest font scale tested: Android's 200 % setting. */
    const val LARGE_FONT_SCALE: Float = 2f

    /** Light, then dark. */
    val THEMES: List<Array<Any>> = listOf(arrayOf(false), arrayOf(true))
}

/**
 * Renders [content] in `ScoutTheme` with the clock frozen half a shimmer sweep in and [posters]
 * cached, and saves `src/test/screenshots/<name>_<light|dark>.png`.
 */
@OptIn(DelicateCoilApi::class) // SingletonImageLoader.reset
fun ComposeContentTestRule.captureScout(
    name: String,
    darkTheme: Boolean,
    capture: Capture,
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
                    Capture.Component -> Surface(Modifier.testTag(CAPTURED_TAG)) {
                        Column(Modifier.padding(ComponentPadding)) { content() }
                    }

                    Capture.Screen -> Surface { content() }
                }
            }
        }
        mainClock.advanceTimeBy(SHIMMER_HALF_SWEEP_MS)
        val node = if (capture == Capture.Component) onNodeWithTag(CAPTURED_TAG) else onRoot()
        val theme = if (darkTheme) DARK_SUFFIX else LIGHT_SUFFIX
        node.captureRoboImage("$REFERENCE_DIR$name$theme$REFERENCE_EXTENSION")
    } finally {
        // The capture's loader is process-wide: the next test in this JVM starts without it.
        SingletonImageLoader.reset()
    }
}
