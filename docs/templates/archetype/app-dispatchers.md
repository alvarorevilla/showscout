# Archetype — AppDispatchers

`:core:common` · pkg `core.common.dispatchers` (pure Kotlin)

## Purpose
An injectable holder for the coroutine dispatchers. Classes that switch threads receive it through the
constructor instead of referencing `Dispatchers.IO` directly, so tests can run them on a controlled
`TestDispatcher` with virtual time.

## Why it is designed this way
- **Injected, not hardcoded.** Hardcoded dispatchers in tested classes are forbidden
  ([code-style](../../conventions/code-style.md)): work on the real `Dispatchers.IO` escapes `runTest`'s scheduler,
  so `advanceUntilIdle()` would not wait for it and tests become slow or flaky. This follows the official Android
  coroutines guidance of injecting dispatchers.
- **Interface plus default implementation.** Production binds `DefaultAppDispatchers`; tests construct the
  interface with a `TestDispatcher` for `io`, so everything runs on a single scheduler.
- **Only `io`.** It is the app's only dispatcher switch (`safeCall`); the UI runs on `viewModelScope`'s Main and
  nothing does CPU-heavy work, so `default` and `main` would be unused.
- **Lives in `:core:common` (pure JVM).** It has no Android dependency, so any module can use it. It is bound
  in `CoreDataModule` (`:core:architecture:data`) because that module already hosts Hilt and the core bindings.
- **No qualifiers.** A typed object is simpler than `@Qualifier`-annotated `CoroutineDispatcher` bindings and cannot
  be mixed up at injection sites; a new role is one more property.

## Rules
- Any class that calls `withContext` receives `AppDispatchers` in its constructor.
- In practice only the data layer switches threads (via `BaseDataSource.safeCall`); ViewModels use
  `viewModelScope` and use cases never switch dispatchers.
- Never reference `Dispatchers.*` outside `DefaultAppDispatchers`.

## Template
```kotlin
// :core:common · AppDispatchers.kt
/**
 * Dispatchers used by the app, injected so tests can replace them with a `TestDispatcher`.
 * Production implementation: [DefaultAppDispatchers], bound with Hilt in `:core:architecture:data`.
 */
public interface AppDispatchers {
    /** Blocking I/O (network, disk). Used by `BaseDataSource.safeCall`. */
    public val io: CoroutineDispatcher

    /** CPU work and app-wide coroutines (the shared network monitor's upstream). */
    public val default: CoroutineDispatcher
}

// :core:common · DefaultAppDispatchers.kt
/**
 * The production [AppDispatchers]. With `ObserveEffects` (UI, main thread), the only production
 * code allowed to reference `Dispatchers.*` directly.
 */
public class DefaultAppDispatchers @Inject constructor() : AppDispatchers {
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
}

// :core:testing · TestAppDispatchers.kt
/**
 * [AppDispatchers] for tests: every dispatcher is [testDispatcher], so work moved to `io` or
 * `default` (e.g. by `BaseDataSource.safeCall`) runs on the test scheduler and virtual time
 * controls it.
 */
public class TestAppDispatchers(testDispatcher: TestDispatcher) : AppDispatchers {
    override val io: CoroutineDispatcher = testDispatcher
    override val default: CoroutineDispatcher = testDispatcher
}
```
Bound in `CoreDataModule` (`:core:architecture:data`). Tests pass a `TestDispatcher` for `io`.

## How to test it
`DefaultAppDispatchersTest` checks that the production dispatchers are the platform ones. Every other test passes a
`TestDispatcher` for `io`, through a test `AppDispatchers` (see [test-viewmodel](../tests/test-viewmodel.md)).
`javax.inject` gives `@Inject` without Hilt, so `:core:common` stays pure Kotlin.

## Common mistakes it prevents
- Tests that pass locally but are flaky because work runs on a real thread pool.
- Tests needing real `delay`/sleep to wait for background work.
- Dispatcher choices scattered across the codebase and impossible to override.
