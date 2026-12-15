# Archetype — UseCase

`:core:architecture:domain` · pkg `core.architecture.domain.usecase`

## Purpose
A single contract for every business operation: one input, one output, one suspending entry point. It gives
ViewModels a uniform way to call domain logic and gives business rules (e.g. "queries shorter than 2 characters
return an empty list without calling the repository") a home that is neither the UI nor the repository.

## Why it is designed this way
- **Interface, not abstract class.** A use case has no shared state or behavior to inherit; an interface only
  fixes the shape and keeps implementations free to be simple `class`es with constructor injection.
- **`suspend operator fun invoke`.** Call sites read like a function (`searchShows(query)`), and suspension lets
  the caller's coroutine (and its cancellation) flow straight through to the network call.
- **One params type `P`.** A single parameter keeps the signature uniform; several inputs are grouped in a small
  data class, and `Unit` is used when there are none.
- **Return type `R` is free, in practice `Outcome<T, DataError>`.** The interface does not hard-code `Outcome` so
  it stays usable for pure computations, but repository-backed use cases return the repository `Outcome` as is.
- **Variance `in P, out R`.** Lets a use case be referenced through a more general type without casts.
- **No base error handling.** Use cases never catch: `safeCall` already converted exceptions to values, so a
  second layer of `try/catch` would only hide bugs.
- **Lives in pure JVM domain.** No Android, no coroutine dispatchers: threading is the data layer's concern.

## Rules
- One use case per business action; name it `VerbNounUseCase` (`SearchShowsUseCase`, `GetShowUseCase`).
- Depend on repository interfaces from the feature domain, never on data implementations.
- Apply business rules, then propagate the repository `Outcome` unchanged; do not catch or re-wrap.
- Do not switch dispatchers (`withContext`) here.
- Use `Unit` as `P` when there are no parameters, and call it without arguments (`getHighlyRatedShows()`, through the
  `UseCase<Unit, R>.invoke()` extension), never `getHighlyRatedShows(Unit)`.
- A use case that observes returns a cold `Flow` from a plain `operator fun invoke()` instead (`ObserveSettingsUseCase`,
  decision "Settings observation"), exempted by name in `InheritanceRulesTest`.

## Template
```kotlin
/**
 * One business operation of the domain layer.
 *
 * Implementations hold business rules only, depend on repository interfaces, and propagate the
 * repository `Outcome` without catching: errors are already values by the time they reach here.
 *
 * @param P input of the operation; `Unit` when there is none, a small data class for several.
 * @param R result, normally `Outcome<T, DataError>`.
 */
public interface UseCase<in P, out R> {
    /**
     * Runs the operation. `suspend` so the caller's cancellation (e.g. a newer search query)
     * reaches the repository and the HTTP call; `operator` so call sites read `useCase(params)`.
     */
    public suspend operator fun invoke(params: P): R
}

/**
 * Runs an operation that takes no input: `getHighlyRatedShows()` instead of
 * `getHighlyRatedShows(Unit)`. *Rejected:* a second interface for input-less use cases, which
 * every rule about use cases would have to name too.
 */
public suspend operator fun <R> UseCase<Unit, R>.invoke(): R = invoke(Unit)
```
Implementations: [use case](../classes/use-case.md).

## How to test it
Back it with a fake repository and assert on the returned `Outcome` and on whether the repository was called.
See [test-use-case](../tests/test-use-case.md).

## Common mistakes it prevents
- Business rules living in composables or ViewModels, where they are hard to test.
- ViewModels depending directly on repository implementations or on data-layer types.
- Each use case inventing its own entry point (`execute`, `run`, `get`), making call sites inconsistent.
