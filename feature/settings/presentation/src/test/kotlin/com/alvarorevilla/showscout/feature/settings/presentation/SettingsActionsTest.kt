package com.alvarorevilla.showscout.feature.settings.presentation

import android.content.Context
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Spec A6: the switch says the current theme and what the tap does, and sends its event. */
@RunWith(AndroidJUnit4::class)
class SettingsActionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val events = mutableListOf<SettingsEvent>()

    private fun render(darkTheme: Boolean) = composeRule.setContent {
        ScoutTheme(darkTheme = darkTheme) {
            SettingsActionsContent(darkTheme = darkTheme, onEvent = { events += it })
        }
    }

    private fun themeLabel(current: Int, other: Int) = context.getString(
        R.string.settings_cd_theme,
        context.getString(current),
        context.getString(other)
    )

    @Test
    fun `GIVEN light shown WHEN the theme is tapped THEN its label and ToggleTheme from light`() {
        // Given
        render(darkTheme = false)

        // When
        composeRule.onNodeWithContentDescription(
            themeLabel(R.string.settings_theme_light, R.string.settings_theme_dark)
        )
            .assertTouchSizeIsAtLeast(MIN_TOUCH).performClick()

        // Then
        assertEquals(listOf<SettingsEvent>(SettingsEvent.ToggleTheme(shownDark = false)), events)
    }

    @Test
    fun `GIVEN dark shown WHEN the theme is tapped THEN ToggleTheme from dark`() {
        // Given
        render(darkTheme = true)

        // When
        composeRule.onNodeWithContentDescription(
            themeLabel(R.string.settings_theme_dark, R.string.settings_theme_light)
        )
            .performClick()

        // Then
        assertEquals(listOf<SettingsEvent>(SettingsEvent.ToggleTheme(shownDark = true)), events)
    }

    /** Touch area (what a finger can hit), which Material extends beyond the drawn 40 dp. */
    private fun SemanticsNodeInteraction.assertTouchSizeIsAtLeast(
        min: Dp
    ): SemanticsNodeInteraction {
        val bounds = fetchSemanticsNode().touchBoundsInRoot
        with(composeRule.density) {
            assertTrue(
                bounds.width.toDp() >= min && bounds.height.toDp() >= min,
                TOUCH_TOO_SMALL + bounds
            )
        }
        return this
    }

    private companion object {
        const val TOUCH_TOO_SMALL = "Touch target below 48 dp: "
        val MIN_TOUCH = 48.dp
    }
}
