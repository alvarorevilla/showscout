package com.alvarorevilla.showscout.buildlogic

import com.android.build.api.dsl.CommonExtension
import io.github.takahirom.roborazzi.RoborazziExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension

/** Where screenshot tests keep their committed reference images. */
private const val SCREENSHOTS_DIR = "src/test/screenshots"

/**
 * Foreign types the Compose compiler treats as stable (`List`, `java.time`, `DataError`), one list
 * for every module. See decision "Compose stability".
 */
private const val COMPOSE_STABILITY_CONFIG = "compose-stability.conf"

/** `-PcomposeReports` writes each module's stability reports; off by default (slower builds). */
private const val COMPOSE_REPORTS_PROPERTY = "composeReports"
private const val COMPOSE_REPORTS_DIR = "compose-reports"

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
    addBaseTestLibraries()
}

/** Compose (compiler, BOM, tooling) plus the screenshot-test stack: Roborazzi on Robolectric. */
internal fun Project.configureCompose(extension: CommonExtension) {
    pluginManager.apply(libs.pluginId(CatalogPlugin.KOTLIN_COMPOSE))
    extension.buildFeatures.compose = true
    extensions.configure<ComposeCompilerGradlePluginExtension> {
        stabilityConfigurationFiles.add(
            rootProject.layout.projectDirectory.file(COMPOSE_STABILITY_CONFIG)
        )
        if (providers.gradleProperty(COMPOSE_REPORTS_PROPERTY).isPresent) {
            val reports = layout.buildDirectory.dir(COMPOSE_REPORTS_DIR)
            reportsDestination.set(reports)
            metricsDestination.set(reports)
        }
    }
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
