package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

/** The `libs` version catalog, readable from convention plugins. */
internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named(LIBS_CATALOG)

/** Library alias from the catalog; fails the build with the alias name if it does not exist. */
internal fun VersionCatalog.library(alias: String): Provider<MinimalExternalModuleDependency> =
    findLibrary(alias).orElseThrow { missing(alias) }

/** Plugin id from the catalog, so plugin ids are never hardcoded in build-logic. */
internal fun VersionCatalog.pluginId(alias: String): String =
    findPlugin(alias).orElseThrow { missing(alias) }.get().pluginId

/** Version from the catalog, for tools configured by version string (ktlint, rule sets). */
internal fun VersionCatalog.versionOf(alias: String): String =
    findVersion(alias).orElseThrow { missing(alias) }.requiredVersion

/** Message when an alias is missing from the catalog; `%s` is the alias. */
private const val MISSING_ALIAS_MESSAGE = "'%s' not found in libs.versions.toml"

private fun missing(alias: String) = IllegalStateException(MISSING_ALIAS_MESSAGE.format(alias))

/** Separators between Gradle path segments (`:core:ui`) and package segments (`core.ui`). */
private const val GRADLE_PATH_SEPARATOR = ':'
private const val PACKAGE_SEPARATOR = '.'

/**
 * Namespace derived from the module path, e.g. `:core:architecture:data` →
 * `com.alvarorevilla.showscout.core.architecture.data`. Modules never declare it, so it cannot
 * drift from the module's location or clash with another module.
 */
internal fun Project.moduleNamespace(): String =
    ShowScoutBuildConfig.BASE_PACKAGE + path.replace(GRADLE_PATH_SEPARATOR, PACKAGE_SEPARATOR)

/** Base test stack of every module: JUnit 4, kotlin.test assertions and coroutine test APIs. */
private val BASE_TEST_LIBRARIES = listOf(
    CatalogLibrary.JUNIT,
    CatalogLibrary.KOTLIN_TEST,
    CatalogLibrary.COROUTINES_TEST
)

internal fun Project.addBaseTestLibraries() {
    BASE_TEST_LIBRARIES.forEach { alias ->
        dependencies.add(Configuration.TEST_IMPLEMENTATION, libs.library(alias))
    }
}
