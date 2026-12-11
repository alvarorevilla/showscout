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
            // Hilt's processors read Kotlin class metadata. Hilt 2.60.1 ships kotlin-metadata-jvm
            // 2.3, which reads metadata up to Kotlin 2.4 and rejects 2.5's; providing the matching
            // version is the fix the Dagger docs give. Remove when Hilt depends on a version that
            // reads the project's Kotlin.
            val kotlinMetadata = libs.library(CatalogLibrary.KOTLIN_METADATA_JVM)
            add(Configuration.KSP, kotlinMetadata)
            add(Configuration.ANNOTATION_PROCESSOR, kotlinMetadata)
        }
        // The Hilt plugin registers generated-source folders for the unit-test variant even when a
        // module has no tests yet, so Gradle 9 reports "no tests discovered": a false positive.
        tasks.withType<Test>().configureEach { failOnNoDiscoveredTests.set(false) }
    }
}
