package com.alvarorevilla.showscout.feature.settings.domain.usecase

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/**
 * The settings now and on every change: the theme of the whole app and its switch read them.
 * Returns a cold `Flow`, so it is a plain function: the one use case outside `UseCase`, whose
 * `suspend` shape fits a single answer. *Rejected:* `suspend` returning a `Flow` (nothing to wait
 * for before the flow exists).
 */
public class ObserveSettingsUseCase @Inject constructor(
    private val repository: SettingsRepository
) {

    public operator fun invoke(): Flow<AppSettings> = repository.settings
}
