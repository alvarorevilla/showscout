# Architecture — errors

- Repositories and use cases return `Outcome<T, DataError>` (typealias `ShowOutcome<T>` in the feature). Nothing throws for control flow.
- `BaseDataSource.safeCall` maps exceptions once:

| Exception | `DataError` |
|---|---|
| `HttpException` 429 | `RateLimited` |
| `HttpException` 5xx | `Server(code)` |
| `IOException` | `Network` |
| anything else | `Unknown` |
| `CancellationException` | **rethrown**, never mapped |

- Use cases do not catch; they apply business rules and propagate the `Outcome`.
- The ViewModel turns `Failure` into an internal event; the reducer stores a `@StringRes` obtained from `DataError.toMessageRes()` (`:core:ui`).
