package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/** Task name every module answers to, so one command runs all unit tests. */
private const val UNIT_TEST_TASK = "testDebugUnitTest"

/** The JVM test task it delegates to. */
private const val JVM_TEST_TASK = "test"

/**
 * Compiles against the Java 17 class library, not the JDK running Gradle (21): most of these
 * modules run on Android, so an API only Java 21 has (`Character.isEmoji`, `List.getFirst`) must
 * fail the build here instead of crashing on an older phone. *Rejected:* JVM 17 bytecode alone,
 * which checks the bytecode version but still resolves calls against the JDK 21 library.
 */
private const val JDK_RELEASE_ARG = "-Xjdk-release=17"

private const val VERIFICATION_GROUP = "verification"
private const val UNIT_TEST_TASK_DESCRIPTION =
    "Runs the unit tests (alias of `test`, so one command covers JVM and Android modules)."

/**
 * Pure Kotlin/JVM modules: `:core:common`, `:core:testing`, `:core:architecture:domain`, the
 * feature `domain` and `testing` modules and `:architecture-tests`. No Android plugin, so an
 * Android import does not compile.
 */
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
