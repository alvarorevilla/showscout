package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

/** Hilt with KSP (no kapt) for `:app` and every module that declares Hilt modules. */
class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("ksp"))
        pluginManager.apply(libs.pluginId("hilt"))
        dependencies {
            add("implementation", libs.library("hilt-android"))
            add("ksp", libs.library("hilt-compiler"))
            // Hilt's processors read Kotlin class metadata. Hilt 2.60.1 ships kotlin-metadata-jvm 2.3, which
            // rejects Kotlin 2.5 metadata; providing the matching version is the fix the Dagger docs give.
            // Remove when a Hilt release depends on kotlin-metadata-jvm >= the Kotlin version.
            add("ksp", libs.library("kotlin-metadata-jvm"))
            add("annotationProcessor", libs.library("kotlin-metadata-jvm"))
        }
        // The Hilt plugin registers generated-source folders for the unit-test variant even when a module has no
        // tests yet, so Gradle 9 reports "test sources present but no tests discovered". That is a false positive.
        tasks.withType<Test>().configureEach { failOnNoDiscoveredTests.set(false) }
    }
}
