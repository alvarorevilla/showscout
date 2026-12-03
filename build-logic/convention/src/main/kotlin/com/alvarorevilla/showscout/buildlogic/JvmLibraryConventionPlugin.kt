package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** Task name every module answers to, so one command runs all unit tests. */
private const val UNIT_TEST_TASK = "testDebugUnitTest"

/** The JVM test task it delegates to. */
private const val JVM_TEST_TASK = "test"

private const val VERIFICATION_GROUP = "verification"
private const val UNIT_TEST_TASK_DESCRIPTION =
    "Runs the unit tests (alias of `test`, so one command covers JVM and Android modules)."

/** Pure Kotlin/JVM modules (`:core:common`, `:core:architecture:domain`, `:architecture-tests`). */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(libs.pluginId(CatalogPlugin.KOTLIN_JVM))
            extensions.configure<JavaPluginExtension> {
                sourceCompatibility = ShowScoutBuildConfig.JAVA_VERSION
                targetCompatibility = ShowScoutBuildConfig.JAVA_VERSION
            }
            configureKotlin()
            configureQuality()
            dependencies {
                // Every JVM module tests with JUnit 4 and kotlin.test assertions.
                add(Configuration.TEST_IMPLEMENTATION, libs.library(CatalogLibrary.JUNIT))
                add(Configuration.TEST_IMPLEMENTATION, libs.library(CatalogLibrary.KOTLIN_TEST))
            }
            tasks.register(UNIT_TEST_TASK) {
                group = VERIFICATION_GROUP
                description = UNIT_TEST_TASK_DESCRIPTION
                dependsOn(JVM_TEST_TASK)
            }
        }
    }
}
