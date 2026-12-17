// Shared HTTP stack (OkHttp, Json, Retrofit) and the Android NetworkMonitor, provided with Hilt.
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)
    alias(libs.plugins.kotlin.serialization) // @Serializable test payloads
}

android {
    buildFeatures.buildConfig = true // BuildConfig.DEBUG: HTTP logging in debug builds only
}

dependencies {
    // api: feature data modules create their Retrofit services and Coil shares the client.
    api(libs.retrofit)
    api(libs.okhttp)
    implementation(projects.core.common)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.androidx.core.ktx) // getSystemService<T>()

    testImplementation(projects.core.testing)
    // retryConnectivityErrors: the shared retry rule over the real monitor
    testImplementation(projects.core.architecture.presentation)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
}
