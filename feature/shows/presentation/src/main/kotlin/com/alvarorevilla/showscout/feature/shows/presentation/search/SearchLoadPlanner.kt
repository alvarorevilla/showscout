package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.annotation.MainThread
import com.alvarorevilla.showscout.core.architecture.presentation.mvi.LatestAttemptRunner
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** Typed text waits this long before its request, so fast typing sends one request. */
internal const val DEBOUNCE_MS = 350L

/**
 * Decides which search load runs; each new load cancels the previous one. Only a typed valid query
 * waits [DEBOUNCE_MS]. Main thread only. See decision "Search load planner".
 */
internal class SearchLoadPlanner(initialQuery: String) {

    private val loads = LatestAttemptRunner(Load(initialQuery, waitsDebounce = false))

    /** The load whose debounce is over, or `null` before the first. */
    private var started: Load? = null

    @MainThread
    fun type(query: String) = loads.replace(
        Load(query, waitsDebounce = SearchQuery.parse(query) is SearchQuery.Parsed.Valid)
    )

    /** Keyboard Search: runs the requested search now, unless it has already started. */
    @MainThread
    fun submit() {
        val requested = loads.requested
        if (requested != started) loads.replace(Load(requested.query, waitsDebounce = false))
    }

    @MainThread
    fun retry() = loads.replace(Load(loads.requested.query, waitsDebounce = false))

    /** One collector only: the debounce is the load's first step, so a keystroke cancels it. */
    @MainThread
    fun <R> results(fetch: (query: String) -> Flow<R>): Flow<R> = loads.results { load ->
        flow {
            if (load.waitsDebounce) delay(DEBOUNCE_MS)
            started = load
            emitAll(fetch(load.query))
        }
    }

    /** A plain class: a load that ran is never equal to a newer pending load of the same text. */
    private class Load(val query: String, val waitsDebounce: Boolean)
}
