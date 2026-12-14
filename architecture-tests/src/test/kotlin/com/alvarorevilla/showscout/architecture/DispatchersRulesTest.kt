package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

/**
 * `kotlinx.coroutines.Dispatchers` written in code: its import, an import of one of its members
 * (`Dispatchers.IO`) and a fully qualified use all contain it. Spaces around the dots are allowed by
 * the language, so they are matched too. A wildcard `kotlinx.coroutines.*` import cannot hide a use:
 * ktlint's `no-wildcard-imports` already fails the build.
 */
private const val DISPATCHERS_PATTERN = "\\bkotlinx\\s*\\.\\s*coroutines\\s*\\.\\s*Dispatchers\\b"
private val dispatchers = Regex(DISPATCHERS_PATTERN)

/**
 * Dispatchers are injected through `AppDispatchers`, so tests can replace them with a
 * `TestDispatcher`. Only `DefaultAppDispatchers`, `ObserveEffects` (UI, main thread) and
 * test-support modules may reference `Dispatchers.*`.
 */
class DispatchersRulesTest {

    @Test
    fun `GIVEN production files WHEN inspecting code THEN only allowed files use Dispatchers`() {
        // Given
        val files = productionScope.files
            .filterNot { it.name == DEFAULT_APP_DISPATCHERS }
            // UI effect collector bound to the main thread (Main.immediate), documented exception.
            .filterNot { it.name == OBSERVE_EFFECTS }
            // Test-support modules replace dispatchers on purpose (MainDispatcherRule).
            .filterNot { file -> file.packagee?.name?.matches(testSupportPackage) == true }

        // Then
        files.assertFalse(strict = false) { file -> usesDispatchers(file.text) }
    }

    @Test
    fun `GIVEN imports of Dispatchers, of a member or aliased WHEN scanned THEN all are found`() {
        // When
        val found = listOf(CLASS_IMPORT, MEMBER_IMPORT, ALIASED_IMPORT).map(::usesDispatchers)

        // Then
        assertTrue(found.all { it })
    }

    @Test
    fun `GIVEN a fully qualified use in code WHEN scanned THEN it is found`() {
        // When
        val found = usesDispatchers(QUALIFIED_USE)

        // Then
        assertTrue(found)
    }

    @Test
    fun `GIVEN the name only in strings, comments or AppDispatchers WHEN scanned THEN nothing`() {
        // When
        val found = usesDispatchers(NOT_A_USE)

        // Then
        assertFalse(found)
    }

    /** Whether the code of [text] (strings and comments left out) references `Dispatchers`. */
    private fun usesDispatchers(text: String): Boolean =
        dispatchers.containsMatchIn(text.codeOnly())

    private companion object {
        const val CLASS_IMPORT = "import kotlinx.coroutines.Dispatchers\n"
        const val MEMBER_IMPORT = "import kotlinx.coroutines.Dispatchers.IO\n"
        const val ALIASED_IMPORT = "import kotlinx.coroutines.Dispatchers as Pool\n"
        const val QUALIFIED_USE = "val io = kotlinx.coroutines.Dispatchers.IO\n"
        const val NOT_A_USE = "// kotlinx.coroutines.Dispatchers.IO in a comment\n" +
            "val name = \"kotlinx.coroutines.Dispatchers\"\n" +
            "class Default(val pool: AppDispatchers)\n"
    }
}
