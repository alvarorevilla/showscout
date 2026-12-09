package com.alvarorevilla.showscout.feature.settings.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** The settings now and on every change: the theme of the whole app and the switches read it. */
class ObserveSettingsUseCase @Inject constructor(private val repository: SettingsRepository) :
    UseCase<Unit, Flow<AppSettings>> {

    override suspend fun invoke(params: Unit): Flow<AppSettings> = repository.settings
}
