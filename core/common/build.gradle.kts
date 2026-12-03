// Pure Kotlin utilities usable from every layer (dispatchers, connectivity and logging contracts).
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

dependencies {
    api(libs.kotlinx.coroutines.core) // CoroutineDispatcher in AppDispatchers' public API
    implementation(libs.javax.inject) // @Inject without Hilt or Android
}
