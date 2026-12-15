package com.alvarorevilla.showscout.feature.settings.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.component.ScoutIconButton
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode

/**
 * The theme switch, for the top bar of the search screen. The icon shows the theme applied
 * ([darkTheme], worked out once by `MainActivity`); the label says the state and what a tap does.
 * A tap asks for the opposite mode, so the switch never offers System: the first tap leaves it.
 */
@Composable
internal fun SettingsActions(
    darkTheme: Boolean,
    onEvent: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val shownTheme =
        stringResource(
            if (darkTheme) R.string.settings_theme_dark else R.string.settings_theme_light
        )
    val otherTheme =
        stringResource(
            if (darkTheme) R.string.settings_theme_light else R.string.settings_theme_dark
        )
    ScoutIconButton(
        icon = if (darkTheme) ScoutIcons.DarkMode else ScoutIcons.LightMode,
        contentDescription = stringResource(R.string.settings_theme_switch, shownTheme, otherTheme),
        onClick = {
            onEvent(SettingsEvent.SetThemeMode(if (darkTheme) ThemeMode.Light else ThemeMode.Dark))
        },
        modifier = modifier
    )
}

/** Light and dark: the switch shows the theme on screen (sun in light, moon in dark). */
@PreviewLightDark
@Composable
private fun SettingsActionsPreview() {
    val dark = isSystemInDarkTheme()
    ScoutTheme(darkTheme = dark) { SettingsActions(darkTheme = dark, onEvent = {}) }
}
