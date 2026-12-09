package com.alvarorevilla.showscout.feature.settings.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * Stores the opposite of the theme shown ([params]: `true` when dark is shown). Takes what is shown,
 * not what is stored: while the app follows the system, nothing is stored yet.
 */
class ToggleThemeUseCase @Inject constructor(private val repository: SettingsRepository) :
    UseCase<Boolean, Unit> {

    override suspend fun invoke(params: Boolean) = repository.setDarkTheme(!params)
}
