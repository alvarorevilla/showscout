package com.alvarorevilla.showscout.feature.shows.data.repository

import com.alvarorevilla.showscout.core.architecture.data.repository.BaseRepository
import com.alvarorevilla.showscout.feature.shows.data.cache.ShowDetailCacheDataSource
import com.alvarorevilla.showscout.feature.shows.data.cache.ShowIndexCacheDataSource
import com.alvarorevilla.showscout.feature.shows.data.cache.ShowSearchCacheDataSource
import com.alvarorevilla.showscout.feature.shows.data.remote.ShowRemoteDataSource
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import javax.inject.Inject

/**
 * Cache-first [ShowRepository]: a valid cached entry is returned without network; otherwise the
 * remote result is returned and stored only when it is a success. The single entry point that
 * coordinates the sources, so no caller can read the network around the cache.
 */
internal class ShowRepositoryImpl @Inject constructor(
    private val remote: ShowRemoteDataSource,
    private val searchCache: ShowSearchCacheDataSource,
    private val detailCache: ShowDetailCacheDataSource,
    private val indexCache: ShowIndexCacheDataSource
) : BaseRepository(),
    ShowRepository {

    /**
     * [query] arrives normalized by the use case (trimmed, single spaces); the key only ignores
     * case, and the request keeps the user's casing.
     */
    override suspend fun search(query: String): ShowOutcome<List<Show>> = cacheFirst(
        key = query.lowercase(),
        read = searchCache::get,
        write = searchCache::save,
        fetch = { remote.search(query) }
    )

    override suspend fun getIndex(): ShowOutcome<List<Show>> = cacheFirst(
        key = Unit,
        read = { indexCache.get() },
        write = { _, shows -> indexCache.save(shows) },
        fetch = { remote.getIndex() }
    )

    override suspend fun getById(id: Int): ShowOutcome<Show> = cacheFirst(
        key = id,
        read = detailCache::get,
        write = detailCache::save,
        fetch = { remote.getById(id) }
    )
}
