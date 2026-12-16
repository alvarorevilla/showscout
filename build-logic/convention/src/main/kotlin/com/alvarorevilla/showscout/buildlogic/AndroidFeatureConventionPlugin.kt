package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Feature presentation modules: Compose library and Hilt, plus what every screen's tests need. */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId(CatalogPlugin.SHOWSCOUT_ANDROID_LIBRARY_COMPOSE))
        pluginManager.apply(libs.pluginId(CatalogPlugin.SHOWSCOUT_HILT))
        dependencies {
            listOf(
                CatalogLibrary.HILT_LIFECYCLE_VIEWMODEL_COMPOSE,
                CatalogLibrary.LIFECYCLE_RUNTIME_COMPOSE,
                CatalogLibrary.LIFECYCLE_VIEWMODEL_SAVEDSTATE
            ).forEach { alias -> add(Configuration.IMPLEMENTATION, libs.library(alias)) }
            add(Configuration.TEST_IMPLEMENTATION, libs.library(CatalogLibrary.TURBINE))
        }
    }
}
