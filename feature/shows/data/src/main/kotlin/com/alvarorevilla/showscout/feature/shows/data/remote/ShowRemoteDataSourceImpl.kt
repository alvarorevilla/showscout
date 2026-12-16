package com.alvarorevilla.showscout.feature.shows.data.remote

import com.alvarorevilla.showscout.core.architecture.data.datasource.BaseDataSource
import com.alvarorevilla.showscout.core.common.dispatchers.AppDispatchers
import com.alvarorevilla.showscout.core.common.log.Logger
import com.alvarorevilla.showscout.feature.shows.data.mapper.toDomain
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import javax.inject.Inject

private const val INVALID_SHOW = "The API returned a show without id or name"
private const val TAG = "ShowRemoteDataSourceImpl"
private const val ITEMS_DROPPED = "Invalid TVMaze items dropped: "

private const val DROPPED_OF_TOTAL = " of "

/** Maps inside `safeCall` too, so a mapping failure is a `DataError`, never a crash. */
internal class ShowRemoteDataSourceImpl @Inject constructor(
    private val api: TvMazeApi,
    dispatchers: AppDispatchers,
    logger: Logger
) : BaseDataSource(dispatchers, logger),
    ShowRemoteDataSource {

    override suspend fun searchShows(query: String): ShowOutcome<List<Show>> = safeCall {
        api.searchShows(query).toValidShows { it.show?.toDomain() }
    }

    override suspend fun getShowIndex(): ShowOutcome<List<Show>> = safeCall {
        api.getShowIndex().toValidShows { it.toDomain() }
    }

    override suspend fun getShowById(id: Int): ShowOutcome<Show> = safeCall {
        requireNotNull(api.getShowById(id).toDomain()) { INVALID_SHOW }
    }

    /**
     * The valid items, each id once; the count dropped is logged. See decision "Dropped API
     * items".
     */
    private fun <T> List<T>.toValidShows(toShow: (T) -> Show?): List<Show> {
        val shows = mapNotNull(toShow)
        val dropped = size - shows.size
        if (dropped > 0) logger.warn(TAG, "$ITEMS_DROPPED$dropped$DROPPED_OF_TOTAL$size")
        return shows.distinctBy(Show::id)
    }
}
