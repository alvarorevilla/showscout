# Module — testing

`:core:testing` (generic) and `:feature:shows:testing` (feature fakes). Consumed only with `testImplementation` / `androidTestImplementation`.

```kotlin
plugins { alias(libs.plugins.showscout.android.library) }
android { namespace = "com.alvarorevilla.showscout.<core|feature.shows>.testing" }
dependencies {
    api(libs.junit); api(libs.kotlinx.coroutines.test); api(libs.turbine); api(libs.mockk)
    // feature testing: implementation(projects.feature.shows.domain)
}
```
