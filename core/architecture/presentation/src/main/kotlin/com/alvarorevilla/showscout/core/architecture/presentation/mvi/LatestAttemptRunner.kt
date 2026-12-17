package com.alvarorevilla.showscout.core.architecture.presentation.mvi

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
 * Runs only the latest attempt of a load: each [replace] supersedes the last, even for the same
 * request. Main thread only. See decisions "Search load planner" and "Detail retry trigger".
 */
class LatestAttemptRunner<T>(first: T) {

    private val attempts = MutableStateFlow(Attempt(first, number = 0))

    private var running: Job? = null

    @get:MainThread
    val requested: T get() = attempts.value.request

    @MainThread
    fun replace(request: T) {
        // required by the brief: cancels the running request, here in the call
        running?.cancel()
        attempts.update { last -> Attempt(request, last.number + 1) }
    }

    /** The latest attempt's answers. One collector, on the main thread. */
    @MainThread
    @OptIn(ExperimentalCoroutinesApi::class) // flatMapLatest
    fun <R> results(run: (request: T) -> Flow<R>): Flow<R> = attempts
        .flatMapLatest { attempt ->
            flow {
                running = currentCoroutineContext().job
                emitAll(run(attempt.request).map { result -> Answer(attempt, result) })
            }
        }
        // hardening: drops an answer of a replaced attempt, should one arrive after its cancel
        .filter { answer -> answer.attempt == attempts.value }
        .map { answer -> answer.result }

    /** [number] keeps a Retry of the same request from being an equal `StateFlow` value. */
    private data class Attempt<T>(val request: T, val number: Int)

    private class Answer<T, R>(val attempt: Attempt<T>, val result: R)
}
