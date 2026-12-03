// Domain archetype (Outcome, DataError, UseCase): pure Kotlin, no Android, no Retrofit.
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

dependencies {
    // suspend contracts (UseCase) only; no dispatchers or Android.
    implementation(libs.kotlinx.coroutines.core)
}
