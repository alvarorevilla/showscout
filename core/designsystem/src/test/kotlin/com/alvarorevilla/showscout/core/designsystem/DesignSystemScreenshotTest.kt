package com.alvarorevilla.showscout.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.component.ScoutAsyncImage
import com.alvarorevilla.showscout.core.designsystem.component.ScoutButton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutIcon
import com.alvarorevilla.showscout.core.designsystem.component.ScoutRating
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSearchField
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSkeleton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutText
import com.alvarorevilla.showscout.core.designsystem.component.ScoutTextButton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutTopAppBar
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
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
 * Spec A8: one reference image per `Scout*` component and variant, in light and dark. Dynamic color
 * is off so the output does not depend on the machine. Re-record with `recordRoborazziDebug` only
 * after an intended visual change, and review the image diff in the PR.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DEVICE_QUALIFIERS)
class DesignSystemScreenshotTest(private val darkTheme: Boolean) {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN buttons WHEN rendered THEN match the reference`() = capture(BUTTONS) {
        Column {
            ScoutButton(text = LABEL, onClick = {})
            ScoutButton(text = LABEL, onClick = {}, enabled = false)
        }
    }

    @Test
    fun `GIVEN top bars WHEN rendered THEN match the reference`() = capture(TOP_APP_BARS) {
        Column(Modifier.width(BAR_WIDTH)) {
            ScoutTopAppBar(title = TITLE)
            ScoutTopAppBar(title = TITLE, onBack = {})
        }
    }

    @Test
    fun `GIVEN search fields WHEN rendered THEN match the reference`() = capture(SEARCH_FIELDS) {
        Column(Modifier.width(BAR_WIDTH)) {
            ScoutSearchField(EMPTY, onQueryChange = {
            }, onSearch = {}, placeholder = HINT, Modifier.fillMaxWidth())
            ScoutSearchField(QUERY, onQueryChange = {
            }, onSearch = {}, placeholder = HINT, Modifier.fillMaxWidth())
        }
    }

    @Test
    fun `GIVEN a missing image WHEN rendered THEN the placeholder matches the reference`() =
        capture(ASYNC_IMAGE) {
            ScoutAsyncImage(url = null, contentDescription = null, Modifier.size(POSTER))
        }

    @Test
    fun `GIVEN text, icon, text button WHEN rendered THEN match the reference`() = capture(TEXT) {
        Column {
            ScoutText(TITLE, style = ScoutTheme.typography.titleMedium)
            ScoutText(
                LABEL,
                style = ScoutTheme.typography.bodyMedium,
                color = ScoutTheme.colors.onSurfaceVariant
            )
            ScoutIcon(ScoutIcons.Star, contentDescription = null, tint = ScoutTheme.colors.primary)
            ScoutRating(RATING)
            ScoutTextButton(text = LABEL, onClick = {})
        }
    }

    @Test
    fun `GIVEN a skeleton WHEN rendered THEN matches the reference`() =
        capture(SKELETON) { ScoutSkeleton(Modifier.size(width = BAR_WIDTH, height = LINE)) }

    @Test
    fun `GIVEN the icon set WHEN rendered THEN matches the reference`() = capture(ICONS) {
        Column { ScoutIconsSample() }
    }

    /** Captures [content] on a themed surface, with animations frozen at their first frame. */
    private fun capture(name: String, content: @Composable () -> Unit) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScoutTheme(darkTheme = darkTheme, dynamicColor = false) {
                Surface(Modifier.testTag(CAPTURED)) {
                    Column(Modifier.padding(PADDING)) { content() }
                }
            }
        }
        // Frozen clock moved half a shimmer sweep: deterministic, and the highlight is visible.
        composeRule.mainClock.advanceTimeBy(SHIMMER_HALF_SWEEP_MS)
        val theme = if (darkTheme) DARK else LIGHT
        composeRule.onNodeWithTag(CAPTURED).captureRoboImage("$DIR$name$theme$PNG")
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
        private const val CAPTURED = "captured"
        private const val BUTTONS = "scout_button"
        private const val TOP_APP_BARS = "scout_top_app_bar"
        private const val SEARCH_FIELDS = "scout_search_field"
        private const val ASYNC_IMAGE = "scout_async_image"
        private const val SKELETON = "scout_skeleton"
        private const val ICONS = "scout_icons"
        private const val TEXT = "scout_text"
        private const val RATING = 8.0
        private const val LABEL = "Retry"
        private const val TITLE = "ShowScout"
        private const val EMPTY = ""
        private const val QUERY = "girls"
        private const val HINT = "Search for a show"
        private val PADDING = 8.dp
        private val BAR_WIDTH = 360.dp
        private val POSTER = 96.dp
        private val LINE = 16.dp
    }
}

/** Every icon of [ScoutIcons], so a wrong or missing drawable shows up in the image diff. */
@Composable
private fun ScoutIconsSample() {
    Row { ScoutIcons.all.forEach { icon -> Icon(icon(), contentDescription = null) } }
}
