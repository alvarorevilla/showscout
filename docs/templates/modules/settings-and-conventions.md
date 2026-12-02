# Module — settings & convention plugins

```kotlin
// settings.gradle.kts
pluginManagement { includeBuild("build-logic"); repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "showscout"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")
include(":core:common", ":core:network", ":core:designsystem", ":core:ui", ":core:testing")
include(":core:architecture:domain", ":core:architecture:data", ":core:architecture:presentation")
include(":feature:shows:domain", ":feature:shows:data", ":feature:shows:presentation", ":feature:shows:testing")
```
Convention plugins (`build-logic`, prefix `showscout.*`): `jvm.library`, `android.library`, `android.library.compose`, `android.feature`, `android.application`, `android.application.compose`, `hilt`, plus `spotless`, `detekt`, `kover`. They set `compileSdk/targetSdk 36`, `minSdk 26`, JVM 17. Versions: `gradle/libs.versions.toml` (latest stable).
