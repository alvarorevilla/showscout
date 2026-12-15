package com.alvarorevilla.showscout.feature.shows.domain.model

/**
 * Any run of white space, Unicode spaces included (`\p{Z}`), so a pasted no-break space counts as
 * a space. *Rejected:* the `(?U)` flag: Android's regex engine does not support it.
 */
private const val WHITESPACE_PATTERN = "[\\s\\p{Z}]+"
private const val SPACE = " "
private val whitespace = Regex(WHITESPACE_PATTERN)

/**
 * A text worth a search request: normalized (trimmed, every run of white space one space), at most
 * [MAX_LENGTH] characters and at least [MIN_LENGTH]. The constructor is private, so the only way to
 * get one is [parse]: the use case and the repository receive a query that is already normalized
 * by its type, and the cache key comes from one place. *Rejected:* a `String` with a comment saying
 * it "arrives normalized", which nothing checked; static helpers on the use case, which
 * presentation called one by one.
 */
@JvmInline
public value class SearchQuery private constructor(public val value: String) {

    /** What a typed text is for the search. */
    public sealed interface Parsed {
        /** Nothing typed (spaces only): the start screen's content, no search. */
        public data object Blank : Parsed

        /** Shorter than [MIN_LENGTH]: no request, the screen says why. */
        public data object TooShort : Parsed

        /** Long enough to search: [query] is normalized and capped, ready for the repository. */
        public data class Valid(val query: SearchQuery) : Parsed
    }

    public companion object {
        /**
         * Shortest query worth a request; shorter ones match almost everything. Public so the
         * search screen shows the same number in its hint. Counted in UTF-16 chars, like
         * [MAX_LENGTH]: one emoji (a surrogate pair) already counts as 2.
         */
        public const val MIN_LENGTH: Int = 2

        /**
         * Longest query searched: keeps requests bounded. Applied by [parse] whatever the caller
         * sends; the search field mirrors it while typing (`SearchQueryCap`).
         */
        public const val MAX_LENGTH: Int = 100

        /**
         * The one parse of a typed [text]: normalized first (so padding never takes room from
         * letters), cut to [MAX_LENGTH] without ending in a space, then checked against
         * [MIN_LENGTH].
         */
        public fun parse(text: String): Parsed {
            val query = cap(normalize(text)).trimEnd()
            return when {
                query.isEmpty() -> Parsed.Blank
                query.length < MIN_LENGTH -> Parsed.TooShort
                else -> Parsed.Valid(SearchQuery(query))
            }
        }

        /**
         * The one normalization of a text: trimmed, every run of inner white space (Unicode ones
         * included) collapsed to one space. Public: two texts are the same search exactly when
         * their normalized forms are equal, the rule [parse] applies before capping.
         */
        public fun normalize(text: String): String = text.trim().replace(whitespace, SPACE)

        /**
         * [text] cut to [MAX_LENGTH] characters, never splitting a surrogate pair (most emoji) at
         * the limit; an emoji of several code points may lose its last ones.
         */
        private fun cap(text: String): String {
            val capped = text.take(MAX_LENGTH)
            val splitsEmoji = capped.length < text.length && capped.last().isHighSurrogate()
            return if (splitsEmoji) capped.dropLast(1) else capped
        }
    }
}
