# Module — android library

Used by `:core:architecture:data`, `:core:architecture:presentation`, `:core:network`, `:feature:shows:domain`, `:feature:shows:data`.

```kotlin
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)          // if it declares Hilt modules
    alias(libs.plugins.kotlin.serialization)    // data / network only
}
android { namespace = "com.alvarorevilla.showscout.<module.path>" }
dependencies {
    // feature domain:  :core:architecture:domain
    // feature data:    feature domain, :core:architecture:data, :core:network, :core:common, retrofit, serialization
    // arch data:       :core:architecture:domain, :core:common, retrofit (HttpException)
    // arch presentation: :core:architecture:domain, lifecycle-viewmodel
    testImplementation(projects.core.testing)
}
```
