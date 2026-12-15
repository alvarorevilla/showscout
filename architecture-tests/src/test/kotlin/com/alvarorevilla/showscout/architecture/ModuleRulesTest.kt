package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.assertEquals
import org.junit.Test

/**
 * A reference to a feature's package in code (import, fully qualified use or package line), with
 * the feature's name as group 1. Spaces around the dots are allowed by the language.
 */
private const val FEATURE_REFERENCE_PATTERN =
    "\\bcom\\s*\\.\\s*alvarorevilla\\s*\\.\\s*showscout\\s*\\.\\s*feature\\s*\\.\\s*(\\w+)"
private val featureReference = Regex(FEATURE_REFERENCE_PATTERN)
private const val FEATURE_NAME_GROUP = 1

/**
 * Direction between modules, beyond the layers: `core` is shared by every feature, so it never
 * depends on one; a feature never depends on another, so each can be built, tested and removed
 * alone (`:app` is the only place that puts them together). Gradle is the first guard, since the
 * module dependency is missing; this rule keeps the intent if someone adds that dependency.
 * Checked on the code text, so a fully qualified use counts as much as an import.
 */
class ModuleRulesTest {

    @Test
    fun `GIVEN core files WHEN inspecting code THEN no feature is referenced`() {
        // Given
        val coreFiles = productionScope.files.filter { it.packagee?.name.isIn(CORE_PACKAGE) }

        // Then
        coreFiles.assertFalse(strict = true) { file -> referencedFeatures(file.text).isNotEmpty() }
    }

    @Test
    fun `GIVEN feature files WHEN inspecting code THEN no other feature is referenced`() {
        // Given
        val featureFiles = productionScope.files.filter { it.packagee?.name.isIn(FEATURE_PACKAGE) }

        // Then
        featureFiles.assertFalse(strict = true) { file ->
            val own = file.packagee?.name?.let(::referencedFeatures).orEmpty()
            (referencedFeatures(file.text) - own).isNotEmpty()
        }
    }

    @Test
    fun `GIVEN an import and a qualified use of two features WHEN scanned THEN both are found`() {
        // When
        val found = referencedFeatures(OTHER_FEATURES)

        // Then
        assertEquals(setOf(SHOWS, SETTINGS), found)
    }

    @Test
    fun `GIVEN features only in strings and comments WHEN scanned THEN nothing`() {
        // When
        val found = referencedFeatures(NOT_A_REFERENCE)

        // Then
        assertEquals(emptySet(), found)
    }

    /** Names of the features the code of [text] references (strings and comments left out). */
    private fun referencedFeatures(text: String): Set<String> =
        featureReference.findAll(text.codeOnly())
            .map { it.groupValues[FEATURE_NAME_GROUP] }
            .toSet()

    /** Whether this package is [root] or one of its subpackages. */
    private fun String?.isIn(root: String): Boolean =
        this == root || this?.startsWith(root + PACKAGE_SEPARATOR) == true

    private companion object {
        const val SHOWS = "shows"
        const val SETTINGS = "settings"
        const val OTHER_FEATURES =
            "import com.alvarorevilla.showscout.feature.shows.domain.model.Show\n" +
                "val theme = com.alvarorevilla.showscout.feature.settings.domain.Theme.Dark\n"
        const val NOT_A_REFERENCE =
            "// com.alvarorevilla.showscout.feature.shows in a comment\n" +
                "val name = \"com.alvarorevilla.showscout.feature.settings\"\n"
    }
}
