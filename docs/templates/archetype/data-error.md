# Archetype — DataError

`:core:architecture:domain` · pkg `core.architecture.domain.error`

## Purpose
A small, closed set of failure reasons shared by every feature. It is the `E` in `Outcome<T, DataError>`: the data
layer translates exceptions into it once, and the UI translates it into a user-facing message once.

## Why it is designed this way
- **Sealed interface, closed set.** The UI must show a message for every case; a sealed type lets the compiler
  check that `DataError.toMessageRes()` (`:core:ui`) covers them all, with no catch-all `else`.
- **Categories the user can act on, not transport details.** `Network` (check connection), `RateLimited` (wait and
  retry; the public API returns HTTP 429 under load), `Server(code)` (not your fault), `Unknown` (fallback). The
  domain never sees `HttpException` or `IOException`.
- **`Server` keeps the code.** It is useful for logging and tests while still being a single UI category.
- **`data object` for stateless cases.** Gives a readable `toString()` and value equality in assertions, with one
  instance per case.
- **Lives in domain, pure Kotlin.** Both data (producer) and presentation (consumer) depend on domain, so this is
  the only place both can see without breaking the inward dependency rule.
- **Shared, not per-feature.** One error vocabulary keeps the exception mapping in a single base class
  ([BaseDataSource](base-data-source.md)) instead of being re-implemented per feature.

## Rules
- Only `BaseDataSource.safeCall` creates `DataError` from exceptions; other code passes it through.
- Map to text only in presentation via `toMessageRes()`; never store strings in the error.
- Add a new case only when the UI needs to behave differently for it; then update the mapping and the message
  function (the compiler will point to both).

## Template
```kotlin
/**
 * Reason an operation failed, expressed in terms the UI can act on.
 *
 * Closed on purpose: every consumer handles every case with an exhaustive `when`.
 * Produced only by `BaseDataSource.safeCall`; turned into text only by `toMessageRes()` in `:core:ui`.
 */
sealed interface DataError {
    /** No connectivity or the connection failed (any `IOException`). The user can check the network and retry. */
    data object Network : DataError

    /** HTTP 429: the remote API is throttling requests. Retrying later is expected to succeed. */
    data object RateLimited : DataError

    /** HTTP 5xx. [code] is kept for diagnostics and tests; the UI shows one generic server message. */
    data class Server(val code: Int) : DataError

    /** Anything not classified above (other HTTP codes, parsing errors). Fallback, never thrown away silently. */
    data object Unknown : DataError
}
```

## How to test it
Not tested on its own. The mapping is covered through `safeCall` in the remote data source tests, and the
message mapping through UI/ViewModel tests; fakes return `Outcome.Failure(DataError.Network)` directly
(see [fake](../tests/fake.md) and [test-repository](../tests/test-repository.md)).

## Common mistakes it prevents
- Showing raw exception messages (or HTTP codes) to the user.
- Different features inventing incompatible error types for the same failure.
- A new failure case silently falling into a generic `else` branch in the UI.
