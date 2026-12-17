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
private const val COMMA = ','
private const val LOG_CALL = "logger.warn(TAG, \"Dropped: \$count (\$reason)\", e)"
private const val LOG_CALL_THEN_LITERAL = "$LOG_CALL\nval name = \"value\""
private const val LITERAL_TAG = "\"Tag\""
private const val LOG_CALL_WITH_LITERAL_TAG = "logger.warn($LITERAL_TAG, \"Dropped\")"
private const val PREVIEW_CHECKOUT = "/home/preview/repo/"
private const val PATH_UNDER_PREVIEW = "${PREVIEW_CHECKOUT}feature/src/SearchScreen.kt"

/** Preview data is sample values, read whole: its directory is not scanned. */
private const val PREVIEW_DIRECTORY = "/preview/"
private const val PREVIEW_PATH = "feature/search/src/main/search/preview/SearchPreviewData.kt"
private const val SOURCE_SET_ROOT = "/src/"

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
    fun `GIVEN a literal log tag WHEN scanned THEN the tag is reported`() {
        // When
        val found =
            literalsOutside(ORDINARY_PATH, LOG_CALL_WITH_LITERAL_TAG, constants = emptyList())

        // Then
        assertEquals(listOf(1 to LITERAL_TAG), found)
    }

    @Test
    fun `GIVEN a checkout under a preview folder WHEN scanned THEN literals are still reported`() {
        // When
        val found = literalsOutside(PATH_UNDER_PREVIEW, BARE_LITERAL, constants = emptyList())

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
        val inSources = path.substringAfter(SOURCE_SET_ROOT, missingDelimiterValue = String())
        if (PREVIEW_DIRECTORY in inSources) return emptyList()
        // Blank out constant declarations, keeping offsets and line breaks for line numbers.
        val code = constants.fold(text) { code, constant ->
            code.replace(constant, constant.blanked())
        }
        val logMessages = code.logMessages()
        return kotlinToken.findAll(code)
            .filter { it.value.first() == QUOTE } // comments and char literals are not strings
            .filterNot { it.value.isPureTemplate() }
            .filterNot { match -> logMessages.any { match.range.first in it } }
            .map { match -> code.lineAt(match.range.first) to match.value }
            .toList()
    }

    /** The message (second argument) of each `.warn(` call, found in code only. */
    private fun String.logMessages(): List<IntRange> {
        val code = codeOnly()
        return logCall.findAll(code).mapNotNull { call -> code.secondArgument(call.range.last) }
            .toList()
    }

    private fun String.secondArgument(open: Int): IntRange? {
        var depth = 0
        var start = -1
        var end = -1
        var offset = open
        while (offset < length && end < 0) {
            when (this[offset]) {
                OPEN_PAREN -> depth++

                CLOSE_PAREN -> if (--depth == 0) end = offset

                COMMA -> if (depth == 1 && start >= 0) {
                    end = offset
                } else if (depth == 1) {
                    start = offset + 1
                }
            }
            offset++
        }
        return (start until end).takeIf { start >= 0 && end >= 0 }
    }

    /** `"$KEY$index"` only composes other values, so it adds no new string. */
    private fun String.isPureTemplate(): Boolean =
        length > 2 && interpolation.replace(trim(QUOTE), String()).isEmpty()
}
