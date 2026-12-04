package com.alvarorevilla.showscout.feature.settings.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import javax.inject.Inject

/** Switches from the language shown ([params]) to the other one. */
class ToggleLanguageUseCase @Inject constructor(private val repository: SettingsRepository) :
    UseCase<AppLanguage, Unit> {

    override suspend fun invoke(params: AppLanguage) = repository.setLanguage(params.other())
}
