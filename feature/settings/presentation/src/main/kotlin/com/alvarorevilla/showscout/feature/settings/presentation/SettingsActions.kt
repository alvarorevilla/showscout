package com.alvarorevilla.showscout.feature.settings.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alvarorevilla.showscout.core.designsystem.component.ScoutFlag
import com.alvarorevilla.showscout.core.designsystem.component.ScoutFlagButton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutIconButton
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage

/**
 * The language and theme switches, for the top bar of the main screen. Stateful: reads the settings
 * from [SettingsViewModel]. Shows nothing until the settings are read (a few ms after start).
 */
@Composable
fun SettingsActions(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    state.settings?.let { settings ->
        // The theme applied (the same rule as MainActivity), not the animated colors: the icon must
        // not flip half-way through the fade.
        val darkTheme = settings.darkTheme ?: isSystemInDarkTheme()
        SettingsActionsContent(
            language = settings.language,
            darkTheme = darkTheme,
            onEvent = viewModel::onEvent
        )
    }
}

/**
 * The flag of the current language and the icon of the current theme (owner decision: both show what
 * is active). Each label says the state and what the tap does.
 */
@Composable
internal fun SettingsActionsContent(
    language: AppLanguage,
    darkTheme: Boolean,
    onEvent: (SettingsEvent) -> Unit
) {
    val current = stringResource(language.nameRes)
    val other = stringResource(language.other().nameRes)
    ScoutFlagButton(
        flag = language.flag,
        contentDescription = stringResource(R.string.settings_cd_language, current, other),
        onClick = { onEvent(SettingsEvent.ToggleLanguage) }
    )
    val dark = darkTheme
    val shownTheme =
        stringResource(if (dark) R.string.settings_theme_dark else R.string.settings_theme_light)
    val otherTheme =
        stringResource(if (dark) R.string.settings_theme_light else R.string.settings_theme_dark)
    ScoutIconButton(
        icon = if (dark) ScoutIcons.DarkMode else ScoutIcons.LightMode,
        contentDescription = stringResource(R.string.settings_cd_theme, shownTheme, otherTheme),
        onClick = { onEvent(SettingsEvent.ToggleTheme(shownDark = dark)) }
    )
}

private val AppLanguage.flag: ScoutFlag
    get() = when (this) {
        AppLanguage.Spanish -> ScoutFlag.Spain
        AppLanguage.English -> ScoutFlag.UnitedKingdom
    }

private val AppLanguage.nameRes: Int
    get() = when (this) {
        AppLanguage.Spanish -> R.string.settings_language_spanish
        AppLanguage.English -> R.string.settings_language_english
    }

@PreviewLightDark
@Composable
private fun SettingsActionsPreview() = ScoutTheme {
    SettingsActionsContent(language = AppLanguage.Spanish, darkTheme = false, onEvent = {})
}
