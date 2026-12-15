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
  Retrofit, the application scope (`ApplicationScopeModule`) and the network monitor
  (`ConnectivityManagerNetworkMonitor`, one system callback for the app). `TvMazeApi` and the repository are stateless,
  so they are not scoped; they share the client and the caches.
- **Dispatchers and clock are bindings** (`AppDispatchers`, `TimeSource.WithComparableMarks`), so tests swap them for
  `TestDispatcher` and `TestTimeSource` without touching production code.
- **The base URL is its own binding** (`@BaseUrl` in `BaseUrlModule`). E2E tests replace only that module with
  `@TestInstallIn` and point the real Retrofit/OkHttp stack at a MockWebServer ([testing](../../conventions/testing.md)).
  *Rejected:* hardcoding the URL in the Retrofit provider — the test would have to replace the whole network
  module, and the E2E would no longer exercise the production client and `Json` configuration.

## Rules
- One module per Gradle module, named `<Area>Module`, installed in the narrowest component that fits.
- Interface with `@Binds` for implementations (it holds no state or code, decision "Hilt modules"); its `companion
  object` (or an `object` module) with `@Provides` for factories.
- `public` only when another module names it (`BaseUrlModule`, replaced by the tests of `:app`); otherwise `internal`.
- Mark `@Singleton` only what holds state that must be shared.
- Anything a test must replace (URLs, clocks, dispatchers) gets its own small binding or module.
- No conditionals, I/O or configuration logic in providers.

## Template
```kotlin
// :feature:shows:data · ShowDataModule.kt
/**
 * Bindings of the shows data layer. Implementations stay `internal`; `:app` only includes this
 * module.
 */
@Module
@InstallIn(SingletonComponent::class)
internal interface ShowDataModule {

    /**
     * Stateless (its caches are the app-scoped singletons), so not scoped.
     */
    @Binds
    fun bindRepository(impl: ShowRepositoryImpl): ShowRepository

    @Binds
    fun bindRemoteDataSource(impl: ShowRemoteDataSourceImpl): ShowRemoteDataSource

    companion object {
        /**
         * Reuses the shared Retrofit (single OkHttp client and Json) from `:core:network`. Not
         * scoped: the service is a stateless proxy, and Retrofit keeps the parsed methods in the
         * shared instance.
         */
        @Provides
        fun provideTvMazeApi(retrofit: Retrofit): TvMazeApi = retrofit.create()
    }
}

// :core:architecture:data · CoreDataModule.kt
/**
 * Core bindings used by every data module: production dispatchers and the clock that drives cache
 * TTLs (elapsed realtime: it keeps counting while the phone sleeps). Unit tests do not replace it:
 * they pass `TestAppDispatchers` and `TestTimeSource` to the classes directly.
 */
@Module
@InstallIn(SingletonComponent::class)
internal interface CoreDataModule {

    @Binds
    fun bindAppDispatchers(impl: DefaultAppDispatchers): AppDispatchers

    companion object {
        /**
         * Counts deep sleep and ignores changes to the device clock: [ElapsedRealtimeTimeSource].
         */
        @Provides
        fun provideTimeSource(): TimeSource.WithComparableMarks = ElapsedRealtimeTimeSource
    }
}

// :core:network · BaseUrlModule.kt
/** Public TVMaze API: no key, ~20 calls / 10 s per IP (HTTP 429 beyond that). */
private const val TVMAZE_BASE_URL = "https://api.tvmaze.com/"

/** Replaced in E2E by a `@TestInstallIn` module that returns the MockWebServer URL. */
@Module
@InstallIn(SingletonComponent::class)
object BaseUrlModule {
    @Provides
    @BaseUrl
    fun provideBaseUrl(): String = TVMAZE_BASE_URL
}
```

## How to test it
Unit tests do not use Hilt; they construct classes with fakes. The graph is verified by the instrumented E2E test,
which swaps `BaseUrlModule` for a MockWebServer URL ([test-e2e](../tests/test-e2e.md)).

## Common mistakes it prevents
- E2E tests hitting the real TVMaze API because the URL could not be overridden.
- Two repository instances with separate caches.
- Hardcoded dispatchers or clocks that make tests slow or flaky.
- Hidden logic in providers that no test covers.
