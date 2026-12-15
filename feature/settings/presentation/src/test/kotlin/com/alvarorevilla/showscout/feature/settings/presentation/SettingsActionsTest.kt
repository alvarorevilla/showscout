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
import com.alvarorevilla.showscout.feature.settings.presentation.testing.themeSwitchLabel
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

    private fun switch(darkTheme: Boolean) =
        composeRule.onNodeWithContentDescription(themeSwitchLabel(context, darkTheme))

    @Test
    fun `GIVEN light shown WHEN rendered THEN labeled light, switching to dark`() {
        // When
        render(darkTheme = false)

        // Then
        switch(darkTheme = false).assertExists()
    }

    @Test
    fun `GIVEN light shown WHEN rendered THEN a 48 dp touch target`() {
        // When
        render(darkTheme = false)

        // Then
        switch(darkTheme = false).assertTouchTargetIsAtLeast(composeRule.density)
    }

    @Test
    fun `GIVEN light shown WHEN the theme is tapped THEN the dark mode chosen`() {
        // Given
        render(darkTheme = false)

        // When
        switch(darkTheme = false).performClick()

        // Then
        assertEquals(listOf<SettingsEvent>(SettingsEvent.SetThemeMode(ThemeMode.Dark)), events)
    }

    @Test
    fun `GIVEN dark shown WHEN the theme is tapped THEN the light mode chosen`() {
        // Given
        render(darkTheme = true)

        // When
        switch(darkTheme = true).performClick()

        // Then
        assertEquals(listOf<SettingsEvent>(SettingsEvent.SetThemeMode(ThemeMode.Light)), events)
    }
}
