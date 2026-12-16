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
 * reconnection) supersedes the one before, even with the same request. Search and detail share it.
 * Plain state, no lock: it runs and is collected on the main thread. See decisions "Search load
 * planner" and "Detail retry trigger".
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
        // required by the brief: the old request is canceled in the call, not at the next dispatch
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
        // required by the brief: an answer already on its way from a replaced attempt is dropped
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
