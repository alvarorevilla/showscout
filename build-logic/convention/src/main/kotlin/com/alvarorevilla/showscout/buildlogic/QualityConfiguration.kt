package com.alvarorevilla.showscout.buildlogic

import com.diffplug.gradle.spotless.SpotlessExtension
import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType

/** detekt overrides shared by every module, at the repository root. */
private const val DETEKT_CONFIG = "config/detekt/detekt.yml"

/** Android build type whose typed detekt tasks are skipped (see [configureDetekt]). */
private const val RELEASE_BUILD_TYPE = "release"

private const val KOTLIN_SOURCES = "src/**/*.kt"
private const val BUILD_SCRIPTS = "*.gradle.kts"

private const val COMPOSE_RULES_KTLINT = "io.nlopez.compose.rules:ktlint"
private const val COORDINATE_SEPARATOR = ":"

/**
 * ktlint rules for sources and scripts: Android Studio's style (100 columns), PascalCase
 * composables, and GIVEN/WHEN/THEN test names in backticks.
 */
internal val ktlintEditorConfig: Map<String, String> = mapOf(
    KtlintProperty.CODE_STYLE to KtlintProperty.CODE_STYLE_ANDROID_STUDIO,
    KtlintProperty.FUNCTION_NAMING_IGNORED_ANNOTATIONS to listOf(
        KtlintProperty.COMPOSABLE_ANNOTATION,
        KtlintProperty.TEST_ANNOTATION
    ).joinToString(KtlintProperty.ANNOTATION_SEPARATOR),
    KtlintProperty.IGNORE_BACK_TICKED_IDENTIFIER to true.toString()
)

/** Formatting, static analysis and coverage on every module, so none can opt out. */
internal fun Project.configureQuality() {
    configureSpotless()
    configureDetekt()
    pluginManager.apply(libs.pluginId(CatalogPlugin.KOVER))
}

/** `spotlessCheck` and `spotlessApply`; the Compose rules run inside ktlint. */
private fun Project.configureSpotless() {
    pluginManager.apply(libs.pluginId(CatalogPlugin.SPOTLESS))
    val ktlintVersion = libs.versionOf(CatalogVersion.KTLINT)
    val composeRules = COMPOSE_RULES_KTLINT + COORDINATE_SEPARATOR +
        libs.versionOf(CatalogVersion.COMPOSE_RULES)
    extensions.configure<SpotlessExtension> {
        kotlin {
            target(KOTLIN_SOURCES)
            ktlint(ktlintVersion)
                .customRuleSets(listOf(composeRules))
                .editorConfigOverride(ktlintEditorConfig)
        }
        kotlinGradle {
            target(BUILD_SCRIPTS)
            ktlint(ktlintVersion).editorConfigOverride(ktlintEditorConfig)
        }
    }
}

/**
 * detekt with the project overrides and no baseline; `detektMain` and `detektTest` add types. The
 * release build type has no sources of its own, so its typed tasks are skipped.
 */
internal fun Project.configureDetekt() {
    pluginManager.apply(libs.pluginId(CatalogPlugin.DETEKT))
    extensions.configure<DetektExtension> {
        buildUponDefaultConfig.set(true)
        config.setFrom(rootProject.layout.projectDirectory.file(DETEKT_CONFIG))
        parallel.set(true)
        ignoredBuildTypes.set(listOf(RELEASE_BUILD_TYPE))
    }
    tasks.withType<Detekt>().configureEach {
        jvmTarget.set(ShowScoutBuildConfig.JVM_TARGET.target)
        reports {
            html.required.set(true)
            checkstyle.required.set(false)
            sarif.required.set(false)
            markdown.required.set(false)
        }
    }
}
