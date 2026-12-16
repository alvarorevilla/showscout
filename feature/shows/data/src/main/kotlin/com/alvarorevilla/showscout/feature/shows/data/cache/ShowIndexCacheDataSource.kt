package com.alvarorevilla.showscout.feature.shows.data.cache

import com.alvarorevilla.showscout.core.architecture.data.cache.InMemoryCache
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.TimeSource

/** The first page of the TVMaze index, the start screen's list: one entry. */
@Singleton
internal class ShowIndexCacheDataSource @Inject constructor(
    timeSource: TimeSource.WithComparableMarks
) {
    private val cache = InMemoryCache<Unit, List<Show>>(ttl = cacheTtl, timeSource = timeSource)

    suspend fun get(): List<Show>? = cache.get(Unit)

    suspend fun save(shows: List<Show>) = cache.put(Unit, shows)
}
