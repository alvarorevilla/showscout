package com.alvarorevilla.showscout.feature.shows.domain.model

/** Unicode spaces too (`\p{Z}`), so a pasted no-break space counts as a space. */
private const val WHITESPACE_PATTERN = "[\\s\\p{Z}]+"
private const val WORD_SEPARATOR = " "
private val whitespace = Regex(WHITESPACE_PATTERN)

/**
 * A normalized text of [MIN_LENGTH] to [MAX_LENGTH] characters, built only by [parse]. See decision
 * "Search query type".
 */
@JvmInline
value class SearchQuery private constructor(val value: String) {

    sealed interface Parsed {
        data object Blank : Parsed

        data object TooShort : Parsed

        data class Valid(val query: SearchQuery) : Parsed
    }

    companion object {
        /** Counted in UTF-16 chars, like [MAX_LENGTH]: one emoji already counts as 2. */
        const val MIN_LENGTH: Int = 2

        const val MAX_LENGTH: Int = 100

        /** Normalizes first, so padding never takes room from letters, then caps and checks. */
        fun parse(text: String): Parsed {
            val query = cap(normalize(text)).trimEnd()
            return when {
                query.isEmpty() -> Parsed.Blank
                query.length < MIN_LENGTH -> Parsed.TooShort
                else -> Parsed.Valid(SearchQuery(query))
            }
        }

        /** Trims and collapses white space; equal results are the same search. */
        fun normalize(text: String): String = text.trim().replace(whitespace, WORD_SEPARATOR)

        /** Never splits a surrogate pair; a multi-code-point emoji may lose its last ones. */
        private fun cap(text: String): String {
            val capped = text.take(MAX_LENGTH)
            val splitsEmoji = capped.length < text.length && capped.last().isHighSurrogate()
            return if (splitsEmoji) capped.dropLast(1) else capped
        }
    }
}
