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
 * Decides which search load runs; a [LatestAttemptRunner] runs it, so every new load cancels the
 * previous one and nothing of a replaced load reaches the screen.
 *
 * - [type]: a new search replaces the load at once, cancelling the one in flight, its HTTP request
 *   included; only a long-enough text then waits [DEBOUNCE_MS], so fast typing sends one request.
 * - [submit] (keyboard Search): runs the requested search now if its debounce is still pending or
 *   it failed; a search that already ran and succeeded is not sent again.
 * - [retry] (Retry button, back online): runs the requested search now, always.
 *
 * The planner never reads the field and never decides what a new search is: the ViewModel does,
 * against its state, and tells the planner the normalized query. It holds no copy of the text,
 * only the load it asked for. Plain state, no lock: every call comes from the main thread
 * (`viewModelScope`, no `flowOn`). *Rejected:* the planning inside the ViewModel, where the
 * requested load, the started load and a sync counter were mixed with the reducer and could only
 * be tested through the whole screen.
 *
 * @param initialQuery the normalized query the field starts with (blank, or restored after process
 *   death): it loads at once, without the debounce.
 */
internal class SearchLoadPlanner(initialQuery: String) {

    private val loads = LatestAttemptRunner(Load(initialQuery, waitsDebounce = false))

    /** The load whose request has started (its debounce is over), or `null` before the first. */
    private var started: Load? = null

    /** A new search, [query] (normalized, another than the requested one), replaces the load. */
    fun type(query: String) = loads.replace(
        Load(query, waitsDebounce = SearchQuery.parse(query) is SearchQuery.Parsed.Valid)
    )

    /** Keyboard Search: now, if the requested search has not run yet or [failed]. */
    fun submit(failed: Boolean) {
        val requested = loads.requested
        val debouncePending = requested != started
        if (debouncePending || failed) loads.replace(Load(requested.query, waitsDebounce = false))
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
