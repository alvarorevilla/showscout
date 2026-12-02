# Module template — android library

Used by `:core:network`, `:feature:shows:domain`, `:feature:shows:data`.

```kotlin
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)           // if it provides/consumes DI
    alias(libs.plugins.kotlin.serialization)     // data / network only
}
android { namespace = "com.alvarorevilla.showscout.<module.path>" }
dependencies {
    implementation(projects.core.common)
    // domain: coroutines-core, javax.inject
    // data:   projects.feature.shows.domain, core.network, retrofit, serialization; test: okhttp-mockwebserver
    // network: retrofit, okhttp, logging, serialization-json
    testImplementation(projects.core.testing)
}
```
