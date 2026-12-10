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

/** Class and annotation patterns excluded from coverage. */
internal object KoverExclusion {
    const val COMPOSABLE = "androidx.compose.runtime.Composable"
    const val PREVIEW = "androidx.compose.ui.tooling.preview.Preview"
    const val DAGGER_MODULE = "dagger.Module"
    const val DAGGER_GENERATED = "dagger.internal.DaggerGenerated"
    const val FACTORY_INSTANCE_HOLDER = "*Factory\$InstanceHolder"
    const val FACTORY = "*_Factory"
    const val FACTORY_NESTED = "*_Factory$*"
    const val HILT_MODULES = "*_HiltModules*"
    const val MEMBERS_INJECTOR = "*_MembersInjector"
    const val GENERATED_INJECTOR = "*_GeneratedInjector"
    const val HILT_PREFIX = "Hilt_*"
    const val HILT_AGGREGATED_DEPS = "hilt_aggregated_deps.*"
    const val DAGGER_HILT_INTERNAL = "dagger.hilt.internal.*"
    const val COMPOSABLE_SINGLETONS = "*ComposableSingletons*"
    const val BUILD_CONFIG = "*.BuildConfig"
    const val R_CLASS = "*.R"
    const val R_NESTED = "*.R$*"
}

/** ktlint `.editorconfig` properties set through Spotless (there is no `.editorconfig` file). */
internal object KtlintProperty {
    const val CODE_STYLE = "ktlint_code_style"
    const val CODE_STYLE_ANDROID_STUDIO = "android_studio"
    const val FUNCTION_NAMING_IGNORED_ANNOTATIONS =
        "ktlint_function_naming_ignore_when_annotated_with"
    const val COMPOSABLE_ANNOTATION = "Composable"

    /** Instrumented test names use underscores (no spaces allowed there), so `@Test` is exempt. */
    const val TEST_ANNOTATION = "Test"
    const val ANNOTATION_SEPARATOR = ","
    const val IGNORE_BACK_TICKED_IDENTIFIER = "ktlint_ignore_back_ticked_identifier"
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

    /** Plugin and library share the catalog alias. */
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

/** Gradle dependency configurations. */
internal object Configuration {
    const val ANDROID_TEST_IMPLEMENTATION = "androidTestImplementation"
    const val ANNOTATION_PROCESSOR = "annotationProcessor"
    const val DEBUG_IMPLEMENTATION = "debugImplementation"
    const val IMPLEMENTATION = "implementation"

    /** The KSP plugin's configuration has the same name as its catalog alias. */
    const val KSP = CatalogPlugin.KSP
    const val TEST_IMPLEMENTATION = "testImplementation"
}
