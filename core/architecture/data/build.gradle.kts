// Data archetype (BaseDataSource, BaseRepository, InMemoryCache) and the core Hilt bindings.
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)
}

dependencies {
    // api: subclasses see Outcome/DataError, AppDispatchers and Logger in the base constructors.
    api(projects.core.architecture.domain)
    api(projects.core.common)
    implementation(libs.retrofit) // HttpException, mapped once in safeCall (brings OkHttp)

    testImplementation(projects.core.testing)
    testImplementation(libs.robolectric) // ElapsedRealtimeTimeSourceTest: Android's SystemClock
    testImplementation(libs.androidx.test.ext.junit)
}
