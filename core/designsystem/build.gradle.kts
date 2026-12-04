// ScoutTheme and Scout* components: the only module that uses Material 3 directly.
plugins {
    alias(libs.plugins.showscout.android.library.compose)
}

dependencies {
    // api: modules that render UI receive the Compose UI and Material types used by ScoutTheme's API.
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.ui)
    implementation(libs.coil.compose) // ScoutAsyncImage
}
