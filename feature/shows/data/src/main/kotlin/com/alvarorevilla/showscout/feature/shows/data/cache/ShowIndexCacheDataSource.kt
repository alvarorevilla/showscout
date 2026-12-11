package com.alvarorevilla.showscout.feature.shows.data.cache

import com.alvarorevilla.showscout.core.architecture.data.cache.InMemoryCache
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.TimeSource

/**
 * The first page of the TVMaze index (the start screen's list), kept for [CACHE_TTL]. One entry,
 * separate from the search cache, so it can never collide with a query.
 */
@Singleton
internal class ShowIndexCacheDataSource @Inject constructor(
    timeSource: TimeSource.WithComparableMarks
) {
    /** Keyed by `Unit`: there is a single entry, with the same TTL and lock as every cache. */
    private val cache = InMemoryCache<Unit, List<Show>>(ttl = CACHE_TTL, timeSource = timeSource)

    /** `null` when absent or expired; the repository then fetches from the network. */
    suspend fun get(): List<Show>? = cache.get(Unit)

    /** Called only after a successful fetch: failures are never cached. */
    suspend fun save(shows: List<Show>) = cache.put(Unit, shows)
}
