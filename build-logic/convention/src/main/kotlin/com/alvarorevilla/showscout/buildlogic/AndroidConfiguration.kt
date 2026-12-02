package com.alvarorevilla.showscout.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Configuration shared by Android application and library modules. */
internal fun Project.configureAndroid(extension: CommonExtension) {
    extension.apply {
        compileSdk {
            version = release(ShowScoutBuildConfig.COMPILE_SDK) {
                minorApiLevel = ShowScoutBuildConfig.COMPILE_SDK_MINOR
            }
        }
        defaultConfig.minSdk = ShowScoutBuildConfig.MIN_SDK
        compileOptions.sourceCompatibility = ShowScoutBuildConfig.JAVA_VERSION
        compileOptions.targetCompatibility = ShowScoutBuildConfig.JAVA_VERSION
        // Robolectric tests (smoke and screenshot tests) need the merged Android resources.
        testOptions.unitTests.isIncludeAndroidResources = true
    }
    configureKotlin()
}

/** Enables Compose with the compiler plugin, the BOM and preview tooling. */
internal fun Project.configureCompose(extension: CommonExtension) {
    pluginManager.apply(libs.pluginId("kotlin-compose"))
    extension.buildFeatures.compose = true
    dependencies {
        // One BOM aligns every Compose artifact version, in production and in tests.
        val bom = platform(libs.library("androidx-compose-bom"))
        add("implementation", bom)
        add("testImplementation", bom)
        add("androidTestImplementation", bom)
        add("implementation", libs.library("androidx-compose-ui-tooling-preview"))
        add("debugImplementation", libs.library("androidx-compose-ui-tooling"))
    }
}
