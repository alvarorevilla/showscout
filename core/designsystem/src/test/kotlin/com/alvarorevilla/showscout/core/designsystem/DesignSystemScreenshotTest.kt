package com.alvarorevilla.showscout.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.component.ScoutAsyncImage
import com.alvarorevilla.showscout.core.designsystem.component.ScoutButton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutIcon
import com.alvarorevilla.showscout.core.designsystem.component.ScoutIconButton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutRating
import com.alvarorevilla.showscout.core.designsystem.component.ScoutScaffold
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSearchField
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSectionTitle
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSkeleton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutText
import com.alvarorevilla.showscout.core.designsystem.component.ScoutTextButton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutTopAppBar
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.testing.Capture
import com.alvarorevilla.showscout.core.designsystem.testing.ScoutScreenshots
import com.alvarorevilla.showscout.core.designsystem.testing.captureScout
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One reference image per `Scout*` component and variant, in light and dark. Re-record with
 * `recordRoborazziDebug` only after an intended visual change, and review the image diff in the PR.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScoutScreenshots.DEVICE_QUALIFIERS)
class DesignSystemScreenshotTest(private val darkTheme: Boolean) {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN buttons WHEN rendered THEN match the reference`() = capture(BUTTONS) {
        Column {
            ScoutButton(text = LABEL, onClick = {})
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
        val noSearch: () -> Unit = {}
        Column(Modifier.width(BAR_WIDTH)) {
            ScoutSearchField(
                TextFieldState(EMPTY),
                noSearch,
                placeholder = HINT,
                Modifier.fillMaxWidth()
            )
            ScoutSearchField(
                TextFieldState(QUERY),
                noSearch,
                placeholder = HINT,
                Modifier.fillMaxWidth()
            )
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

    @Test
    fun `GIVEN icon buttons WHEN rendered THEN match the reference`() = capture(ICON_BUTTONS) {
        Row {
            ScoutIconButton(ScoutIcons.LightMode, contentDescription = LABEL, onClick = {})
            ScoutIconButton(ScoutIcons.DarkMode, contentDescription = LABEL, onClick = {})
        }
    }

    @Test
    fun `GIVEN a section title WHEN rendered THEN matches the reference`() =
        capture(SECTION_TITLE) { ScoutSectionTitle(SECTION) }

    @Test
    fun `GIVEN a scaffold WHEN rendered THEN top bar and body match the reference`() =
        composeRule.captureScout(SCAFFOLD, darkTheme, Capture.Screen) {
            ScoutScaffold(topBar = { ScoutTopAppBar(title = TITLE, onBack = {}) }) { padding ->
                ScoutText(LABEL, Modifier.padding(padding))
            }
        }

    private fun capture(name: String, content: @Composable () -> Unit) =
        composeRule.captureScout(name, darkTheme, Capture.Component, content = content)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = ScoutScreenshots.THEME_PARAMETER)
        fun themes() = ScoutScreenshots.THEMES

        private const val BUTTONS = "scout_button"
        private const val TOP_APP_BARS = "scout_top_app_bar"
        private const val SEARCH_FIELDS = "scout_search_field"
        private const val ASYNC_IMAGE = "scout_async_image"
        private const val SKELETON = "scout_skeleton"
        private const val ICONS = "scout_icons"
        private const val TEXT = "scout_text"
        private const val ICON_BUTTONS = "scout_icon_button"
        private const val SECTION_TITLE = "scout_section_title"
        private const val SCAFFOLD = "scout_scaffold"
        private const val SECTION = "Summary"
        private const val RATING = 8.0
        private const val LABEL = "Retry"
        private const val TITLE = "ShowScout"
        private const val EMPTY = ""
        private const val QUERY = "from"
        private const val HINT = "Search for a show"
        private val BAR_WIDTH = 360.dp
        private val POSTER = 96.dp
        private val LINE = 16.dp
    }
}

/** Every icon of [ScoutIcons], so a wrong or missing drawable shows up in the image diff. */
@Composable
private fun ScoutIconsSample() {
    val icons = with(ScoutIcons) {
        listOf(
            Search, Clear, Back, Offline, Error, NoResults,
            Star, Poster, BrokenImage, LightMode, DarkMode
        )
    }
    Row { icons.forEach { icon -> Icon(icon, contentDescription = null) } }
}
