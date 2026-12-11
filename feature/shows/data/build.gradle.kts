// Shows data: TVMaze API, DTOs, mappers, caches and ShowRepositoryImpl (adapter), with its own
// Hilt module.
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)
    alias(libs.plugins.kotlin.serialization) // @Serializable DTOs
}

dependencies {
    implementation(projects.feature.shows.domain)
    implementation(projects.core.architecture.data)
    implementation(projects.core.network)
    implementation(projects.core.common)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.core.ktx) // HtmlCompat (androidx.core) for the summary

    testImplementation(projects.core.testing)
    testImplementation(projects.feature.shows.testing)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.retrofit.converter.kotlinx.serialization)
    testImplementation(libs.robolectric) // HtmlCompat runs on Android classes
    testImplementation(libs.androidx.test.ext.junit)
}
