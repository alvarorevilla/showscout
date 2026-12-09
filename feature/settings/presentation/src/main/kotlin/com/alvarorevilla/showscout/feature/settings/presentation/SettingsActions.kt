package com.alvarorevilla.showscout.feature.settings.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.component.ScoutIconButton
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings

/**
 * The theme switch, for the top bar of the main screen. [settings] and [onEvent] come from the
 * activity's [SettingsViewModel], the one that applies the theme, so a tap shows on the next frame.
 */
@Composable
fun SettingsActions(settings: AppSettings, onEvent: (SettingsEvent) -> Unit) {
    // The theme applied (the same rule as MainActivity), not the colors: the icon must match it.
    SettingsActionsContent(
        darkTheme = settings.darkTheme ?: isSystemInDarkTheme(),
        onEvent = onEvent
    )
}

/**
 * The icon of the current theme (owner decision: it shows what is active). Its label says the state
 * and what the tap does.
 */
@Composable
internal fun SettingsActionsContent(darkTheme: Boolean, onEvent: (SettingsEvent) -> Unit) {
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
        contentDescription = stringResource(R.string.settings_cd_theme, shownTheme, otherTheme),
        onClick = { onEvent(SettingsEvent.ToggleTheme(shownDark = darkTheme)) }
    )
}

@PreviewLightDark
@Composable
private fun SettingsActionsPreview() = ScoutTheme {
    SettingsActionsContent(darkTheme = false, onEvent = {})
}
