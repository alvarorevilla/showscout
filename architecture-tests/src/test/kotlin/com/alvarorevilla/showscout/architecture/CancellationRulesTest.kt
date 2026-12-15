package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

/** A call of `runCatching`, plain or with a receiver (`value.runCatching { }`). */
private const val RUN_CATCHING_PATTERN = "\\brunCatching\\b"
private val runCatchingCall = Regex(RUN_CATCHING_PATTERN)

/**
 * `runCatching` catches `CancellationException` too: in a coroutine it turns the cancellation of a
 * superseded search into a value, and the cancelled work goes on. Errors are classified once, in
 * `safeCall`, which rethrows cancellation.
 *
 * Checked on every production file, not only on `suspend` functions: a lambda given to `launch`,
 * `flow { }` or a Flow operator is suspend code without the keyword, which a text scan cannot tell
 * apart. No production file needs `runCatching`, so there is no allowlist.
 */
class CancellationRulesTest {

    @Test
    fun `GIVEN production files WHEN inspecting code THEN no runCatching`() {
        // Given
        val files = productionScope.files

        // Then
        files.assertFalse(strict = true) { file -> usesRunCatching(file.text) }
    }

    @Test
    fun `GIVEN runCatching called plain or with a receiver WHEN scanned THEN both are found`() {
        // When
        val found = listOf(PLAIN_CALL, RECEIVER_CALL).map(::usesRunCatching)

        // Then
        assertTrue(found.all { it })
    }

    @Test
    fun `GIVEN runCatching only in strings and comments WHEN scanned THEN nothing`() {
        // When
        val found = usesRunCatching(NOT_A_CALL)

        // Then
        assertFalse(found)
    }

    /** Whether the code of [text] (strings and comments left out) calls `runCatching`. */
    private fun usesRunCatching(text: String): Boolean =
        runCatchingCall.containsMatchIn(text.codeOnly())

    private companion object {
        const val PLAIN_CALL = "val shows = runCatching { api.search(query) }\n"
        const val RECEIVER_CALL = "val shows = api.runCatching { search(query) }\n"
        const val NOT_A_CALL = "// never runCatching in suspend code\n" +
            "val rule = \"runCatching\"\n"
    }
}
