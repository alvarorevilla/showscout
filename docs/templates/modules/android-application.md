# Module — android application

`:app`, the composition root.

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
        testInstrumentationRunner = "com.alvarorevilla.showscout.HiltTestRunner"
    }
}
dependencies {
    implementation(projects.feature.shows.presentation)
    implementation(projects.feature.shows.data)
    implementation(projects.core.designsystem)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    androidTestImplementation(projects.core.testing)
    androidTestImplementation(libs.hilt.android.testing)
    androidTestImplementation(libs.okhttp.mockwebserver)
}
```
