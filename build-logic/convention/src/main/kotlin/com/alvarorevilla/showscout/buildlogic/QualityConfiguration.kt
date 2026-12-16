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

/** Files checked by Spotless in each module. */
private const val KOTLIN_SOURCES = "src/**/*.kt"
private const val BUILD_SCRIPTS = "*.gradle.kts"

/** Maven coordinates of the Compose rules for ktlint, without the version. */
private const val COMPOSE_RULES_KTLINT = "io.nlopez.compose.rules:ktlint"
private const val COORDINATE_SEPARATOR = ":"

/**
 * ktlint rules shared by sources and build scripts. `android_studio` is the style of Android
 * Studio's formatter and Google's Android Kotlin style guide (100 columns). Composables are
 * PascalCase functions; test names are GIVEN/WHEN/THEN sentences in backticks.
 */
internal val ktlintEditorConfig: Map<String, String> = mapOf(
    KtlintProperty.CODE_STYLE to KtlintProperty.CODE_STYLE_ANDROID_STUDIO,
    KtlintProperty.FUNCTION_NAMING_IGNORED_ANNOTATIONS to listOf(
        KtlintProperty.COMPOSABLE_ANNOTATION,
        KtlintProperty.TEST_ANNOTATION
    ).joinToString(KtlintProperty.ANNOTATION_SEPARATOR),
    KtlintProperty.IGNORE_BACK_TICKED_IDENTIFIER to true.toString()
)

/**
 * Quality gates applied to every module by the convention plugins, so no module can opt out:
 * formatting (Spotless + ktlint + Compose rules), static analysis (detekt) and coverage (Kover).
 */
internal fun Project.configureQuality() {
    configureSpotless()
    configureDetekt()
    pluginManager.apply(libs.pluginId(CatalogPlugin.KOVER))
}

/**
 * Formatting check (`spotlessCheck`) and fix (`spotlessApply`). The Compose rules run inside
 * ktlint.
 */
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
 * Static analysis with detekt's default rules plus the project overrides in [DETEKT_CONFIG]
 * (Compose-aware). No baseline: the project starts clean, so any issue fails the build.
 *
 * `detekt` reads the sources alone; `detektMain` and `detektTest` also resolve types against each
 * compilation's classpath, which the rules about coroutines, ignored return values, redundant
 * `suspend` and unsafe calls need. The pre-push check runs all three. The release build type has
 * no sources of its own, so its typed analysis would repeat debug's: [RELEASE_BUILD_TYPE] is
 * skipped.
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
