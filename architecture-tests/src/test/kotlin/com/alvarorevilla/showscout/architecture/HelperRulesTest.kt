package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.Konsist
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

/** Samples parsed by Konsist, never compiled (they live in test resources). */
private const val SAMPLES_DIRECTORY = "architecture-tests/src/test/resources/samples"
private const val GENERIC_CHILD = "GenericChild"
private const val PLAIN_CHILD = "PlainChild"
private const val ORPHAN = "Orphan"

/** Locks in the helpers the rules depend on, so a rule cannot pass or fail for the wrong reason. */
class HelperRulesTest {

    private val samples = Konsist.scopeFromDirectory(SAMPLES_DIRECTORY).classes()

    @Test
    fun `GIVEN a generic parent WHEN matching its bare name THEN it matches`() {
        // Given
        val sample = samples.single { it.name == GENERIC_CHILD }

        // When
        val matches = sample.hasParentNamed(USE_CASE)

        // Then
        assertTrue(matches)
    }

    @Test
    fun `GIVEN a non-generic parent WHEN matching its name THEN it matches`() {
        // Given
        val sample = samples.single { it.name == PLAIN_CHILD }

        // When
        val matches = sample.hasParentNamed(BASE_DATA_SOURCE)

        // Then
        assertTrue(matches)
    }

    @Test
    fun `GIVEN a class without that parent WHEN matching THEN it does not match`() {
        // Given
        val sample = samples.single { it.name == ORPHAN }

        // When
        val matches = sample.hasParentNamed(USE_CASE)

        // Then
        assertFalse(matches)
    }
}
