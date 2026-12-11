package com.alvarorevilla.showscout.buildlogic

/** Plugin aliases of `gradle/libs.versions.toml` used by the convention plugins. */
internal object CatalogPlugin {
    const val ANDROID_APPLICATION = "android-application"
    const val ANDROID_LIBRARY = "android-library"
    const val DETEKT = "detekt"
    const val HILT = "hilt"
    const val KOTLIN_COMPOSE = "kotlin-compose"
    const val KOTLIN_JVM = "kotlin-jvm"
    const val KOVER = "kover"
    const val KSP = "ksp"
    const val ROBORAZZI = "roborazzi"
    const val SPOTLESS = "spotless"
    const val SHOWSCOUT_ANDROID_APPLICATION = "showscout-android-application"
    const val SHOWSCOUT_ANDROID_LIBRARY = "showscout-android-library"
    const val SHOWSCOUT_ANDROID_LIBRARY_COMPOSE = "showscout-android-library-compose"
    const val SHOWSCOUT_HILT = "showscout-hilt"
}

/** Library aliases of `gradle/libs.versions.toml` used by the convention plugins. */
internal object CatalogLibrary {
    const val COMPOSE_BOM = "androidx-compose-bom"
    const val COMPOSE_UI_TEST_JUNIT4 = "androidx-compose-ui-test-junit4"
    const val COMPOSE_UI_TEST_MANIFEST = "androidx-compose-ui-test-manifest"
    const val COMPOSE_UI_TOOLING = "androidx-compose-ui-tooling"
    const val COMPOSE_UI_TOOLING_PREVIEW = "androidx-compose-ui-tooling-preview"
    const val HILT_ANDROID = "hilt-android"
    const val HILT_LIFECYCLE_VIEWMODEL_COMPOSE = "androidx-hilt-lifecycle-viewmodel-compose"
    const val LIFECYCLE_RUNTIME_COMPOSE = "androidx-lifecycle-runtime-compose"
    const val LIFECYCLE_VIEWMODEL_SAVEDSTATE = "androidx-lifecycle-viewmodel-savedstate"
    const val TURBINE = "turbine"
    const val HILT_COMPILER = "hilt-compiler"
    const val JUNIT = "junit"
    const val KOTLIN_TEST = "kotlin-test"
    const val COROUTINES_TEST = "kotlinx-coroutines-test"
    const val KOTLIN_METADATA_JVM = "kotlin-metadata-jvm"
    const val ROBOLECTRIC = "robolectric"

    /** The catalog names the library like the plugin; one literal, as detekt forbids repeating it. */
    const val ROBORAZZI = CatalogPlugin.ROBORAZZI
    const val ROBORAZZI_COMPOSE = "roborazzi-compose"
    const val ROBORAZZI_JUNIT_RULE = "roborazzi-junit-rule"
    const val TEST_EXT_JUNIT = "androidx-test-ext-junit"
}

/** Version aliases of `gradle/libs.versions.toml` for tools configured by version string. */
internal object CatalogVersion {
    const val COMPOSE_RULES = "composeRules"
    const val KTLINT = "ktlint"
}

/** Name of the version catalog. */
internal const val LIBS_CATALOG = "libs"
