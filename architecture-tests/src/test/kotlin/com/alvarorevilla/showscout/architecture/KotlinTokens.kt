package com.alvarorevilla.showscout.architecture

/**
 * Tokens scanned in a single pass, in this order: raw strings, strings, char literals, block
 * comments and line comments. Scanning them together means a comment marker written inside a
 * string (as in a URL) belongs to the string, and a quote char literal never opens a string.
 */
private const val TOKEN_PATTERN = "\"\"\"[\\s\\S]*?\"\"\"" +
    "|\"(?:[^\"\\\\\\n]|\\\\.)*\"" +
    "|'(?:[^'\\\\\\n]|\\\\.)*'" +
    "|/\\*[\\s\\S]*?\\*/" +
    "|//[^\\n]*"

/** Shared by the rules that read Kotlin text (string literals, `!!`), so both agree on what is code. */
internal val kotlinToken = Regex(TOKEN_PATTERN)

private const val NEW_LINE = '\n'
private const val BLANK = ' '

/**
 * [this] with every string, char literal and comment blanked out, keeping offsets and line breaks
 * so line numbers stay right. What remains is code only.
 */
internal fun String.codeOnly(): String = kotlinToken.replace(this) { token ->
    token.value.map { char -> if (char == NEW_LINE) NEW_LINE else BLANK }.joinToString(String())
}
