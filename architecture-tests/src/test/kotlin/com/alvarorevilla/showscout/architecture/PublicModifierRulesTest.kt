package com.alvarorevilla.showscout.architecture

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

private const val PUBLIC_PATTERN = "\\bpublic\\b"

/** A backticked name (test names): text, never a modifier. */
private const val BACKTICKED_NAME_PATTERN = "`[^`\\n]*`"
private const val VIOLATIONS_MESSAGE =
    "`public` is Kotlin's default and is never written (leave it out, or narrow to internal):\n"
private const val VIOLATION_SEPARATOR = "\n"
private const val LOCATION_SEPARATOR = ":"
private const val BLANK = " "

private val publicModifier = Regex(PUBLIC_PATTERN)
private val backtickedName = Regex(BACKTICKED_NAME_PATTERN)

/** `public` is never written in any `.kt` or `.kts` file. See decision "Visibility modifiers". */
class PublicModifierRulesTest {

    @Test
    fun `GIVEN every Kotlin file and build script WHEN scanned THEN no public modifier`() {
        // Given
        val files = sourceFiles(KOTLIN_EXTENSION, SCRIPT_EXTENSION)
        assertTrue(files.isNotEmpty())

        // When
        val violations = files.flatMap { file ->
            publicModifierLines(file.readText()).map {
                "${file.relativeTo(repoRoot)}$LOCATION_SEPARATOR$it"
            }
        }

        // Then
        assertTrue(
            violations.isEmpty(),
            VIOLATIONS_MESSAGE + violations.joinToString(VIOLATION_SEPARATOR)
        )
    }

    @Test
    fun `GIVEN code with a public modifier WHEN scanned THEN its line is reported`() {
        // When
        val lines = publicModifierLines(CODE_WITH_PUBLIC)

        // Then
        assertEquals(listOf(PUBLIC_LINE), lines)
    }

    @Test
    fun `GIVEN the word only in strings, comments, backticked names WHEN scanned THEN nothing`() {
        // When
        val lines = publicModifierLines(CODE_WITHOUT_PUBLIC)

        // Then
        assertEquals(emptyList(), lines)
    }

    private fun publicModifierLines(text: String): List<Int> {
        val code = text.codeOnly().replace(backtickedName) { BLANK.repeat(it.value.length) }
        return publicModifier.findAll(code)
            .map { text.lineAt(it.range.first) }
            .distinct()
            .sorted()
            .toList()
    }

    private companion object {
        const val PUBLIC_LINE = 2
        const val CODE_WITH_PUBLIC = "val visible = 1\npublic fun shown(): Int = visible\n"
        const val CODE_WITHOUT_PUBLIC = "val text = \"public\"\n" +
            "// a public comment\n" +
            "/* a public block */\n" +
            "fun `GIVEN a public result WHEN checked THEN fine`() = Unit\n" +
            "val published = 1\n"
    }
}
