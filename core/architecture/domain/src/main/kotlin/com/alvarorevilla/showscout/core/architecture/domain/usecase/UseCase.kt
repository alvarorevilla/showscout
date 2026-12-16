package com.alvarorevilla.showscout.core.architecture.domain.usecase

/** One business operation: rules only, passing the repository's `Outcome` on without catching. */
interface UseCase<in P, out R> {
    suspend operator fun invoke(params: P): R
}

/** `getHighlyRatedShows()` instead of `getHighlyRatedShows(Unit)`. */
suspend operator fun <R> UseCase<Unit, R>.invoke(): R = invoke(Unit)
