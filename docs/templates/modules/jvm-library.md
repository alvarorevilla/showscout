# Module — pure Kotlin/JVM

## When to use
Used by `:core:common`, `:core:architecture:domain`, the feature `domain` modules, the `testing` modules (see
[testing-module](testing-module.md)) and `:architecture-tests`: code usable from every layer, or test support, with no
reason to know about Android. The compiler then rejects an `android.*` import.

- **`:core:architecture:domain`** holds `Outcome`, `DataError` and `UseCase`. They are plain types and contracts,
  so a JVM module enforces at compile time that no Android class (`Context`, `Log`, resources) can creep in. It
  also builds faster and its tests run on the plain JVM without Android stubs.
- **Feature `domain` modules** (`:feature:shows:domain`, `:feature:settings:domain`) hold entities, ports and use
  cases for the same reason: `LayerRulesTest` also checks it, but the compiler fails first.
- **`:core:common`** holds `AppDispatchers` and cross-cutting utilities. Coroutines are pure Kotlin, so nothing
  forces Android here either.
- Choose this type whenever a module needs neither Android APIs, resources nor Hilt modules. If it must declare
  Hilt bindings or use Android classes, use [android-library](android-library.md) instead.

## Template
Copied from the code: a feature domain, then `:core:common`. `:core:architecture:domain` has no dependencies.
```kotlin
// :feature:shows:domain · build.gradle.kts
// Shows domain: Show, ShowRepository (port) and use cases. No infrastructure.
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

dependencies {
    api(projects.core.architecture.domain) // Outcome, DataError and UseCase in the public API
    implementation(libs.javax.inject) // @Inject constructors, resolved by Hilt in :app

    testImplementation(projects.core.testing)
    testImplementation(projects.feature.shows.testing)
}

// :core:common · build.gradle.kts
// Pure Kotlin utilities usable from every layer (dispatchers, connectivity and logging contracts).
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

dependencies {
    api(libs.kotlinx.coroutines.core) // CoroutineDispatcher in AppDispatchers' public API
    implementation(libs.javax.inject) // @Inject without Hilt or Android
}
```

## Notes
- No `android { }` block and no namespace: this is not an Android module.
- `:core:architecture:domain` has no dependencies at all; it is the innermost layer.
- `api` only for a dependency whose types appear in the module's public API, with a comment saying which.
- `:core:common` must not depend on `:core:architecture:*` or any feature.
- Do not add Retrofit, OkHttp or serialization here: transport details belong to data modules.
- Tests use the same stack as the rest through `testImplementation(projects.core.testing)`.
- Rules for the whole graph: [dependency-rules](dependency-rules.md).
