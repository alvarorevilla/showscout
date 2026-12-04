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
  interface with one `TestDispatcher` for all three properties, so everything runs on a single scheduler.
- **Three named roles (`io`, `default`, `main`).** Callers express intent (blocking I/O, CPU work, UI) rather than
  a concrete thread pool.
- **Lives in `:core:common` (pure JVM).** It has no Android dependency, so any module can use it. It is bound
  in `CoreDataModule` (`:core:architecture:data`) because that module already hosts Hilt and the core bindings.
- **No qualifiers.** A single typed object is simpler than three `@Qualifier`-annotated `CoroutineDispatcher`
  bindings and cannot be mixed up at injection sites.

## Rules
- Any class that calls `withContext` receives `AppDispatchers` in its constructor.
- In practice only the data layer switches threads (via `BaseDataSource.safeCall`); ViewModels use
  `viewModelScope` and use cases never switch dispatchers.
- Never reference `Dispatchers.*` outside `DefaultAppDispatchers`.

- **Only `io`.** It is the app's only dispatcher switch (`safeCall`); `default` and `main` were removed in #57 because
  nothing used them (the UI runs on `viewModelScope`'s Main).

## Template
```kotlin
/**
 * Dispatchers used by the app, injected so tests can replace them with a `TestDispatcher`.
 * Production implementation: [DefaultAppDispatchers], bound with Hilt in `:core:architecture:data`.
 */
interface AppDispatchers {
    /** Blocking I/O (network, disk). Used by `BaseDataSource.safeCall`. */
    val io: CoroutineDispatcher
}

/** The only place allowed to reference `Dispatchers.*` directly. */
class DefaultAppDispatchers @Inject constructor() : AppDispatchers {
    override val io: CoroutineDispatcher = Dispatchers.IO
}

/**
 * [AppDispatchers] for tests: every dispatcher is [testDispatcher], so work moved to `io` (e.g. by
 * `BaseDataSource.safeCall`) runs on the test scheduler and virtual time controls it.
 */
class TestAppDispatchers(testDispatcher: TestDispatcher) : AppDispatchers {
    override val io: CoroutineDispatcher = testDispatcher
}
```
Bound in `CoreDataModule` (`:core:architecture:data`). Tests pass a `TestDispatcher` for all three.

## How to test it
`DefaultAppDispatchersTest` checks that the production dispatchers are the platform ones. Every other test passes a
`TestDispatcher` for all three, through a test `AppDispatchers` (see [test-viewmodel](../tests/test-viewmodel.md)).
`javax.inject` gives `@Inject` without Hilt, so `:core:common` stays pure Kotlin.

## Common mistakes it prevents
- Tests that pass locally but are flaky because work runs on a real thread pool.
- Tests needing real `delay`/sleep to wait for background work.
- Dispatcher choices scattered across the codebase and impossible to override.
