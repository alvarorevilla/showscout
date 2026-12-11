package com.alvarorevilla.showscout.buildlogic

/** Gradle paths of the modules referenced by build-logic. */
internal object ModulePath {
    const val CORE_COMMON = ":core:common"
    const val CORE_NETWORK = ":core:network"
    const val CORE_UI = ":core:ui"
    const val CORE_ARCHITECTURE_DOMAIN = ":core:architecture:domain"
    const val CORE_ARCHITECTURE_DATA = ":core:architecture:data"
    const val CORE_ARCHITECTURE_PRESENTATION = ":core:architecture:presentation"
    const val FEATURE_SHOWS_DOMAIN = ":feature:shows:domain"
    const val FEATURE_SHOWS_DATA = ":feature:shows:data"
    const val FEATURE_SHOWS_PRESENTATION = ":feature:shows:presentation"
    const val FEATURE_SETTINGS_DOMAIN = ":feature:settings:domain"
    const val FEATURE_SETTINGS_DATA = ":feature:settings:data"
    const val FEATURE_SETTINGS_PRESENTATION = ":feature:settings:presentation"
}

/** Gradle dependency configurations. */
internal object Configuration {
    const val ANDROID_TEST_IMPLEMENTATION = "androidTestImplementation"
    const val ANNOTATION_PROCESSOR = "annotationProcessor"
    const val DEBUG_IMPLEMENTATION = "debugImplementation"
    const val IMPLEMENTATION = "implementation"
    const val KSP = "ksp"
    const val TEST_IMPLEMENTATION = "testImplementation"
}
