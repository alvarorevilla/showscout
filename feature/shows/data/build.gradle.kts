// Shows data: TVMaze API, DTOs, caches and ShowRepositoryImpl (adapter), with its own Hilt module.
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)
}

dependencies {
    implementation(projects.feature.shows.domain)
    implementation(projects.core.architecture.data)
    implementation(projects.core.architecture.domain)
    implementation(projects.core.network)
    implementation(projects.core.common)
}
