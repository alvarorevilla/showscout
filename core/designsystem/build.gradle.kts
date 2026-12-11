// ScoutTheme and Scout* components: the only module that uses Material 3 directly.
plugins {
    alias(libs.plugins.showscout.android.library.compose)
}

android {
    // Test helpers shared by every module's UI tests: screenshot capture and UriHandler fakes.
    testFixtures.enable = true
}

dependencies {
    // api: modules that render UI receive the Compose UI and Material types used by ScoutTheme's
    // API.
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.ui)
    implementation(libs.coil.compose) // ScoutAsyncImage
    // ScoutAsyncImage collects the painter state with the lifecycle, as every screen does.
    implementation(libs.androidx.lifecycle.runtime.compose)

    testFixturesApi(platform(libs.androidx.compose.bom))
    // ComposeContentTestRule is part of the helpers' API.
    testFixturesApi(libs.androidx.compose.ui.test.junit4)
    testFixturesImplementation(libs.coil.compose) // ScoutPosters in Coil's memory cache
    // ApplicationProvider (androidx.test:core, through ext.junit), to seed the posters early.
    testFixturesImplementation(libs.androidx.test.ext.junit)
    testFixturesImplementation(libs.kotlin.test) // assertTouchTargetIsAtLeast
    testFixturesImplementation(libs.roborazzi)
    testFixturesImplementation(libs.roborazzi.compose)
}
