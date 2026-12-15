package com.alvarorevilla.showscout.core.architecture.domain.result

/**
 * Result of an operation that can fail, as a value.
 *
 * Preferred over exceptions so failure is visible in signatures and checked by exhaustive `when`,
 * and over `kotlin.Result` so the error type is a domain type rather than `Throwable`.
 */
public sealed interface Outcome<out T, out E> {
    /**
     * The operation completed; [value] is the result. `E = Nothing` makes it fit any error type.
     */
    public data class Success<out T>(val value: T) : Outcome<T, Nothing>

    /** The operation failed with a typed, expected [error]. `T = Nothing` fits any value type. */
    public data class Failure<out E>(val error: E) : Outcome<Nothing, E>
}

/**
 * Collapses both branches into one value (typically a UI event or state).
 * Inline so lambdas may `return` from the caller and add no allocation.
 */
public inline fun <T, E, R> Outcome<T, E>.fold(onSuccess: (T) -> R, onFailure: (E) -> R): R =
    when (this) {
        is Outcome.Success -> onSuccess(value)
        is Outcome.Failure -> onFailure(error)
    }

/**
 * Transforms the value of a success and passes a failure through untouched, so a rule on the value
 * (a ranking, a filter) is written without restating the failure branch. Inline, like [fold].
 */
public inline fun <T, E, R> Outcome<T, E>.map(transform: (T) -> R): Outcome<R, E> = when (this) {
    is Outcome.Success -> Outcome.Success(transform(value))
    is Outcome.Failure -> this
}

/**
 * Runs [action] on the value of a success (store it, preload its images) and returns the same
 * outcome, so the caller keeps handling both branches afterwards. *Rejected:* an `is Success`
 * check at each call site, which repeats the branch and the cast. Inline, so [action] may suspend
 * when the caller does.
 */
public inline fun <T, E> Outcome<T, E>.onSuccess(action: (T) -> Unit): Outcome<T, E> {
    if (this is Outcome.Success) action(value)
    return this
}
