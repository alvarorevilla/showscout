package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

/**
 * Every way to catch in code: `catch` is a soft keyword, so the word alone is a `try`/`catch` block
 * (with or without a space before its parenthesis) or the Flow `.catch` operator; any name ending
 * in `Catching` is a standard-library catch (`runCatching`, `mapCatching`, `recoverCatching`); the
 * Flow `retry` and `retryWhen` operators catch to retry. Word boundaries leave longer names
 * (`catching`, `catchAll`, `retryWhenOnline`) out.
 */
private const val CATCH_PATTERN = """\bcatch\b|\b\w*Catching\b|\bretry(When)?\b"""
private val catchUse = Regex(CATCH_PATTERN)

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
    fun `GIVEN mapCatching and recoverCatching WHEN scanned THEN both are found`() {
        // When
        val found = listOf(MAP_CATCHING_CALL, RECOVER_CATCHING_CALL).map(::catches)

        // Then
        assertTrue(found.all { it })
    }

    @Test
    fun `GIVEN the Flow retry and retryWhen operators WHEN scanned THEN both are found`() {
        // When
        val found = listOf(FLOW_RETRY, FLOW_RETRY_WHEN).map(::catches)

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

    /**
     * Whether the code of [text] (strings and comments left out) catches errors. *Rejected:* a
     * substring scan of `"catch ("` (it misses `catch(e)` and `.catch { }`, and matches comments).
     */
    private fun catches(text: String): Boolean = catchUse.containsMatchIn(text.codeOnly())

    private companion object {
        const val CATCH_WITH_SPACE = "try { load() } catch (e: IOException) { fail(e) }\n"
        const val CATCH_WITHOUT_SPACE = "try { load() } catch(e: IOException) { fail(e) }\n"
        const val FLOW_CATCH = "val shows = results.catch { emit(emptyList()) }\n"
        const val RUN_CATCHING_CALL = "val shows = runCatching { load() }\n"
        const val MAP_CATCHING_CALL = "val names = shows.mapCatching { it.names() }\n"
        const val RECOVER_CATCHING_CALL = "val shows = loaded.recoverCatching { cached() }\n"
        const val FLOW_RETRY = "val shows = results.retry(3)\n"
        const val FLOW_RETRY_WHEN = "val shows = results.retryWhen { _, _ -> true }\n"
        const val NOT_A_CATCH = "// never catch (e: Exception) in a use case\n" +
            "val rule = \"runCatching or .catch { }\"\n" +
            "val catchAll = catching(errors)\n" +
            "monitor.retryWhenOnline { retryCount++ }\n"
    }
}
