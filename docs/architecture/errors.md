# Architecture — errors

## Summary
Errors are values: repositories and use cases return `Outcome<T, DataError>` (typealias `ShowOutcome<T>` in the feature). Nothing throws for control flow.
The one exception is the settings feature (decision "Preference errors"): a preference that cannot be read or written has a sound fallback (follow the system, keep the theme for the session), so `DataStoreThemeSource` logs the `IOException` and its port returns `Flow<AppSettings>` and `Unit`.
Exceptions are mapped exactly once, in `BaseDataSource.safeCall`; `CancellationException` is always rethrown.

## How it works
```
Retrofit throws ─► BaseDataSource.safeCall ─► Outcome.Failure(DataError)
                                              │
use case (no catch, propagates) ◄─────────────┘
                                              │
ViewModel: fold(onFailure = SearchResult::Failed)
                                              │
reduce: SearchContent.Error(error)   // keeps the DataError; draws error.toErrorUi() (:core:ui)
                                              │
Screen: ScoutError(message, Retry | Back); errors with isConnectivity (Network) also retry when back online
```
| Exception | `DataError` |
|---|---|
| `HttpException` 429 | `RateLimited` |
| `HttpException` 5xx | `Server(code)` |
| `HttpException` 404 | `NotFound` |
| `HttpException` other 4xx | `Unknown` |
| `InterruptedIOException` (socket or call timeout: connected, no answer in time) | `Timeout` |
| other `IOException` (no connection, connection failed) | `Network` |
| anything else (incl. JSON decoding errors and `requireNotNull` on an invalid DTO) | `Unknown` |
| `CancellationException` | **rethrown**, never mapped |

- `DataError` is a sealed interface: `Network`, `Timeout`, `RateLimited`, `Server(code)`, `NotFound`, `Unknown`.
- `safeCall` also sends the original exception to the injected `Logger` (debug builds only), so `Unknown` can be diagnosed.
- TVMaze items that cannot be mapped (no id or name) are dropped from a list and their count is logged, so a schema change that empties every list shows in the log, not only as "no results". A single show that cannot be mapped is `Unknown`.
- If Android refuses the default-network callback, `ConnectivityManagerNetworkMonitor` logs it and its flow ends with `true` (unknown reads as online), as with no `ConnectivityManager`: the shared flow replays that value, so no screen shows the offline icon or the automatic-retry note; automatic retry is off, Retry still works, the app does not crash.
- Use cases do not catch; they apply business rules and propagate the `Outcome`.
- The ViewModel turns `Failure` into an internal result (`Failed`); the reducer stores the `DataError`, and the screen draws its `ErrorUi` from `DataError.toErrorUi()` (`:core:ui`): a message resource plus the **recovery** the screen offers.
- Whether an error waits for the network is the domain's rule, `DataError.isConnectivity` (only `Network`; a `Timeout` happens online, so no reconnection would come): the ViewModels retry by it when back online; `RetryWhenOnline` only draws it.

| `DataError` | Message | Recovery |
|---|---|---|
| `Network` | "Can’t reach the network. Check your connection." (true both offline and when a connection failed while the device reports online) | Retry button **and automatic retry on the next reconnection** (`NetworkMonitor`). Only while the monitor reports offline, also the note "We’ll try again automatically when the connection comes back.": online, no reconnection is coming, so the screen shows the message and Retry only |
| `Timeout` | "TVMaze isn’t responding right now. Try again in a moment." (the server message: the phone is online, so no wait for a reconnection) | Retry |
| `RateLimited` | "Too many requests in a short time. Wait a moment and try again." | Retry |
| `Server(code)` | "TVMaze isn’t responding right now. Try again in a moment." | Retry |
| `NotFound` | "This show is no longer available." | **Back** (retrying cannot succeed) |
| `Unknown` | "Something went wrong. Try again." | Retry |

## Why
- **`Outcome` vs exceptions.** Exceptions are invisible in signatures, so callers forget to handle them and a crash replaces an error state. `Outcome` makes failure part of the type and forces exhaustive handling.
- **`Outcome` vs `kotlin.Result`.** `Result` carries an untyped `Throwable`, so the UI cannot `when` over known cases, and `runCatching` also catches `CancellationException`. `Outcome<T, E>` has a typed, sealed error.
- **Map once, at the edge.** One mapping in `safeCall` means every remote call behaves the same and use cases stay free of `try/catch`.
- **Store `@StringRes`, not `String`**, in state: the reducer stays free of `Context` and of resolved text.
- **A small `DataError`**: the UI only needs to distinguish what it shows differently. `NotFound` exists because it changes the recovery (Back instead of a Retry that would always fail).
- **Recovery next to the message** (`ErrorUi`): every screen offers the same way out for the same failure.
- **Automatic retry on reconnection**: the most common mobile failure fixes itself without a tap. The monitor only *triggers* a retry; the request remains the source of truth.
- **The note only while offline**: the ViewModels keep the monitor's value in the screen state (`isOffline`, updated while observed by their own subscription to `NetworkMonitor.isOnline`, beside `retryConnectivityErrors`), and `ScoutError` shows the note and the offline icon only then (otherwise the generic error icon). A monitor that cannot follow the network (no `ConnectivityManager`, or the system refused the callback) ends with `true`, which its shared flow replays for good: no reconnection can be reported, so no retry is promised. *Rejected:* the note on every network error, which would promise a retry that never comes after a connection fails while the device reports online; the offline icon on every network error, untrue while online; ending that monitor after its `false` seed, which the shared flow would replay forever, leaving the note on for the whole session.
- **Debug-only logging**: the user gets a category, the developer gets the exception; release logs never contain queries.

## Rules
- Repositories and use cases MUST return `Outcome<T, DataError>` / `ShowOutcome<T>` (settings is the documented exception above).
- Only `BaseDataSource.safeCall` MAY catch exceptions from network I/O (and `DataStoreThemeSource` the `IOException` of a preference); use cases and ViewModels MUST NOT use `try/catch` for data errors.
- `CancellationException` MUST be rethrown wherever exceptions are caught.
- MUST NOT use `runCatching` in suspend code or `!!` anywhere.
- `when` over `DataError` MUST be exhaustive, without `else`, so a new case fails to compile until handled.
- User-facing error text and recovery MUST come from `DataError.toErrorUi()`; no hardcoded messages.

## Pitfalls
- A Retry button on `NotFound`: it can never succeed; the recovery is Back.
- Auto-retrying on every "online" emission: retry only an error whose `DataError.isConnectivity` is true, once per
  reconnection (the ViewModel decides from the domain error; `RetryWhenOnline` only renders it).
- Promising the automatic retry while online, or with no working monitor: nothing retries until a reconnection, so the note and the offline icon follow `isOffline`, and a completed monitor flow reads as online.
- Catching `Exception` in a use case "just in case" hides bugs and duplicates the mapping.
- Letting a mapper throw for a single bad list item fails the whole search; list mappers return `null` and use `mapNotNull`.
- Adding a `DataError` case without updating `toErrorUi()` — the exhaustive `when` will flag it; do not add `else` to silence it.
- Comparing errors by message text in tests; assert on the `Outcome` value instead.

## Related
Templates: [outcome](../templates/archetype/outcome.md) · [data-error](../templates/archetype/data-error.md) · [error-ui](../templates/archetype/error-ui.md) · [network-monitor](../templates/archetype/network-monitor.md) · [logger](../templates/archetype/logger.md) · [base-data-source](../templates/archetype/base-data-source.md) · [state](../templates/classes/state.md) · [cancellation](cancellation.md) · [ux](../conventions/ux.md)
