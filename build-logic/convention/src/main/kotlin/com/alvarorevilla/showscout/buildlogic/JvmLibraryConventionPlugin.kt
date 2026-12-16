package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/** Task name every module answers to, so one command runs all unit tests. */
private const val UNIT_TEST_TASK = "testDebugUnitTest"

private const val JVM_TEST_TASK = "test"

/**
 * The Java 17 class library, not Gradle's JDK 21: a Java 21-only API fails the build instead of
 * crashing on an older phone. See decision "Build JDK".
 */
private const val JDK_RELEASE_ARG = "-Xjdk-release=17"

private const val VERIFICATION_GROUP = "verification"
private const val UNIT_TEST_TASK_DESCRIPTION =
    "Runs the unit tests (alias of `test`, so one command covers JVM and Android modules)."

/** Pure Kotlin/JVM modules (domain, testing, common, architecture tests): no Android plugin. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId(CatalogPlugin.KOTLIN_JVM))
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = ShowScoutBuildConfig.JAVA_VERSION
            targetCompatibility = ShowScoutBuildConfig.JAVA_VERSION
        }
        tasks.register(UNIT_TEST_TASK) {
            group = VERIFICATION_GROUP
            description = UNIT_TEST_TASK_DESCRIPTION
            dependsOn(JVM_TEST_TASK)
        }
        configureKotlin()
        tasks.withType<KotlinJvmCompile>().configureEach {
            compilerOptions.freeCompilerArgs.add(JDK_RELEASE_ARG)
        }
        configureQuality()
        addBaseTestLibraries()
    }
}
