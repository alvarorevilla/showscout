package com.alvarorevilla.showscout.buildlogic

import com.diffplug.gradle.spotless.SpotlessExtension
import dev.detekt.gradle.extensions.DetektExtension
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

// Kotlin sources and scripts of the root build and of build-logic itself.
private const val BUILD_LOGIC_SOURCES = "build-logic/**/*.kt"
private const val BUILD_LOGIC_MAIN_SOURCES = "build-logic/convention/src/main/kotlin"
private const val ROOT_BUILD_SCRIPTS = "*.gradle.kts"
private const val BUILD_LOGIC_BUILD_SCRIPTS = "build-logic/**/*.gradle.kts"
private const val BUILD_OUTPUTS = "**/build/**"

private const val KOVER_CONFIGURATION = "kover"

/** Modules that hold logic and are measured. UI-only, test-support modules and `:app` are not. */
private val coveredModules = listOf(
    ModulePath.CORE_COMMON,
    ModulePath.CORE_NETWORK,
    ModulePath.CORE_UI,
    ModulePath.CORE_ARCHITECTURE_DOMAIN,
    ModulePath.CORE_ARCHITECTURE_DATA,
    ModulePath.CORE_ARCHITECTURE_PRESENTATION,
    ModulePath.FEATURE_SHOWS_DOMAIN,
    ModulePath.FEATURE_SHOWS_DATA,
    ModulePath.FEATURE_SHOWS_PRESENTATION
)

private const val MIN_LINE_COVERAGE = 80
private const val COVERAGE_RULE_NAME = "Logic line coverage"

/** Composables and DI modules are verified by UI tests and Hilt, not by line coverage. */
private val excludedAnnotations = listOf(
    KoverExclusion.COMPOSABLE,
    KoverExclusion.PREVIEW,
    KoverExclusion.DAGGER_MODULE,
    // Every class Dagger/Hilt generates carries it: more robust than name patterns.
    KoverExclusion.DAGGER_GENERATED
)

private val excludedGeneratedClasses = listOf(
    KoverExclusion.FACTORY,
    KoverExclusion.FACTORY_NESTED,
    // Nested holders of generated factories do not inherit @DaggerGenerated.
    KoverExclusion.FACTORY_INSTANCE_HOLDER,
    KoverExclusion.HILT_MODULES,
    KoverExclusion.MEMBERS_INJECTOR,
    KoverExclusion.GENERATED_INJECTOR,
    KoverExclusion.HILT_PREFIX,
    KoverExclusion.HILT_AGGREGATED_DEPS,
    KoverExclusion.DAGGER_HILT_INTERNAL,
    KoverExclusion.COMPOSABLE_SINGLETONS,
    KoverExclusion.BUILD_CONFIG,
    KoverExclusion.R_CLASS,
    KoverExclusion.R_NESTED
)

/** Root project: formatting and detekt for root scripts and build-logic, and aggregated Kover. */
class RootConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        configureRootSpotless()
        configureRootDetekt()
        configureCoverage()
    }
}

private fun Project.configureRootSpotless() {
    pluginManager.apply(libs.pluginId(CatalogPlugin.SPOTLESS))
    val ktlintVersion = libs.versionOf(CatalogVersion.KTLINT)
    extensions.configure<SpotlessExtension> {
        kotlin {
            target(BUILD_LOGIC_SOURCES)
            targetExclude(BUILD_OUTPUTS)
            ktlint(ktlintVersion).editorConfigOverride(ktlintEditorConfig)
        }
        kotlinGradle {
            target(ROOT_BUILD_SCRIPTS, BUILD_LOGIC_BUILD_SCRIPTS)
            targetExclude(BUILD_OUTPUTS)
            ktlint(ktlintVersion).editorConfigOverride(ktlintEditorConfig)
        }
    }
}

/** detekt also analyzes build-logic, which no module plugin covers. */
private fun Project.configureRootDetekt() {
    configureDetekt()
    extensions.configure<DetektExtension> {
        source.setFrom(layout.projectDirectory.dir(BUILD_LOGIC_MAIN_SOURCES))
    }
}

private fun Project.configureCoverage() {
    pluginManager.apply(libs.pluginId(CatalogPlugin.KOVER))
    dependencies {
        coveredModules.forEach { path -> add(KOVER_CONFIGURATION, project(path)) }
    }
    extensions.configure<KoverProjectExtension> {
        reports {
            filters {
                excludes {
                    excludedAnnotations.forEach { annotation -> annotatedBy(annotation) }
                    classes(excludedGeneratedClasses)
                }
            }
            verify {
                rule(COVERAGE_RULE_NAME) {
                    minBound(MIN_LINE_COVERAGE)
                }
            }
        }
    }
}
