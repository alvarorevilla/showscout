// Composition root: Hilt graph, MainActivity and (from #14) the Navigation 3 host. No feature logic.
plugins {
    alias(libs.plugins.showscout.android.application)
    alias(libs.plugins.showscout.android.application.compose)
    alias(libs.plugins.showscout.hilt)
}

/** Version of the release being prepared. versionCode is derived so it always grows with it. */
val appVersionName = "0.2.0"

android {
    namespace = "com.alvarorevilla.showscout"
    defaultConfig {
        applicationId = "com.alvarorevilla.showscout"
        versionName = appVersionName
        // major × 10000 + minor × 100 + patch: 0.2.0 → 200, 1.0.0 → 10000.
        versionCode = appVersionName.split(".").map(String::toInt).let { (major, minor, patch) ->
            major * 10_000 + minor * 100 + patch
        }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

dependencies {
    implementation(projects.feature.shows.presentation)  // screens and navigation entries
    implementation(projects.feature.shows.data)          // Hilt modules binding ShowRepository
    implementation(projects.core.designsystem)           // ScoutTheme

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)  // test activity host for Compose tests
}
