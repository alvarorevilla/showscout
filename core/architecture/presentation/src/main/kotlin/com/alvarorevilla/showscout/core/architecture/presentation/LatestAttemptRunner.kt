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
 * - [replace] cancels the running attempt itself, in the call, not at the collector's next
 *   dispatch;
 * - each answer travels with its attempt and is dropped on delivery unless that attempt is still
 *   the requested one, so an answer already buffered when the user tapped Retry never lands.
 *
 * Plain state, no lock: `running` is only touched on the main thread. Lint flags [replace] or the
 * building of [results] off it; the collector must stay on Main (`viewModelScope`, no downstream
 * `flowOn`). *Rejected:* see decision "Detail retry trigger".
 *
 * @param first the request the first attempt runs, as soon as [results] is collected.
 */
class LatestAttemptRunner<T>(first: T) {

    private val attempts = MutableStateFlow(Attempt(first, number = 0))

    /** The coroutine of the running attempt, cancelled by the next [replace]. */
    private var running: Job? = null

    /** The request of the latest attempt. */
    val requested: T get() = attempts.value.request

    /** A new attempt running [request]; the running one is cancelled now. */
    @MainThread
    fun replace(request: T) {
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
    fun <R> results(run: (request: T) -> Flow<R>): Flow<R> = attempts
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
