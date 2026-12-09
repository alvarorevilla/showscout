// Settings data: the stored theme (Preferences DataStore), with its Hilt module.
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)
}

dependencies {
    implementation(projects.feature.settings.domain)
    implementation(libs.androidx.datastore.preferences)
    testImplementation(projects.core.testing)
}
