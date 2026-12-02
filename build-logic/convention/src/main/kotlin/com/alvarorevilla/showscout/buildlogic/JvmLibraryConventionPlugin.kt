package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure

/** Pure Kotlin/JVM modules (`:core:common`, `:core:architecture:domain`): no Android at all. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("kotlin-jvm"))
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = ShowScoutBuildConfig.JAVA_VERSION
            targetCompatibility = ShowScoutBuildConfig.JAVA_VERSION
        }
        configureKotlin()
    }
}
