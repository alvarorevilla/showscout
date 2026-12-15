// Settings data: the stored theme (Preferences DataStore), with its Hilt module.
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)
}

dependencies {
    implementation(projects.feature.settings.domain)
    implementation(projects.core.architecture.data) // BaseRepository, the base of every repository
    implementation(projects.core.common) // Logger port for preference failures
    implementation(libs.androidx.datastore.preferences)
    testImplementation(projects.core.testing)
}
