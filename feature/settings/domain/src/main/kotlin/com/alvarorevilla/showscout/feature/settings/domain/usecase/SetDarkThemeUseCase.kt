package com.alvarorevilla.showscout.feature.settings.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * Stores the theme the user picked ([params]: `true` for dark); from then on it no longer follows
 * the system.
 */
class SetDarkThemeUseCase @Inject constructor(private val repository: SettingsRepository) :
    UseCase<Boolean, Unit> {

    override suspend fun invoke(params: Boolean) = repository.setDarkTheme(params)
}
