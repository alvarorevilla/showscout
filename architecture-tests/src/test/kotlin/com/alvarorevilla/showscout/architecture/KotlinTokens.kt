package com.alvarorevilla.showscout.architecture

/**
 * Raw strings, strings, chars and comments in one pass, so a `//` inside a string stays string and
 * a quote char literal never opens one.
 */
private const val TOKEN_PATTERN = "\"\"\"[\\s\\S]*?\"\"\"" +
    "|\"(?:[^\"\\\\\\n]|\\\\.)*\"" +
    "|'(?:[^'\\\\\\n]|\\\\.)*'" +
    "|/\\*[\\s\\S]*?\\*/" +
    "|//[^\\n]*"

/** Shared by every rule that reads Kotlin text, so all agree on what is code. */
internal val kotlinToken = Regex(TOKEN_PATTERN)

/** [this] with strings, chars and comments blanked, keeping offsets and line breaks. */
internal fun String.codeOnly(): String = kotlinToken.replace(this) { token ->
    token.value.blanked()
}
