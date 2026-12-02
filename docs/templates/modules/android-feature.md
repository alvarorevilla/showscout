# Module template — android feature

Used by `:feature:shows:presentation`. The feature plugin applies library + compose + hilt and adds lifecycle/viewmodel/navigation deps.

```kotlin
plugins { alias(libs.plugins.showscout.android.feature) }
android { namespace = "com.alvarorevilla.showscout.feature.shows.presentation" }
dependencies {
    implementation(projects.feature.shows.domain)
    implementation(projects.core.ui)
    implementation(projects.core.designsystem)
    implementation(projects.core.common)
    testImplementation(projects.core.testing)
}
```
