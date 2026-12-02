# Layer — domain (`:feature:shows:domain`)

Business rules only. No Android UI, Retrofit or Compose.

| Package | Contents |
|---|---|
| `model` | `Show` (immutable data class) |
| `repository` | `ShowRepository` (interface) |
| `usecase` | `SearchShowsUseCase`, `GetShowUseCase` (implement `UseCase<P, R>`) |
| `error` | `typealias ShowOutcome<T> = Outcome<T, DataError>` |

Rules
- Use cases hold the business rules (query shorter than 2 chars → `Success(emptyList())` without hitting the repository).
- Use cases never catch; they propagate the repository `Outcome`.
- Depends only on `:core:architecture:domain`.

Templates: [entity](../templates/classes/entity.md) · [use case](../templates/classes/use-case.md) · [repository](../templates/classes/repository.md)
