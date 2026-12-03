package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.shows.domain.error.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import javax.inject.Inject

/**
 * Loads one show by id. No business rule today; it exists so the ViewModel depends on the domain
 * operation, not on the repository, and so a rule can be added without touching presentation.
 */
class GetShowUseCase @Inject constructor(private val repository: ShowRepository) :
    UseCase<Int, ShowOutcome<Show>> {

    override suspend fun invoke(params: Int): ShowOutcome<Show> = repository.getById(params)
}
