// Data archetype (BaseDataSource, BaseRepository, InMemoryCache).
plugins {
    alias(libs.plugins.showscout.android.library)
}

dependencies {
    implementation(projects.core.architecture.domain)
    implementation(projects.core.common)
}
