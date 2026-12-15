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
public interface UseCase<in P, out R> {
    /**
     * Runs the operation. `suspend` so the caller's cancellation (e.g. a newer search query)
     * reaches the repository and the HTTP call; `operator` so call sites read `useCase(params)`.
     */
    public suspend operator fun invoke(params: P): R
}

/**
 * Runs an operation that takes no input: `getHighlyRatedShows()` instead of
 * `getHighlyRatedShows(Unit)`. *Rejected:* a second interface for input-less use cases, which
 * every rule about use cases would have to name too.
 */
public suspend operator fun <R> UseCase<Unit, R>.invoke(): R = invoke(Unit)
