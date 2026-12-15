// Composition root: Hilt graph, MainActivity and the Navigation 3 host. No feature logic.
plugins {
    alias(libs.plugins.showscout.android.application)
    alias(libs.plugins.showscout.android.application.compose)
    alias(libs.plugins.showscout.hilt)
}

/** Version of the release being prepared. versionCode is derived so it always grows with it. */
val appVersionName = "1.0.0"

android {
    defaultConfig {
        versionName = appVersionName
        // major × 10000 + minor × 100 + patch: 0.2.0 → 200, 1.0.0 → 10000.
        versionCode = appVersionName.split(".").map(String::toInt).let { (major, minor, patch) ->
            major * 10_000 + minor * 100 + patch
        }
        // Swaps the application for HiltTestApplication in the E2E tests.
        testInstrumentationRunner = "com.alvarorevilla.showscout.HiltTestRunner"
    }
    androidResources {
        // English only, so library strings (Material, Compose, TalkBack labels) match the app's
        // text on a phone in any language; AppCompat and other libraries ship dozens.
        localeFilters += "en"
    }
    buildFeatures {
        // BuildConfig.DEBUG chooses the Logger: Logcat in debug, nothing in release.
        buildConfig = true
    }
}

dependencies {
    implementation(projects.feature.shows.presentation) // screens and navigation entries
    implementation(projects.feature.shows.data) // Hilt modules binding ShowRepository
    // The theme switch, and the theme of the whole app.
    implementation(projects.feature.settings.presentation)
    implementation(projects.feature.settings.data) // Hilt module binding SettingsRepository
    implementation(projects.feature.settings.domain) // AppSettings, read by MainActivity
    implementation(libs.androidx.appcompat) // AppCompatActivity: its localNightMode follows the app
    implementation(libs.androidx.lifecycle.runtime.compose) // collectAsStateWithLifecycle
    implementation(projects.core.designsystem) // ScoutTheme

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.coil) // singleton ImageLoader
    implementation(libs.androidx.navigation3.ui) // NavDisplay
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3) // one ViewModel store per entry
    implementation(libs.coil.network.okhttp) // images share the app's OkHttpClient
    implementation(libs.okhttp)
    implementation(projects.core.common) // Logger port bound here
    implementation(projects.core.architecture.presentation) // ImagePreloader port bound here (Coil)

    // Robolectric Hilt tests: the real app graph (AppGraphTest, MainActivityTest) on the JVM.
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
    // Same Kotlin metadata fix as the main path (see HiltConventionPlugin, with its removal
    // condition). Only here: kspTest without a processor fails in modules with no Hilt tests.
    kspTest(libs.kotlin.metadata.jvm)
    testImplementation(projects.feature.shows.domain) // ShowRepository, injected by AppGraphTest
    testImplementation(libs.okhttp.mockwebserver) // ImageLoaderTest, TestBaseUrlModule
    testImplementation(projects.core.network) // BaseUrlModule, replaced by TestBaseUrlModule

    // E2E on the connected phone: the real app graph, MockWebServer as the only fake.
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)
    kspAndroidTest(libs.kotlin.metadata.jvm) // same Kotlin metadata fix as the main path
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlin.test)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(projects.core.network) // BaseUrlModule, replaced by TestBaseUrlModule
    androidTestImplementation(projects.core.ui) // Retry label
    // The theme switch's label.
    androidTestImplementation(testFixtures(projects.feature.settings.presentation))
    // The test stack (JUnit, Robolectric, Compose UI test, Roborazzi) comes from the Compose
    // convention plugin.
}
