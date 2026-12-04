// Settings data: the app language (AppCompat per-app locales) and the stored theme (DataStore), with its Hilt module.
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)
}

dependencies {
    implementation(projects.feature.settings.domain)
    implementation(libs.androidx.appcompat) // AppCompatDelegate.setApplicationLocales
    implementation(libs.androidx.datastore.preferences)
    testImplementation(projects.core.testing)
    testImplementation(libs.robolectric) // configuration changes on a real Application
    testImplementation(libs.androidx.test.ext.junit)
}
