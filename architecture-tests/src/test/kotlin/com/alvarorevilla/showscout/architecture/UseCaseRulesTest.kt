package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.assertFalse
import kotlin.test.assertTrue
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
        useCases.assertFalse(strict = true) { useCase -> catches(useCase.text) }
    }

    @Test
    fun `GIVEN try and catch with and without a space WHEN scanned THEN both are found`() {
        // When
        val found = listOf(CATCH_WITH_SPACE, CATCH_WITHOUT_SPACE).map(::catches)

        // Then
        assertTrue(found.all { it })
    }

    @Test
    fun `GIVEN the Flow catch operator and runCatching WHEN scanned THEN both are found`() {
        // When
        val found = listOf(FLOW_CATCH, RUN_CATCHING_CALL).map(::catches)

        // Then
        assertTrue(found.all { it })
    }

    @Test
    fun `GIVEN catch only in strings, comments and longer names WHEN scanned THEN nothing`() {
        // When
        val found = catches(NOT_A_CATCH)

        // Then
        assertFalse(found)
    }

    /** Whether [text] catches errors. */
    private fun catches(text: String): Boolean =
        text.contains(RUN_CATCHING) || text.contains(CATCH_BLOCK)

    private companion object {
        const val CATCH_WITH_SPACE = "try { load() } catch (e: IOException) { fail(e) }\n"
        const val CATCH_WITHOUT_SPACE = "try { load() } catch(e: IOException) { fail(e) }\n"
        const val FLOW_CATCH = "val shows = results.catch { emit(emptyList()) }\n"
        const val RUN_CATCHING_CALL = "val shows = runCatching { load() }\n"
        const val NOT_A_CATCH = "// never catch (e: Exception) in a use case\n" +
            "val rule = \"runCatching or .catch { }\"\n" +
            "val catchAll = catching(errors)\n"
    }
}
