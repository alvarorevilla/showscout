# Archetype — Outcome

`:core:architecture:domain` · pkg `core.architecture.domain.result`

## Purpose
Represents the result of an operation that can fail as a plain value: either `Success(value)` or `Failure(error)`.
Repositories and use cases return it so callers are forced by the compiler to handle both branches, and nothing
throws for control flow (see [errors](../../architecture/errors.md)).

## Why it is designed this way
- **Sealed type instead of exceptions.** An exception is invisible in a signature; a `suspend fun` that throws looks
  identical to one that cannot fail. `Outcome<T, DataError>` makes failure part of the contract, and an exhaustive
  `when` breaks the build if a new branch is ever added.
- **Not `kotlin.Result`.** `Result` fixes the error type to `Throwable`, so the domain would still talk in transport
  exceptions (`HttpException`, `IOException`). `Outcome` carries a typed error (`DataError`) that the UI can map to
  a message without knowing about Retrofit. `Result` is also built around `runCatching`, which swallows
  `CancellationException` and is forbidden in suspend code here.
- **Covariant `out T, out E` with `Nothing`.** `Success` is an `Outcome<T, Nothing>` and `Failure` an
  `Outcome<Nothing, E>`, so both are assignable to any `Outcome<T, E>` without casts, and `map` can return the
  same `Failure` instance unchanged.
- **Minimal operators.** Only `fold`, `map` and `getOrNull`: enough for use cases and ViewModels. Adding a full
  monad library would hide control flow that is clearer as a `when`.
- **Pure Kotlin.** It lives in a JVM module so every layer, including domain, can use it without Android.

## Rules
- Repositories and use cases return `Outcome<T, DataError>` (features alias it, e.g. `ShowOutcome<T>`).
- Consume it with an exhaustive `when` or `fold`; never add an `else` branch.
- Do not throw from code that returns `Outcome`; the only exception allowed to escape is `CancellationException`.
- `getOrNull()` is for tests and places where the error is truly irrelevant; it discards the error.

## Template
```kotlin
/**
 * Result of an operation that can fail, as a value.
 *
 * Preferred over exceptions so failure is visible in signatures and checked by exhaustive `when`,
 * and over `kotlin.Result` so the error type is a domain type rather than `Throwable`.
 */
sealed interface Outcome<out T, out E> {
    /** The operation completed; [value] is the result. `E = Nothing` makes it fit any error type. */
    data class Success<out T>(val value: T) : Outcome<T, Nothing>

    /** The operation failed with a typed, expected [error]. `T = Nothing` makes it fit any value type. */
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

/** Success value or `null`. Discards the error: use only where the reason for failure does not matter. */
fun <T, E> Outcome<T, E>.getOrNull(): T? = (this as? Outcome.Success)?.value
```

## How to test it
Assert on whole values: `assertEquals(Outcome.Success(listOf(aShow())), result)`; data classes give structural
equality for free. See [test-use-case](../tests/test-use-case.md) and [test-repository](../tests/test-repository.md).

## Common mistakes it prevents
- Forgetting to handle a network failure because the function signature did not reveal it could throw.
- Leaking `HttpException`/`IOException` into domain or UI code.
- Turning a cancelled search into an error state via `runCatching`.
- Ad-hoc `try/catch` blocks scattered across use cases and ViewModels.
