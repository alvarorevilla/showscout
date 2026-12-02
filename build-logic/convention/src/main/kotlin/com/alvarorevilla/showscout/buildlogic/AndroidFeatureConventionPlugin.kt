package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Feature presentation modules: Compose library + Hilt. Lifecycle, ViewModel and Navigation 3
 * dependencies are added here by the tasks that introduce screens.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("showscout-android-library-compose"))
        pluginManager.apply(libs.pluginId("showscout-hilt"))
    }
}
