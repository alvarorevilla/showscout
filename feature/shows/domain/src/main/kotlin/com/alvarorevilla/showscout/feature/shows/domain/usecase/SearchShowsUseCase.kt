package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.domain.usecase.UseCase
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import javax.inject.Inject

/**
 * Any run of white space, Unicode spaces included (`\p{Z}`), so a pasted no-break space counts as
 * a space. *Rejected:* the `(?U)` flag: Android's regex engine does not support it.
 */
private const val WHITESPACE_PATTERN = "[\\s\\p{Z}]+"
private const val SPACE = " "
private val WHITESPACE = Regex(WHITESPACE_PATTERN)

/**
 * Searches shows by free text.
 *
 * Business rule: queries shorter than [MIN_QUERY_LENGTH] after trimming are not searched and yield
 * an empty success, so the repository and the network are never called for them; queries
 * longer than [MAX_QUERY_LENGTH] are cut ([cap]) before the request, never ending in a space.
 * Failures from the repository are propagated untouched; this class never catches.
 */
class SearchShowsUseCase @Inject constructor(private val repository: ShowRepository) :
    UseCase<String, ShowOutcome<List<Show>>> {

    companion object {
        /**
         * Shortest query worth a request; shorter ones match almost everything. Public so the
         * search screen applies the same business rule (TooShort) instead of a copy. Counted in
         * UTF-16 chars, like [MAX_QUERY_LENGTH]: one emoji (a surrogate pair) already counts as 2.
         */
        const val MIN_QUERY_LENGTH = 2

        /**
         * Longest query searched: keeps requests bounded. Applied here by [cap], whatever the
         * caller sends; the search field mirrors it while typing (`SearchQueryCap`).
         */
        const val MAX_QUERY_LENGTH = 100

        /**
         * The one normalization of a query: trimmed, every run of inner white space (Unicode ones
         * included) collapsed to one space. Used here and by the search screen, so both agree on
         * when two texts are the same search.
         */
        fun normalize(query: String): String = query.trim().replace(WHITESPACE, SPACE)

        /**
         * [query] cut to [MAX_QUERY_LENGTH] characters, never splitting a surrogate pair (most
         * emoji) at the limit; an emoji of several code points may lose its last ones. Applied by
         * [invoke] to the normalized query, so requests stay bounded.
         */
        fun cap(query: String): String {
            val capped = query.take(MAX_QUERY_LENGTH)
            val splitsEmoji = capped.length < query.length && capped.last().isHighSurrogate()
            return if (splitsEmoji) capped.dropLast(1) else capped
        }
    }

    override suspend fun invoke(params: String): ShowOutcome<List<Show>> {
        // Cut after normalizing; a cut that ends on a space must not send it.
        val query = cap(normalize(params)).trimEnd()
        if (query.length < MIN_QUERY_LENGTH) return Outcome.Success(emptyList())
        return repository.search(query)
    }
}
