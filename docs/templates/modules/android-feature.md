# Module — android feature

Used by `:feature:shows:presentation`. The plugin applies library + compose + hilt + lifecycle/viewmodel/navigation3.

```kotlin
plugins { alias(libs.plugins.showscout.android.feature) }
android { namespace = "com.alvarorevilla.showscout.feature.shows.presentation" }
dependencies {
    implementation(projects.feature.shows.domain)
    implementation(projects.core.architecture.presentation)
    implementation(projects.core.ui)
    implementation(projects.core.designsystem)
    implementation(libs.coil.compose)
    testImplementation(projects.core.testing)
    testImplementation(projects.feature.shows.testing)
}
```
