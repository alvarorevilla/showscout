package com.alvarorevilla.showscout.feature.shows.data.remote

import com.alvarorevilla.showscout.core.architecture.data.datasource.BaseDataSource
import com.alvarorevilla.showscout.core.common.dispatchers.AppDispatchers
import com.alvarorevilla.showscout.core.common.log.Logger
import com.alvarorevilla.showscout.feature.shows.data.mapper.toDomain
import com.alvarorevilla.showscout.feature.shows.domain.error.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import javax.inject.Inject

private const val INVALID_SHOW = "The API returned a show without id or name"

/**
 * TVMaze-backed [ShowRemoteDataSource]. Every call runs inside `safeCall` (io dispatcher, errors
 * mapped once, cancellation rethrown), and mapping happens inside it too, so a mapping failure is
 * a `DataError` and never a crash.
 */
internal class ShowRemoteDataSourceImpl @Inject constructor(
    private val api: TvMazeApi,
    dispatchers: AppDispatchers,
    logger: Logger
) : BaseDataSource(dispatchers, logger),
    ShowRemoteDataSource {

    /** Invalid items are dropped; the rest of the list is still shown. */
    override suspend fun search(query: String): ShowOutcome<List<Show>> = safeCall {
        api.searchShows(query).mapNotNull { it.show?.toDomain() }
    }

    /** Invalid items are dropped, as in [search]. */
    override suspend fun getIndex(page: Int): ShowOutcome<List<Show>> = safeCall {
        api.getShowIndex(page).mapNotNull { it.toDomain() }
    }

    /** A single invalid show has nothing to fall back to: it becomes `DataError.Unknown`. */
    override suspend fun getById(id: Int): ShowOutcome<Show> = safeCall {
        requireNotNull(api.getShow(id).toDomain()) { INVALID_SHOW }
    }
}
