# Module — pure Kotlin/JVM

Used by `:core:common`, `:core:architecture:domain`.

```kotlin
plugins { alias(libs.plugins.showscout.jvm.library) }
dependencies {
    implementation(libs.kotlinx.coroutines.core)
    // :core:architecture:domain also: implementation(libs.javax.inject)
}
```
