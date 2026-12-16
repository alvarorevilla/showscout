package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.assertEquals
import org.junit.Test

/** A feature package referenced in code (the feature's name is group 1), any spaces around dots. */
private const val FEATURE_REFERENCE_PATTERN =
    "\\bcom\\s*\\.\\s*alvarorevilla\\s*\\.\\s*showscout\\s*\\.\\s*feature\\s*\\.\\s*(\\w+)"
private val featureReference = Regex(FEATURE_REFERENCE_PATTERN)
private const val FEATURE_NAME_GROUP = 1

/** `core` never depends on a feature, and no feature on another; checked on the code text. */
class ModuleRulesTest {

    @Test
    fun `GIVEN core files WHEN inspecting code THEN no feature is referenced`() {
        // Given
        val coreFiles =
            productionScope.files.filter { it.packagee?.name.isInPackage(CORE_PACKAGE) }

        // Then
        coreFiles.assertFalse(strict = true) { file -> referencedFeatures(file.text).isNotEmpty() }
    }

    @Test
    fun `GIVEN feature files WHEN inspecting code THEN no other feature is referenced`() {
        // Given
        val featureFiles =
            productionScope.files.filter { it.packagee?.name.isInPackage(FEATURE_PACKAGE) }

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
        assertEquals(setOf(SHOWS, WATCHLIST), found)
    }

    @Test
    fun `GIVEN features only in strings and comments WHEN scanned THEN nothing`() {
        // When
        val found = referencedFeatures(NOT_A_REFERENCE)

        // Then
        assertEquals(emptySet(), found)
    }

    private fun referencedFeatures(text: String): Set<String> =
        featureReference.findAll(text.codeOnly())
            .map { it.groupValues[FEATURE_NAME_GROUP] }
            .toSet()

    private companion object {
        const val SHOWS = "shows"
        const val WATCHLIST = "watchlist"
        const val OTHER_FEATURES =
            "import com.alvarorevilla.showscout.feature.shows.domain.model.Show\n" +
                "val entry = com.alvarorevilla.showscout.feature.watchlist.domain.Entry\n"
        const val NOT_A_REFERENCE =
            "// com.alvarorevilla.showscout.feature.shows in a comment\n" +
                "val name = \"com.alvarorevilla.showscout.feature.watchlist\"\n"
    }
}
