package com.alvarorevilla.showscout.feature.settings.presentation

import android.content.Context
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Spec A6: each button says its current state and what the tap does, and sends its event. */
@RunWith(AndroidJUnit4::class)
class SettingsActionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val events = mutableListOf<SettingsEvent>()

    private fun render(language: AppLanguage, darkTheme: Boolean) = composeRule.setContent {
        ScoutTheme(darkTheme = darkTheme) {
            SettingsActionsContent(language = language, onEvent = { events += it })
        }
    }

    private fun languageLabel(current: Int, other: Int) = context.getString(
        R.string.settings_cd_language,
        context.getString(current),
        context.getString(other)
    )

    private fun themeLabel(current: Int, other: Int) = context.getString(
        R.string.settings_cd_theme,
        context.getString(current),
        context.getString(other)
    )

    @Test
    fun `GIVEN Spanish WHEN the flag is tapped THEN its label and ToggleLanguage`() {
        // Given
        render(AppLanguage.Spanish, darkTheme = false)

        // When
        composeRule.onNodeWithContentDescription(
            languageLabel(R.string.settings_language_spanish, R.string.settings_language_english)
        ).assertWidthIsAtLeast(MIN_TOUCH).assertHeightIsAtLeast(MIN_TOUCH).performClick()

        // Then
        assertEquals(listOf<SettingsEvent>(SettingsEvent.ToggleLanguage), events)
    }

    @Test
    fun `GIVEN English WHEN rendered THEN the flag says English`() {
        // When
        render(AppLanguage.English, darkTheme = false)

        // Then
        composeRule.onNodeWithContentDescription(
            languageLabel(R.string.settings_language_english, R.string.settings_language_spanish)
        ).assertExists()
    }

    @Test
    fun `GIVEN light shown WHEN the theme is tapped THEN its label and ToggleTheme from light`() {
        // Given
        render(AppLanguage.Spanish, darkTheme = false)

        // When
        composeRule.onNodeWithContentDescription(
            themeLabel(R.string.settings_theme_light, R.string.settings_theme_dark)
        )
            .assertWidthIsAtLeast(MIN_TOUCH).assertHeightIsAtLeast(MIN_TOUCH).performClick()

        // Then
        assertEquals(listOf<SettingsEvent>(SettingsEvent.ToggleTheme(shownDark = false)), events)
    }

    @Test
    fun `GIVEN dark shown WHEN the theme is tapped THEN ToggleTheme from dark`() {
        // Given
        render(AppLanguage.Spanish, darkTheme = true)

        // When
        composeRule.onNodeWithContentDescription(
            themeLabel(R.string.settings_theme_dark, R.string.settings_theme_light)
        )
            .performClick()

        // Then
        assertEquals(listOf<SettingsEvent>(SettingsEvent.ToggleTheme(shownDark = true)), events)
    }

    private companion object {
        val MIN_TOUCH = 48.dp
    }
}
