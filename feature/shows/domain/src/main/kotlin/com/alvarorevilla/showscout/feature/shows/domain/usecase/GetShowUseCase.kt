package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import javax.inject.Inject

class GetShowUseCase @Inject constructor(private val repository: ShowRepository) :
    UseCase<Int, ShowOutcome<Show>> {

    override suspend fun invoke(params: Int): ShowOutcome<Show> = repository.getById(params)
}
