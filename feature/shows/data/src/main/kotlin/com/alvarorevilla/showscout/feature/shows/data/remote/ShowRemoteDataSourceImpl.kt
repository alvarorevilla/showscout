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

/** Between the dropped count and the total in the log line ("3 of 5"). */
private const val DROPPED_OF_TOTAL = " of "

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

    /** Invalid items are dropped and logged; the rest of the list is still shown. */
    override suspend fun searchShows(query: String): ShowOutcome<List<Show>> = safeCall {
        api.searchShows(query).toValidShows { it.show?.toDomain() }
    }

    /** Invalid items are dropped and logged, as in [searchShows]. */
    override suspend fun getShowIndex(): ShowOutcome<List<Show>> = safeCall {
        api.getShowIndex().toValidShows { it.toDomain() }
    }

    /** A single invalid show has nothing to fall back to: it becomes `DataError.Unknown`. */
    override suspend fun getShowById(id: Int): ShowOutcome<Show> = safeCall {
        requireNotNull(api.getShowById(id).toDomain()) { INVALID_SHOW }
    }

    /**
     * Maps every item and keeps the valid ones, each id once: the lists key their rows by id, and
     * a key used twice crashes a lazy list. The count of invalid items is logged, so a change in
     * the TVMaze schema that empties every list shows up in the log instead of only as "no
     * results".
     * *Rejected:* dropping repeats in presentation, which every list would have to remember.
     */
    private fun <T> List<T>.toValidShows(toShow: (T) -> Show?): List<Show> {
        val shows = mapNotNull(toShow)
        val dropped = size - shows.size
        if (dropped > 0) logger.warn(TAG, "$ITEMS_DROPPED$dropped$DROPPED_OF_TOTAL$size")
        return shows.distinctBy(Show::id)
    }
}
