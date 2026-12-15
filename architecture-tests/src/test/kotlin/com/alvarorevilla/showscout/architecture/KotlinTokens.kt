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

/**
 * Shared by every rule that reads Kotlin text, directly (string literals, `!!`) or through
 * [codeOnly] (dispatchers, design system, locale, module, cancellation and use-case rules), so all
 * agree on what is code.
 */
internal val kotlinToken = Regex(TOKEN_PATTERN)

/**
 * [this] with every string, char literal and comment blanked out, keeping offsets and line breaks
 * so line numbers stay right. What remains is code only.
 */
internal fun String.codeOnly(): String = kotlinToken.replace(this) { token ->
    token.value.blanked()
}
