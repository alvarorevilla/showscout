// Reusable screen states (ScoutLoading, ScoutEmpty, ScoutError) and DataError -> ErrorUi.
plugins {
    alias(libs.plugins.showscout.android.library.compose)
}

android {
    namespace = "com.alvarorevilla.showscout.core.ui"
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.architecture.domain)
}
