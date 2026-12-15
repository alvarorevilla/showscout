package com.alvarorevilla.showscout.core.architecture.presentation

import androidx.annotation.MainThread
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job

/**
 * Runs only the latest requested attempt of a load: each [replace] (a new search, a Retry, a
 * reconnection) is a new attempt that supersedes the one before, even with the same request. The
 * search planner and the detail screen share it, so both screens cancel the same way.
 *
 * Strict about superseded attempts, on any dispatcher:
 * - [replace] cancels the running attempt itself, in the call: `flatMapLatest` alone cancels it
 *   only at its collector's next dispatch, and on a queued main thread a request answering at that
 *   instant completed first;
 * - each answer travels with its attempt and is dropped on delivery unless that attempt is still
 *   the requested one, so an answer already buffered in `flatMapLatest` when the user tapped Retry
 *   never reaches the screen. Dropping by request could not tell two attempts of one request apart.
 *
 * Plain state, no lock: `running` is only touched on the main thread. Lint flags a call of
 * [replace] or the building of [results] off the main thread; `@MainThread` cannot check where the
 * flow is collected, so the collector must stay on Main (`viewModelScope`), which a downstream
 * `flowOn` would break. *Rejected:* a flow of attempt numbers with `flatMapLatest` only (an answer
 * delivered a few main-thread tasks after the tap still landed after the Retry); a copy of these
 * two protections in each screen; a lock or an atomic for `running` (it would hide a call off the
 * main thread instead of flagging it).
 *
 * @param first the request the first attempt runs, as soon as [results] is collected.
 */
public class LatestAttemptRunner<T>(first: T) {

    private val attempts = MutableStateFlow(Attempt(first, number = 0))

    /** The coroutine of the running attempt, cancelled by the next [replace]. */
    private var running: Job? = null

    /** The request of the latest attempt. */
    public val requested: T get() = attempts.value.request

    /** A new attempt running [request]; the running one is cancelled now. */
    @MainThread
    public fun replace(request: T) {
        running?.cancel()
        attempts.update { last -> Attempt(request, last.number + 1) }
    }

    /**
     * The answers of the requested attempts, each from [run] for its request. One collector only
     * (the ViewModel's): the runner records the running attempt here, so a second collector would
     * run every attempt twice. Collect it on the main thread: `@MainThread` checks only where it
     * is built.
     */
    @MainThread
    @OptIn(ExperimentalCoroutinesApi::class) // flatMapLatest
    public fun <R> results(run: (request: T) -> Flow<R>): Flow<R> = attempts
        .flatMapLatest { attempt ->
            flow {
                running = currentCoroutineContext().job
                emitAll(run(attempt.request).map { result -> Answer(attempt, result) })
            }
        }
        .filter { answer -> answer.attempt == attempts.value }
        .map { answer -> answer.result }

    /**
     * One attempt: its [request] and its [number], so two are equal only if they are the same
     * attempt (a `StateFlow` drops repeats, and a Retry of the same request must still replace it).
     */
    private data class Attempt<T>(val request: T, val number: Int)

    /** One [result] of [attempt], delivered only while [attempt] is the requested one. */
    private class Answer<T, R>(val attempt: Attempt<T>, val result: R)
}
