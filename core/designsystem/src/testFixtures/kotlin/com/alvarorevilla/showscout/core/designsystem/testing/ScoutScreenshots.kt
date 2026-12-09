package com.alvarorevilla.showscout.core.designsystem.testing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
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
    const val DEVICE_QUALIFIERS = "w411dp-h891dp-xxhdpi"

    /** Parameter name shown in the test report. */
    const val THEME_PARAMETER = "dark={0}"

    /** Light, then dark. */
    val THEMES: List<Array<Any>> = listOf(arrayOf(false), arrayOf(true))
}

/** What is captured: a component at its own size, or the whole screen. */
enum class Capture { Component, Screen }

/**
 * Renders [content] in `ScoutTheme` (light or dark, fixed by [darkTheme]: never the machine's setting),
 * freezes the clock half a shimmer sweep in for both capture modes (deterministic, and the highlight
 * is visible; screens without animations are unaffected), puts the [posters] (test resource paths,
 * used as image URLs by the test data) in Coil's memory cache, and
 * saves `src/test/screenshots/<name>_<light|dark>.png`. Re-record with `recordRoborazziDebug` only
 * after an intended visual change.
 */
fun ComposeContentTestRule.captureScout(
    name: String,
    darkTheme: Boolean,
    capture: Capture = Capture.Screen,
    posters: List<String> = emptyList(),
    content: @Composable () -> Unit
) {
    mainClock.autoAdvance = false
    setContent {
        // Before the first image is composed, so posters draw on the first frame.
        val context = LocalContext.current
        remember { ScoutPosters.seed(context, posters) }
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
}
