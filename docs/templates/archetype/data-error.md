# Archetype — DataError

`:core:architecture:domain` · pkg `core.architecture.domain.error`

## Purpose
A small, closed set of failure reasons shared by every feature. It is the `E` in `Outcome<T, DataError>`: the data
layer translates exceptions into it once, and the UI translates it into a user-facing message once.

## Why it is designed this way
- **Sealed interface, closed set.** The UI must show a message for every case; a sealed type lets the compiler
  check that `DataError.toErrorUi()` (`:core:ui`) covers them all, with no catch-all `else`.
- **Categories the user can act on, not transport details.** `Network` (check connection), `Timeout` (online, but no answer in time: retry), `RateLimited` (wait and
  retry; the public API returns HTTP 429 under load), `Server(code)` (not your fault), `NotFound` (HTTP 404: the
  show no longer exists, so retrying cannot help; the UI offers Back), `Unknown` (fallback). The
  domain never sees `HttpException` or `IOException`.
- **It knows which failures a reconnection fixes.** `isConnectivity` is true only for `Network` (not `Timeout`: the
  phone is online, so no reconnection comes). The ViewModels retry when back online by it, from the error their state
  keeps; `ErrorUi` only draws it. *Rejected:* the rule on `ErrorUi`, read back out of UI state.
- **`Server` keeps the code.** It is useful for logging and tests while still being a single UI category.
- **`data object` for stateless cases.** Gives a readable `toString()` and value equality in assertions, with one
  instance per case.
- **Lives in domain, pure Kotlin.** Both data (producer) and presentation (consumer) depend on domain, so this is
  the only place both can see without breaking the inward dependency rule.
- **Shared, not per-feature.** One error vocabulary keeps the exception mapping in a single base class
  ([BaseDataSource](base-data-source.md)) instead of being re-implemented per feature.

## Rules
- Only `BaseDataSource.safeCall` creates `DataError` from exceptions; other code passes it through.
- Map to UI only in presentation via `toErrorUi()` ([error-ui](error-ui.md)); never store strings in the error.
- Add a new case only when the UI needs to behave differently for it; then update the mapping and the message
  function (the compiler will point to both).

## Template
```kotlin
/**
 * Reason an operation failed, expressed in terms the UI can act on.
 *
 * Closed on purpose: every consumer handles every case with an exhaustive `when`.
 * Produced only by `BaseDataSource.safeCall`; turned into UI only by `toErrorUi()` in `:core:ui`.
 */
sealed interface DataError {
    /**
     * Whether a reconnection can fix it, so the app retries by itself when back online: only
     * [Network]. The rule lives on the error, so the ViewModels decide from the error they hold.
     * *Rejected:* reading it back from the UI model's recovery, which would make a render model
     * the source of a behavior.
     */
    val isConnectivity: Boolean get() = this == Network

    /**
     * No connectivity or the connection failed (any other `IOException`). Retry when back online.
     */
    data object Network : DataError

    /**
     * Connected, but the answer did not arrive in time (a socket or call timeout). Not [Network]:
     * the phone is online, so waiting for a reconnection would never retry.
     */
    data object Timeout : DataError

    /** HTTP 429: the remote API is throttling requests. Retrying later is expected to succeed. */
    data object RateLimited : DataError

    /** HTTP 5xx. [code] is kept for diagnostics and tests; the UI shows one server message. */
    data class Server(val code: Int) : DataError

    /** HTTP 404: the resource does not exist (e.g. a removed show). Retrying cannot succeed. */
    data object NotFound : DataError

    /** Anything not classified above (other HTTP codes, parsing errors). Never dropped silently. */
    data object Unknown : DataError
}
```

## How to test it
`DataErrorTest` asserts `isConnectivity` for every case (only `Network`). The exception mapping is covered through `safeCall` in the remote data source tests, and the
message mapping through UI/ViewModel tests; fakes return `Outcome.Failure(DataError.Network)` directly
(see [fake](../tests/fake.md) and [test-repository](../tests/test-repository.md)).

## Common mistakes it prevents
- Showing raw exception messages (or HTTP codes) to the user.
- Different features inventing incompatible error types for the same failure.
- A new failure case silently falling into a generic `else` branch in the UI.
