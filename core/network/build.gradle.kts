// Shared HTTP stack (OkHttp, Json, Retrofit) and the Android NetworkMonitor, provided with Hilt.
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)
}

android {
    namespace = "com.alvarorevilla.showscout.core.network"
}

dependencies {
    implementation(projects.core.common)
}
