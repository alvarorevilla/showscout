package com.alvarorevilla.showscout.feature.settings.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.component.ScoutIconButton
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

/**
 * The theme switch, for the top bar of the main screen. Shows the icon of the theme applied
 * ([darkTheme], worked out once by `MainActivity`; the icon shows what is active, the label what a
 * tap does), and a
 * label with the state and what the tap does. A tap asks for the opposite.
 */
@Composable
fun SettingsActions(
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
        contentDescription = stringResource(R.string.settings_cd_theme, shownTheme, otherTheme),
        onClick = { onEvent(SettingsEvent.SetDarkTheme(dark = !darkTheme)) },
        modifier = modifier
    )
}

@PreviewLightDark
@Composable
private fun SettingsActionsPreview() = ScoutTheme {
    SettingsActions(darkTheme = false, onEvent = {})
}
