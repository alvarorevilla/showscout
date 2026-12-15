package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job

/** Typed text waits this long before its request, so fast typing sends one request. */
internal const val DEBOUNCE_MS = 350L

/**
 * Decides which search load runs, and runs it so that every new load cancels the previous one.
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

    private val requested = MutableStateFlow(Load(initialQuery, waitsDebounce = false, attempt = 0))

    /** The load whose request has started (its debounce is over), or `null` before the first. */
    private var started: Load? = null

    /** The coroutine of the running load, cancelled by the next [replace] (see [results]). */
    private var running: Job? = null

    /** A new search, [query] (normalized, another than the requested one), replaces the load. */
    fun type(query: String) =
        replace(query, waitsDebounce = SearchQuery.parse(query) is SearchQuery.Parsed.Valid)

    /** Keyboard Search: now, if the requested search has not run yet or [failed]. */
    fun submit(failed: Boolean) {
        val debouncePending = requested.value != started
        if (debouncePending || failed) replace(requested.value.query, waitsDebounce = false)
    }

    /** Retry: the requested search again, now. */
    fun retry() = replace(requested.value.query, waitsDebounce = false)

    /**
     * The results of the requested loads, each from [fetch] for its query. `flatMapLatest`: a new
     * load cancels the running one, debounce or request; only a typed load waits, as its first
     * step, so the old request never outlives the keystroke.
     *
     * Strict about superseded loads, on any dispatcher:
     * - [replace] cancels the running load itself, in the call: with a queued main dispatcher
     *   `flatMapLatest` cancels it only at its next dispatch, and a request answering at that very
     *   instant completed first;
     * - each answer travels with its load and is dropped on delivery unless that load is still the
     *   requested one, so an answer already in `flatMapLatest`'s buffer when a Retry or a Search of
     *   the same query replaced its load never arrives. Dropping by query could not tell two
     *   attempts of one query apart.
     *
     * One collector only (the ViewModel's): the planner records the started and the running load
     * here, so a second collector would run every load twice and overwrite both.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <R> results(fetch: (query: String) -> Flow<R>): Flow<R> = requested
        .flatMapLatest { load ->
            flow {
                running = currentCoroutineContext().job
                if (load.waitsDebounce) delay(DEBOUNCE_MS)
                started = load
                emitAll(fetch(load.query).map { result -> Answer(load, result) })
            }
        }
        .filter { answer -> answer.load == requested.value }
        .map { answer -> answer.result }

    /** A new [Load] (the next attempt), so even the same query replaces the last one. */
    private fun replace(query: String, waitsDebounce: Boolean) {
        running?.cancel()
        requested.update { last -> Load(query, waitsDebounce, last.attempt + 1) }
    }

    /**
     * One load: the normalized [query] and whether it waits for the debounce. Every load has the
     * next [attempt], so two are equal only if they are the same load (a `StateFlow` drops repeats,
     * and a Retry of the same query must still replace it).
     */
    private data class Load(val query: String, val waitsDebounce: Boolean, val attempt: Int)

    /** One [result] of [load]'s fetch, delivered only while [load] is the requested one. */
    private class Answer<R>(val load: Load, val result: R)
}
