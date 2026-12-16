package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.core.architecture.presentation.LatestAttemptRunner
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** Typed text waits this long before its request, so fast typing sends one request. */
internal const val DEBOUNCE_MS = 350L

/**
 * Decides which search load runs; a [LatestAttemptRunner] runs it, so each new load cancels the
 * previous one. Only a typed valid query waits [DEBOUNCE_MS]; [submit] and [retry] run at once.
 * Plain state, no lock: every call comes from the main thread. See decision "Search load planner".
 *
 * @param initialQuery the normalized query the field starts with (blank, or restored after process
 *   death): it loads at once, without the debounce.
 */
internal class SearchLoadPlanner(initialQuery: String) {

    private val loads = LatestAttemptRunner(Load(initialQuery, waitsDebounce = false))

    /** The load whose request has started (its debounce is over), or `null` before the first. */
    private var started: Load? = null

    /** A new search, [query] (normalized, other than the requested one), replaces the load. */
    fun type(query: String) = loads.replace(
        Load(query, waitsDebounce = SearchQuery.parse(query) is SearchQuery.Parsed.Valid)
    )

    /** Keyboard Search: now, if the requested search has not run yet (after an error: [retry]). */
    fun submit() {
        val requested = loads.requested
        if (requested != started) loads.replace(Load(requested.query, waitsDebounce = false))
    }

    /** Retry: the requested search again, now. */
    fun retry() = loads.replace(Load(loads.requested.query, waitsDebounce = false))

    /**
     * The results of the requested loads, each from [fetch] for its query. Only a typed load waits,
     * as its first step, so the old request never outlives the keystroke. One collector only (the
     * ViewModel's): the planner records the started load here.
     */
    fun <R> results(fetch: (query: String) -> Flow<R>): Flow<R> = loads.results { load ->
        flow {
            if (load.waitsDebounce) delay(DEBOUNCE_MS)
            started = load
            emitAll(fetch(load.query))
        }
    }

    /**
     * One load: the normalized [query] and whether it waits for the debounce. A plain class, so two
     * loads are equal only if they are the same one: a load that ran is never mistaken for a newer
     * load of the same text whose debounce is still pending.
     */
    private class Load(val query: String, val waitsDebounce: Boolean)
}
