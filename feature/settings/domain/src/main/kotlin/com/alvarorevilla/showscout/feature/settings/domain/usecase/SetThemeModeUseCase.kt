package com.alvarorevilla.showscout.feature.settings.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * Stores the theme mode the user picked ([params]); from then on a chosen Light or Dark no longer
 * follows the system.
 */
public class SetThemeModeUseCase @Inject constructor(private val repository: SettingsRepository) :
    UseCase<ThemeMode, Unit> {

    override suspend fun invoke(params: ThemeMode): Unit = repository.setThemeMode(params)
}
