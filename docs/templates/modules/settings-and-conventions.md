# Module — settings & convention plugins

## When to use
`settings.gradle.kts` is edited when a module is added; the convention plugins in `build-logic` are used by every
module's `build.gradle.kts` through `alias(libs.plugins.showscout.*)`.

## Template
Copied from the code: `settings.gradle.kts`.
```kotlin
// build-logic is an included build, so its convention plugins resolve like any other plugin.
pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    // Lets Gradle download the pinned JDK (gradle/gradle-daemon-jvm.properties) on machines that
    // do not have it.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    // Repositories are declared once here; a module declaring its own fails the build.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "showscout"

// Enables `projects.core.common` style accessors: typos fail at compile time instead of at sync.
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")
include(":core:common", ":core:network", ":core:designsystem", ":core:ui", ":core:testing")
include(":core:architecture:domain", ":core:architecture:data", ":core:architecture:presentation")
include(
    ":feature:shows:domain",
    ":feature:shows:data",
    ":feature:shows:presentation",
    ":feature:shows:testing"
)
include(
    ":feature:settings:domain",
    ":feature:settings:data",
    ":feature:settings:presentation",
    ":feature:settings:testing"
)
include(":architecture-tests")
```

Convention plugins (`build-logic`, prefix `showscout.*`):

| Plugin | Applied by |
|---|---|
| `jvm.library` | [jvm-library](jvm-library.md), [testing-module](testing-module.md) |
| `android.library` | [android-library](android-library.md) |
| `android.library.compose` | [android-library-compose](android-library-compose.md) |
| `android.feature` | [android-feature](android-feature.md) |
| `android.application`, `android.application.compose` | [android-application](android-application.md) |
| `hilt` | modules that declare Hilt modules, and `:app` |
| `root` | the root `build.gradle.kts`: Spotless and detekt for build-logic, aggregated Kover with the 80 % rule |

Spotless, detekt and Kover are not plugins of their own: every convention plugin above applies them to its module
(`QualityConfiguration.kt`), so a module gets the quality tooling with its type, never as a separate `plugins {}` line.

They derive each module's `namespace` from its path (`:core:ui` → `com.alvarorevilla.showscout.core.ui`), so build scripts never declare it. They set `compileSdk 37` (minor API level 2, required by current Compose), `targetSdk 37`, `minSdk 26`, JVM 17 bytecode and Kotlin warnings as errors and progressive mode; the Compose plugins read `compose-stability.conf` and write stability reports with `-PcomposeReports`; detekt runs with type resolution (`detektMain`, `detektTest`). Gradle itself runs on JDK 21 (`gradle/gradle-daemon-jvm.properties`, downloaded through the Foojay resolver if missing). Versions: `gradle/libs.versions.toml` (latest stable).

## Why
- **Convention plugins avoid duplicated build config.** SDK levels, JVM target, Compose setup, Hilt, lint and
  coverage would otherwise be copied into every module's `build.gradle.kts` and drift apart. With `build-logic`, each
  module declares only what is specific to it (its dependencies; the namespace is derived from its path), and a change such as raising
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
- Quality gate before every push: `./gradlew spotlessCheck detekt detektMain detektTest testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport`.
