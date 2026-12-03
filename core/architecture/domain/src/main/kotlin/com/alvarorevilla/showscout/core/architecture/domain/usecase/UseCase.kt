package com.alvarorevilla.showscout.core.architecture.domain.usecase

/**
 * One business operation of the domain layer.
 *
 * Implementations hold business rules only, depend on repository interfaces, and propagate the
 * repository `Outcome` without catching: errors are already values by the time they reach here.
 *
 * @param P input of the operation; `Unit` when there is none, a small data class for several.
 * @param R result, normally `Outcome<T, DataError>`.
 */
interface UseCase<in P, out R> {
    /**
     * Runs the operation. `suspend` so the caller's cancellation (e.g. a newer search query)
     * reaches the repository and the HTTP call; `operator` so call sites read `useCase(params)`.
     */
    suspend operator fun invoke(params: P): R
}
