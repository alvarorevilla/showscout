package com.alvarorevilla.showscout.core.architecture.domain.result

/**
 * Result of an operation that can fail, as a value.
 *
 * Preferred over exceptions so failure is visible in signatures and checked by exhaustive `when`,
 * and over `kotlin.Result` so the error type is a domain type rather than `Throwable`.
 */
sealed interface Outcome<out T, out E> {
    /** The operation completed; [value] is the result. `E = Nothing` makes it fit any error type. */
    data class Success<out T>(val value: T) : Outcome<T, Nothing>

    /** The operation failed with a typed, expected [error]. `T = Nothing` fits any value type. */
    data class Failure<out E>(val error: E) : Outcome<Nothing, E>
}

/**
 * Collapses both branches into one value (typically a UI event or state).
 * Inline so lambdas may `return` from the caller and add no allocation.
 */
inline fun <T, E, R> Outcome<T, E>.fold(onSuccess: (T) -> R, onFailure: (E) -> R): R = when (this) {
    is Outcome.Success -> onSuccess(value)
    is Outcome.Failure -> onFailure(error)
}

/**
 * Transforms the success value and passes a failure through untouched (same instance),
 * so mapping (e.g. to UI models) never has to re-handle errors.
 */
inline fun <T, E, R> Outcome<T, E>.map(transform: (T) -> R): Outcome<R, E> = when (this) {
    is Outcome.Success -> Outcome.Success(transform(value))
    is Outcome.Failure -> this
}

/** Success value or `null`. Discards the error: use only where the reason does not matter. */
fun <T, E> Outcome<T, E>.getOrNull(): T? = (this as? Outcome.Success)?.value
