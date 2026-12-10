# Module — pure Kotlin/JVM

## When to use
Used by `:core:common`, `:core:architecture:domain`, the feature `domain` modules, the `testing` modules (see
[testing-module](testing-module.md)) and `:architecture-tests`: code usable from every layer, or test support, with no
reason to know about Android. The compiler then rejects an `android.*` import.

- **`:core:architecture:domain`** holds `Outcome`, `DataError` and `UseCase`. They are plain types and contracts,
  so a JVM module enforces at compile time that no Android class (`Context`, `Log`, resources) can creep in. It
  also builds faster and its tests run on the plain JVM without Android stubs.
- **Feature `domain` modules** (`:feature:shows:domain`, `:feature:settings:domain`) hold entities, ports and use
  cases for the same reason (#82): `LayerRulesTest` also checks it, but the compiler fails first.
- **`:core:common`** holds `AppDispatchers` and cross-cutting utilities. Coroutines are pure Kotlin, so nothing
  forces Android here either.
- Choose this type whenever a module needs neither Android APIs, resources nor Hilt modules. If it must declare
  Hilt bindings or use Android classes, use [android-library](android-library.md) instead.

## Template
```kotlin
// build.gradle.kts
plugins {
    // Convention plugin: Kotlin JVM, JVM 17 toolchain, shared lint/format/coverage setup.
    alias(libs.plugins.showscout.jvm.library)
}
dependencies {
    // Coroutines: suspend contracts (UseCase) and dispatchers (AppDispatchers).
    implementation(libs.kotlinx.coroutines.core)
    // :core:architecture:domain also: implementation(libs.javax.inject)
    // feature domain: api(projects.core.architecture.domain); implementation(libs.javax.inject)
    // javax.inject gives @Inject for constructor injection without pulling Hilt/Android into domain.
}
```

## Notes
- No `android { }` block and no namespace: this is not an Android module.
- `:core:architecture:domain` must not depend on any other project module; it is the innermost layer.
- `:core:common` must not depend on `:core:architecture:*` or any feature.
- Do not add Retrofit, OkHttp or serialization here: transport details belong to data modules.
- Tests use the same stack as the rest (JUnit 4, coroutines-test) via `testImplementation`.
- Rules for the whole graph: [dependency-rules](dependency-rules.md).
