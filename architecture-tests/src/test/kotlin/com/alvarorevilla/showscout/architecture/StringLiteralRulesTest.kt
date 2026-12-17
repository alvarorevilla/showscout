package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

/** String-template parts that only reference values: `$NAME` or `${expression}`. */
private const val INTERPOLATION_PATTERN = "\\$\\{[^}]*\\}|\\$[A-Za-z_][A-Za-z0-9_]*"

private const val QUOTE = '"'
private const val VIOLATIONS_MESSAGE = "String literals must be named constants (const val):\n"
private const val VIOLATION_SEPARATOR = "\n"
private const val LINE_SEPARATOR = ":"
private const val LITERAL_SEPARATOR = "  "

/** Scanner samples: a constant, a bare literal on line 2, and a template of other values. */
private const val CONST_DECLARATION = "const val NAME = \"value\""
private const val BARE_LITERAL = "val a = 1\nval name = \"value\""
private const val BARE_LITERAL_LINE = 2
private const val BARE_LITERAL_VALUE = "\"value\""
private const val PURE_TEMPLATE = "val key = \"\$NAME\${index}\""
private const val ORDINARY_PATH = "feature/search/SearchScreen.kt"

/** A log message reads better whole, so `.warn(` (`Logger`'s only method) may take a literal. */
private const val LOG_CALL_PATTERN = "\\.warn\\("
private const val OPEN_PAREN = '('
private const val CLOSE_PAREN = ')'
private const val LOG_CALL = "logger.warn(TAG, \"Dropped: \$count (\$reason)\", e)"
private const val LOG_CALL_THEN_LITERAL = "$LOG_CALL\nval name = \"value\""

/** Preview data is sample values, read whole: its directory is not scanned. */
private const val PREVIEW_DIRECTORY = "/preview/"
private const val PREVIEW_PATH = "feature/search/preview/SearchPreviewData.kt"

private val interpolation = Regex(INTERPOLATION_PATTERN)
private val logCall = Regex(LOG_CALL_PATTERN)

/** Every string in code is a `const val` or a pure template of other values. */
class StringLiteralRulesTest {

    @Test
    fun `GIVEN all Kotlin sources WHEN scanning string literals THEN each is a named constant`() {
        // Given: Kotlin sources only; Gradle scripts (`.kts`) declare build configuration, not code
        val files = Konsist.scopeFromProject().files.filter { it.extension == KOTLIN_EXTENSION }
        assertTrue(files.isNotEmpty())

        // When
        val violations = files.flatMap(::literalsOutsideConstants)

        // Then
        assertTrue(
            violations.isEmpty(),
            VIOLATIONS_MESSAGE + violations.joinToString(VIOLATION_SEPARATOR)
        )
    }

    @Test
    fun `GIVEN a literal inside a const val WHEN scanned THEN nothing is reported`() {
        // When
        val found =
            literalsOutside(ORDINARY_PATH, CONST_DECLARATION, constants = listOf(CONST_DECLARATION))

        // Then
        assertEquals(emptyList(), found)
    }

    @Test
    fun `GIVEN a bare literal WHEN scanned THEN reported with its line`() {
        // When
        val found = literalsOutside(ORDINARY_PATH, BARE_LITERAL, constants = emptyList())

        // Then
        assertEquals(listOf(BARE_LITERAL_LINE to BARE_LITERAL_VALUE), found)
    }

    @Test
    fun `GIVEN a template of other values only WHEN scanned THEN nothing is reported`() {
        // When
        val found = literalsOutside(ORDINARY_PATH, PURE_TEMPLATE, constants = emptyList())

        // Then
        assertEquals(emptyList(), found)
    }

    @Test
    fun `GIVEN a literal in a log message WHEN scanned THEN nothing is reported`() {
        // When
        val found = literalsOutside(ORDINARY_PATH, LOG_CALL, constants = emptyList())

        // Then
        assertEquals(emptyList(), found)
    }

    @Test
    fun `GIVEN a literal after a log call WHEN scanned THEN only that literal is reported`() {
        // When
        val found = literalsOutside(ORDINARY_PATH, LOG_CALL_THEN_LITERAL, constants = emptyList())

        // Then
        assertEquals(listOf(BARE_LITERAL_LINE to BARE_LITERAL_VALUE), found)
    }

    @Test
    fun `GIVEN a bare literal in a preview package WHEN scanned THEN nothing is reported`() {
        // When
        val found = literalsOutside(PREVIEW_PATH, BARE_LITERAL, constants = emptyList())

        // Then
        assertEquals(emptyList(), found)
    }

    private fun literalsOutsideConstants(file: KoFileDeclaration): List<String> {
        val constants = file.properties(includeNested = true)
            .filter { it.hasConstModifier }
            .map { it.text }
        return literalsOutside(file.path, file.text, constants).map { (line, literal) ->
            "${file.path}$LINE_SEPARATOR$line$LITERAL_SEPARATOR$literal"
        }
    }

    private fun literalsOutside(
        path: String,
        text: String,
        constants: List<String>
    ): List<Pair<Int, String>> {
        if (PREVIEW_DIRECTORY in path) return emptyList()
        // Blank out constant declarations, keeping offsets and line breaks for line numbers.
        val code = constants.fold(text) { code, constant ->
            code.replace(constant, constant.blanked())
        }
        val logArguments = code.logArguments()
        return kotlinToken.findAll(code)
            .filter { it.value.first() == QUOTE } // comments and char literals are not strings
            .filterNot { it.value.isPureTemplate() }
            .filterNot { match -> logArguments.any { match.range.first in it } }
            .map { match -> code.lineAt(match.range.first) to match.value }
            .toList()
    }

    /** The argument list of each `.warn(` call, found in code only so a string never counts. */
    private fun String.logArguments(): List<IntRange> {
        val code = codeOnly()
        return logCall.findAll(code)
            .map { call -> call.range.last..code.closingParen(call.range.last) }
            .toList()
    }

    private fun String.closingParen(open: Int): Int {
        var depth = 0
        for (offset in open until length) {
            when (this[offset]) {
                OPEN_PAREN -> depth++
                CLOSE_PAREN -> if (--depth == 0) return offset
            }
        }
        return length
    }

    /** `"$KEY$index"` only composes other values, so it adds no new string. */
    private fun String.isPureTemplate(): Boolean =
        length > 2 && interpolation.replace(trim(QUOTE), String()).isEmpty()
}
