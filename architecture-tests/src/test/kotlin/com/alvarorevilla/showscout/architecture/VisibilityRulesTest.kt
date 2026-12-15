package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.declaration.combined.KoClassAndInterfaceAndObjectDeclaration
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.assertEquals
import org.junit.Test

/** Sample: an internal, a private and a public result, in a sample feature's presentation. */
private const val RESULTS = "Results"
private const val PUBLIC_RESULT = "PublicResult"

/**
 * Who may see a declaration, beyond what explicit API mode already forces to be written down.
 */
class VisibilityRulesTest {

    /**
     * A result is what a ViewModel dispatches to its own reducer (decision "Internal results"):
     * code outside the module could otherwise build one and write state around the ViewModel.
     * Strict: the rule fails if no result is found.
     */
    @Test
    fun `GIVEN presentation results WHEN inspected THEN they are internal or private`() {
        // Given
        val results = productionScope.classesAndInterfacesAndObjects().presentationResults()

        // Then
        results.assertTrue(strict = true) { it.isHiddenFromOtherModules() }
    }

    @Test
    fun `GIVEN internal, private and public results WHEN checked THEN only the public one fails`() {
        // Given
        val results = sampleFile(RESULTS).classesAndInterfacesAndObjects()
            .presentationResults()

        // When
        val visible = results.filterNot { it.isHiddenFromOtherModules() }.map { it.name }

        // Then
        assertEquals(listOf(PUBLIC_RESULT), visible)
    }

    /**
     * The rule's one check, shared by the production test and its sample test so both run the
     * same code: `internal` or `private`, since either keeps the result out of other modules.
     * *Rejected:* `internal` only (a result private to its file is hidden too).
     */
    private fun KoClassAndInterfaceAndObjectDeclaration.isHiddenFromOtherModules(): Boolean =
        hasInternalModifier || hasPrivateModifier

    /** Top-level presentation types named `*Result`; their cases are nested inside them. */
    private fun List<KoClassAndInterfaceAndObjectDeclaration>.presentationResults():
        List<KoClassAndInterfaceAndObjectDeclaration> =
        filter { it.packagee?.name.isInLayer(PRESENTATION_LAYER) }
            .filter { it.name.endsWith(RESULT_SUFFIX) && it.isTopLevel }
}
