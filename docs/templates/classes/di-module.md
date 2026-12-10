# Class — DI module

`ShowDataModule`: `:feature:shows:data` · pkg `data.di` · `@Module @InstallIn(SingletonComponent::class)`
`CoreDataModule`: `:core:architecture:data` · `BaseUrlModule`: `:core:network`

## Purpose
Hilt modules declare how interfaces and framework objects are provided. Each Gradle module contributes the bindings
for the types it owns; `:app` is the composition root that aggregates them.

## Why it is designed this way
- **Each module provides its own bindings.** The data module binds its repository, data source and API; core
  modules bind dispatchers, clock and networking. No central module knows every implementation, which keeps
  modules decoupled and lets `internal` implementations stay internal.
- **`@Binds` for interface → implementation, `@Provides` only for objects we do not construct.** `@Binds` generates
  no extra code and documents intent; `@Provides` is needed for `retrofit.create(...)` or library types.
- **No logic inside providers** ([code-style](../../conventions/code-style.md)). Providers only construct or wire;
  branching or configuration in a provider is invisible to tests and hard to override.
- **Scopes match lifetimes.** Only what holds shared state is `@Singleton`: the caches (enforced by Konsist), OkHttp,
  Retrofit and its services. The repository is stateless, so it is not scoped; screens still share the caches.
- **Dispatchers and clock are bindings** (`AppDispatchers`, `TimeSource.WithComparableMarks`), so tests swap them for
  `TestDispatcher` and `TestTimeSource` without touching production code.
- **The base URL is its own binding** (`@BaseUrl` in `BaseUrlModule`). E2E tests replace only that module with
  `@TestInstallIn` and point the real Retrofit/OkHttp stack at a MockWebServer ([testing](../../conventions/testing.md)).
  *Rejected:* hardcoding the URL in the Retrofit provider — the test would have to replace the whole network
  module, and the E2E would no longer exercise the production client and `Json` configuration.

## Rules
- One module per Gradle module, named `<Area>Module`, installed in the narrowest component that fits.
- Abstract class with `@Binds` for implementations; `companion object` (or `object`) with `@Provides` for factories.
- Mark `@Singleton` only what holds state that must be shared.
- Anything a test must replace (URLs, clocks, dispatchers) gets its own small binding or module.
- No conditionals, I/O or configuration logic in providers.

## Template
```kotlin
// :feature:shows:data · data.di
/** Bindings owned by the shows data layer; implementations stay `internal`. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ShowDataModule {
    /** Stateless: not scoped. Its caches are the app-scoped singletons. */
    @Binds abstract fun bindRepository(impl: ShowRepositoryImpl): ShowRepository
    @Binds abstract fun bindRemote(impl: ShowRemoteDataSourceImpl): ShowRemoteDataSource

    companion object {
        /** Reuses the shared Retrofit (single OkHttp client and Json) from `:core:network`. */
        @Provides @Singleton
        fun provideApi(retrofit: Retrofit): TvMazeApi = retrofit.create(TvMazeApi::class.java)
    }
}

// :core:architecture:data · core bindings
/** Infrastructure that tests replace: dispatchers and the clock of the cache TTLs (counts deep sleep). */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class CoreDataModule {
    // Stateless bindings are not scoped: a new DefaultAppDispatchers costs nothing.
    @Binds abstract fun bindAppDispatchers(impl: DefaultAppDispatchers): AppDispatchers

    companion object {
        /** Counts deep sleep and ignores changes to the device clock. */
        @Provides fun provideTimeSource(): TimeSource.WithComparableMarks = ElapsedRealtimeTimeSource
    }
}

// :core:network · base URL is its own binding so E2E tests can replace it
/** Replaced in E2E by a `@TestInstallIn` module that returns the MockWebServer URL. */
@Module
@InstallIn(SingletonComponent::class)
object BaseUrlModule {
    @Provides @BaseUrl fun provideBaseUrl(): String = TVMAZE_BASE_URL
}

private const val TVMAZE_BASE_URL = "https://api.tvmaze.com/"
```

## How to test it
Unit tests do not use Hilt; they construct classes with fakes. The graph is verified by the instrumented E2E test,
which swaps `BaseUrlModule` for a MockWebServer URL ([test-e2e](../tests/test-e2e.md)).

## Common mistakes it prevents
- E2E tests hitting the real TVMaze API because the URL could not be overridden.
- Two repository instances with separate caches.
- Hardcoded dispatchers or clocks that make tests slow or flaky.
- Hidden logic in providers that no test covers.
