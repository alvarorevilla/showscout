# Architecture — errors

## Summary
Errors are values: repositories and use cases return `Outcome<T, DataError>` (typealias `ShowOutcome<T>` in the feature). Nothing throws for control flow.
Exceptions are mapped exactly once, in `BaseDataSource.safeCall`; `CancellationException` is always rethrown.

## How it works
```
Retrofit throws ─► BaseDataSource.safeCall ─► Outcome.Failure(DataError)
                                              │
use case (no catch, propagates) ◄─────────────┘
                                              │
ViewModel: fold(onFailure = SearchEvent::Failed)
                                              │
reduce: SearchContent.Error(error.toMessageRes())   // @StringRes from :core:ui
                                              │
Screen: stringResource(messageRes) + Retry button
```
| Exception | `DataError` |
|---|---|
| `HttpException` 429 | `RateLimited` |
| `HttpException` 5xx | `Server(code)` |
| `HttpException` other (e.g. 404) | `Unknown` |
| `IOException` (no connection, timeout) | `Network` |
| anything else (incl. JSON decoding errors and `requireNotNull` on an invalid DTO) | `Unknown` |
| `CancellationException` | **rethrown**, never mapped |

- `DataError` is a sealed interface: `Network`, `RateLimited`, `Server(code)`, `Unknown`.
- Use cases do not catch; they apply business rules and propagate the `Outcome`.
- The ViewModel turns `Failure` into an internal event; the reducer stores a `@StringRes` obtained from `DataError.toMessageRes()` (`:core:ui`).

## Why
- **`Outcome` vs exceptions.** Exceptions are invisible in signatures, so callers forget to handle them and a crash replaces an error state. `Outcome` makes failure part of the type and forces exhaustive handling.
- **`Outcome` vs `kotlin.Result`.** `Result` carries an untyped `Throwable`, so the UI cannot `when` over known cases, and `runCatching` also catches `CancellationException`. `Outcome<T, E>` has a typed, sealed error.
- **Map once, at the edge.** One mapping in `safeCall` means every remote call behaves the same and use cases stay free of `try/catch`.
- **Store `@StringRes`, not `String`**, in state: the reducer stays free of `Context`, and text follows the current locale.
- **A small `DataError`**: the UI only needs to distinguish what it shows differently; more cases can be added when a screen needs them.

## Rules
- Repositories and use cases MUST return `Outcome<T, DataError>` / `ShowOutcome<T>`.
- Only `BaseDataSource.safeCall` MAY catch exceptions from I/O; use cases and ViewModels MUST NOT use `try/catch` for data errors.
- `CancellationException` MUST be rethrown wherever exceptions are caught.
- MUST NOT use `runCatching` in suspend code or `!!` anywhere.
- `when` over `DataError` MUST be exhaustive, without `else`, so a new case fails to compile until handled.
- User-facing error text MUST come from `DataError.toMessageRes()`; no hardcoded messages.

## Pitfalls
- Catching `Exception` in a use case "just in case" hides bugs and duplicates the mapping.
- Letting a mapper throw for a single bad list item fails the whole search; list mappers return `null` and use `mapNotNull`.
- Adding a `DataError` case without updating `toMessageRes()` — the exhaustive `when` will flag it; do not add `else` to silence it.
- Comparing errors by message text in tests; assert on the `Outcome` value instead.

## Related
Templates: [outcome](../templates/archetype/outcome.md) · [data-error](../templates/archetype/data-error.md) · [base-data-source](../templates/archetype/base-data-source.md) · [state](../templates/classes/state.md) · [cancellation](cancellation.md) · [ux](../conventions/ux.md)
