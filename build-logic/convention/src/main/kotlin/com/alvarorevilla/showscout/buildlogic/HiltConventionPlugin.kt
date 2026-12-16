package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

/** Hilt with KSP (no kapt) for `:app` and every module that declares Hilt modules. */
class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId(CatalogPlugin.KSP))
        pluginManager.apply(libs.pluginId(CatalogPlugin.HILT))
        dependencies {
            add(Configuration.IMPLEMENTATION, libs.library(CatalogLibrary.HILT_ANDROID))
            add(Configuration.KSP, libs.library(CatalogLibrary.HILT_COMPILER))
            // Hilt 2.60.1's own kotlin-metadata-jvm cannot read Kotlin 2.5; the matching version is
            // Dagger's documented fix (decision "Hilt + Kotlin 2.5").
            val kotlinMetadata = libs.library(CatalogLibrary.KOTLIN_METADATA_JVM)
            add(Configuration.KSP, kotlinMetadata)
            add(Configuration.ANNOTATION_PROCESSOR, kotlinMetadata)
        }
        // The Hilt plugin registers generated-source folders for the unit-test variant even when a
        // module has no tests, so Gradle 9 reports "no tests discovered": a false positive.
        tasks.withType<Test>().configureEach { failOnNoDiscoveredTests.set(false) }
    }
}
