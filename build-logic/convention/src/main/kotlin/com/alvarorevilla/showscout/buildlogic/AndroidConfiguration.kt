package com.alvarorevilla.showscout.buildlogic

import com.android.build.api.dsl.CommonExtension
import io.github.takahirom.roborazzi.RoborazziExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** Where screenshot tests keep their committed reference images. */
private const val SCREENSHOTS_DIR = "src/test/screenshots"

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
    configureQuality()
    dependencies {
        // Every Android module tests with JUnit 4 and kotlin.test assertions.
        add(Configuration.TEST_IMPLEMENTATION, libs.library(CatalogLibrary.JUNIT))
        add(Configuration.TEST_IMPLEMENTATION, libs.library(CatalogLibrary.KOTLIN_TEST))
    }
}

/**
 * Enables Compose with the compiler plugin, the BOM and preview tooling, plus the screenshot-test
 * stack: Roborazzi on Robolectric, with reference images committed in [SCREENSHOTS_DIR].
 */
internal fun Project.configureCompose(extension: CommonExtension) {
    pluginManager.apply(libs.pluginId(CatalogPlugin.KOTLIN_COMPOSE))
    extension.buildFeatures.compose = true
    dependencies {
        // One BOM aligns every Compose artifact version, in production and in tests.
        val bom = platform(libs.library(CatalogLibrary.COMPOSE_BOM))
        add(Configuration.IMPLEMENTATION, bom)
        add(Configuration.TEST_IMPLEMENTATION, bom)
        add(Configuration.ANDROID_TEST_IMPLEMENTATION, bom)
        add(Configuration.IMPLEMENTATION, libs.library(CatalogLibrary.COMPOSE_UI_TOOLING_PREVIEW))
        add(Configuration.DEBUG_IMPLEMENTATION, libs.library(CatalogLibrary.COMPOSE_UI_TOOLING))

        // Compose UI and screenshot tests on the JVM (Robolectric + Roborazzi).
        listOf(
            CatalogLibrary.ROBOLECTRIC,
            CatalogLibrary.TEST_EXT_JUNIT,
            CatalogLibrary.COMPOSE_UI_TEST_JUNIT4,
            CatalogLibrary.ROBORAZZI,
            CatalogLibrary.ROBORAZZI_COMPOSE,
            CatalogLibrary.ROBORAZZI_JUNIT_RULE
        ).forEach { alias -> add(Configuration.TEST_IMPLEMENTATION, libs.library(alias)) }
        add(
            Configuration.DEBUG_IMPLEMENTATION,
            libs.library(CatalogLibrary.COMPOSE_UI_TEST_MANIFEST)
        )
    }
    pluginManager.apply(libs.pluginId(CatalogPlugin.ROBORAZZI))
    extensions.configure<RoborazziExtension> {
        outputDir.set(layout.projectDirectory.dir(SCREENSHOTS_DIR))
    }
}
