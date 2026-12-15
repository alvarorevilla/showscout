package com.alvarorevilla.showscout.feature.settings.presentation

import android.content.Context
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.testing.assertTouchTargetIsAtLeast
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The switch says the current theme and what the tap does, and sends its event. */
@RunWith(AndroidJUnit4::class)
class SettingsActionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val events = mutableListOf<SettingsEvent>()

    private fun render(darkTheme: Boolean) = composeRule.setContent {
        ScoutTheme(darkTheme = darkTheme) {
            SettingsActions(darkTheme = darkTheme, onEvent = { events += it })
        }
    }

    private fun themeLabel(current: Int, other: Int) = context.getString(
        R.string.settings_theme_switch,
        context.getString(current),
        context.getString(other)
    )

    @Test
    fun `GIVEN light shown WHEN the theme is tapped THEN its label, a 48 dp target and the dark mode chosen`() {
        // Given
        render(darkTheme = false)

        // When
        composeRule.onNodeWithContentDescription(
            themeLabel(R.string.settings_theme_light, R.string.settings_theme_dark)
        )
            .assertTouchTargetIsAtLeast(composeRule.density).performClick()

        // Then
        assertEquals(listOf<SettingsEvent>(SettingsEvent.SetThemeMode(ThemeMode.Dark)), events)
    }

    @Test
    fun `GIVEN dark shown WHEN the theme is tapped THEN the light mode chosen`() {
        // Given
        render(darkTheme = true)

        // When
        composeRule.onNodeWithContentDescription(
            themeLabel(R.string.settings_theme_dark, R.string.settings_theme_light)
        )
            .performClick()

        // Then
        assertEquals(listOf<SettingsEvent>(SettingsEvent.SetThemeMode(ThemeMode.Light)), events)
    }
}
