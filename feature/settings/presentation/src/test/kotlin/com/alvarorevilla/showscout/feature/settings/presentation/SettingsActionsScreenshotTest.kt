package com.alvarorevilla.showscout.feature.settings.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.alvarorevilla.showscout.core.designsystem.testing.Capture
import com.alvarorevilla.showscout.core.designsystem.testing.ScoutScreenshots
import com.alvarorevilla.showscout.core.designsystem.testing.captureScout
import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Spec A6: the flag of the current language and the icon of the current theme, light and dark. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScoutScreenshots.DEVICE_QUALIFIERS)
class SettingsActionsScreenshotTest(private val darkTheme: Boolean) {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN Spanish and English WHEN rendered THEN match the reference`() =
        composeRule.captureScout(ACTIONS, darkTheme, Capture.Component) {
            listOf(AppLanguage.Spanish, AppLanguage.English).forEach { language ->
                Row {
                    SettingsActionsContent(language = language, darkTheme = darkTheme, onEvent = {})
                }
            }
        }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = ScoutScreenshots.THEME_PARAMETER)
        fun themes() = ScoutScreenshots.THEMES

        private const val ACTIONS = "settings_actions"
    }
}
