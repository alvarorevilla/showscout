package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.Test

/** Constructs that catch errors: forbidden in use cases. */
private const val RUN_CATCHING = "runCatching"
private const val CATCH_BLOCK = "catch ("

/**
 * Use cases never catch: errors are already `Outcome` values, and catching would also swallow the
 * cancellation of a superseded search.
 */
class UseCaseRulesTest {

    @Test
    fun `GIVEN use cases WHEN inspecting their code THEN they never catch`() {
        // Given
        val useCases = productionScope.classes().withNameEndingWith(USE_CASE)

        // Then
        useCases.assertFalse(strict = false) { useCase ->
            useCase.text.contains(RUN_CATCHING) || useCase.text.contains(CATCH_BLOCK)
        }
    }
}
