# Module template — android application

Used by `:app` (composition root).

```kotlin
plugins {
    alias(libs.plugins.showscout.android.application)
    alias(libs.plugins.showscout.android.application.compose)
    alias(libs.plugins.showscout.hilt)
}
android {
    namespace = "com.alvarorevilla.showscout"
    defaultConfig {
        applicationId = "com.alvarorevilla.showscout"
        versionCode = 1; versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}
dependencies {
    implementation(projects.feature.shows.presentation)
    implementation(projects.feature.shows.data)
    implementation(projects.feature.shows.domain)
    implementation(projects.core.network)
    implementation(projects.core.designsystem)
    implementation(projects.core.ui)
    implementation(projects.core.common)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.hilt.navigation.compose)
    androidTestImplementation(projects.core.testing)
}
```
