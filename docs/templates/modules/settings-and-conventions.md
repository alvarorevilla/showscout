# Module — settings & convention plugins

## When to use
`settings.gradle.kts` is edited when a module is added; the convention plugins in `build-logic` are used by every
module's `build.gradle.kts` through `alias(libs.plugins.showscout.*)`.

## Template
```kotlin
// settings.gradle.kts
// build-logic is an included build, so its convention plugins resolve like any other plugin.
pluginManagement { includeBuild("build-logic"); repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    // Repositories are declared once here; a module declaring its own fails the build.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "showscout"
// Enables `projects.core.common` style accessors: typos fail at compile time instead of at sync.
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")
include(":core:common", ":core:network", ":core:designsystem", ":core:ui", ":core:testing")
include(":core:architecture:domain", ":core:architecture:data", ":core:architecture:presentation")
include(":feature:shows:domain", ":feature:shows:data", ":feature:shows:presentation", ":feature:shows:testing")
include(":architecture-tests")
```

Convention plugins (`build-logic`, prefix `showscout.*`):

| Plugin | Applied by |
|---|---|
| `jvm.library` | [jvm-library](jvm-library.md) |
| `android.library` | [android-library](android-library.md), [testing-module](testing-module.md) |
| `android.library.compose` | [android-library-compose](android-library-compose.md) |
| `android.feature` | [android-feature](android-feature.md) |
| `android.application`, `android.application.compose` | [android-application](android-application.md) |
| `hilt` | modules that declare Hilt modules, and `:app` |
| `spotless`, `detekt`, `kover` | quality tooling, applied through the plugins above |

They set `compileSdk/targetSdk 36`, `minSdk 26`, JVM 17. Versions: `gradle/libs.versions.toml` (latest stable).

## Why
- **Convention plugins avoid duplicated build config.** SDK levels, JVM target, Compose setup, Hilt, lint and
  coverage would otherwise be copied into 13 `build.gradle.kts` files and drift apart. With `build-logic`, each
  module declares only what is specific to it (namespace and dependencies), and a change such as raising
  `compileSdk` is made once. This is the approach used by Now in Android.
- **Plugins compose by module type.** `android.feature` builds on `android.library` + Compose + Hilt, so the module
  type is a single line and every module of the same type is configured identically.
- **Version catalog.** All versions live in `libs.versions.toml`; modules refer to aliases, so there is one place
  to upgrade a library and no version conflicts between modules.
- **Centralized repositories and type-safe accessors.** Both turn configuration mistakes into early build failures.

## Notes
- Adding a module: create its directory ([directory-layout](directory-layout.md)), `include` it here, and pick the
  module template that matches its type.
- Never set SDK levels, JVM target or plugin versions in a module's build file; change the convention plugin or
  the catalog instead.
- **Android Lint** is configured once in the convention plugin: `lint { warningsAsErrors = true; abortOnError = true; checkDependencies = true }` on `:app`, so `lintDebug` analyses every Android module. Lint catches what detekt cannot: accessibility (content descriptions, touch targets), unused or missing resources, API-level misuse.
- Quality gate before every push: `./gradlew spotlessCheck detekt lintDebug testDebugUnitTest -Proborazzi.test.verify=true koverHtmlReport`.
