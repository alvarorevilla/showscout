package com.alvarorevilla.showscout.feature.shows.domain.model

import kotlin.test.assertEquals
import kotlin.test.assertIs
import org.junit.Test

/** The one place a typed text becomes a search: normalized, capped, and long enough. */
class SearchQueryTest {

    @Test
    fun `GIVEN an empty text WHEN parsed THEN Blank`() {
        // When
        val parsed = SearchQuery.parse(CLEARED_FIELD)

        // Then
        assertEquals(SearchQuery.Parsed.Blank, parsed)
    }

    @Test
    fun `GIVEN only spaces WHEN parsed THEN Blank`() {
        // When
        val parsed = SearchQuery.parse(BLANK_TEXT)

        // Then
        assertEquals(SearchQuery.Parsed.Blank, parsed)
    }

    @Test
    fun `GIVEN one character between spaces WHEN parsed THEN TooShort`() {
        // When
        val parsed = SearchQuery.parse(ONE_CHARACTER_TEXT)

        // Then
        assertEquals(SearchQuery.Parsed.TooShort, parsed)
    }

    @Test
    fun `GIVEN a padded two-character text WHEN parsed THEN Valid, normalized`() {
        // When
        val query = validQuery(PADDED_TWO_CHARACTER_TEXT)

        // Then
        assertEquals(TWO_CHARACTER_TEXT, query.value)
    }

    @Test
    fun `GIVEN repeated inner spaces WHEN parsed THEN one space, normalized`() {
        // When
        val query = validQuery(SPACED_TEXT)

        // Then: one normalization, so "the  office" and "the office" share a cache entry
        assertEquals(NORMALIZED_TEXT, query.value)
    }

    @Test
    fun `GIVEN Unicode spaces between words WHEN parsed THEN one ASCII space`() {
        // When: a no-break space and an ideographic space, as pasted text can carry
        val query = validQuery(UNICODE_SPACED_TEXT)

        // Then: the same search as typed with plain spaces
        assertEquals(NORMALIZED_TEXT, query.value)
    }

    @Test
    fun `GIVEN two texts that differ only in spaces WHEN parsed THEN equal queries`() {
        // When
        val queries = listOf(SPACED_TEXT, NORMALIZED_TEXT).map(::validQuery)

        // Then
        assertEquals(queries.first(), queries.last())
    }

    @Test
    fun `GIVEN 101 characters WHEN parsed THEN the first 100, the search limit`() {
        // When
        val query = validQuery(LETTER.repeat(EXPECTED_MAX + 1))

        // Then
        assertEquals(LETTER.repeat(EXPECTED_MAX), query.value)
    }

    @Test
    fun `GIVEN a long text cut on a space WHEN parsed THEN no trailing space`() {
        // When: the 100th character after normalizing is a space
        val query = validQuery(LETTER.repeat(CUT_AT_SPACE) + SPACE_THEN_MORE)

        // Then
        assertEquals(LETTER.repeat(CUT_AT_SPACE), query.value)
    }

    @Test
    fun `GIVEN padding that pushes a text over the limit WHEN parsed THEN normalized first`() {
        // When: 100 letters after leading spaces; the spaces must not take room from them
        val query = validQuery(BLANK_TEXT + LETTER.repeat(EXPECTED_MAX))

        // Then
        assertEquals(LETTER.repeat(EXPECTED_MAX), query.value)
    }

    @Test
    fun `GIVEN an emoji across the limit WHEN parsed THEN dropped whole, never cut in half`() {
        // Given: 99 letters + an emoji of two chars = 101 chars
        val text = LETTER.repeat(EXPECTED_MAX - 1) + EMOJI

        // When
        val query = validQuery(text)

        // Then
        assertEquals(LETTER.repeat(EXPECTED_MAX - 1), query.value)
    }

    @Test
    fun `GIVEN a text within the limit WHEN parsed THEN unchanged`() {
        // When
        val query = validQuery(TEXT)

        // Then
        assertEquals(TEXT, query.value)
    }

    @Test
    fun `GIVEN a padded text WHEN normalized THEN trimmed, inner spaces collapsed, not capped`() {
        // When
        val normalized = SearchQuery.normalize(SPACED_TEXT)

        // Then
        assertEquals(NORMALIZED_TEXT, normalized)
    }

    @Test
    fun `GIVEN the search limits WHEN read THEN 2 to 100 characters`() {
        // Then: pinned here, so changing them is a visible change of behavior
        assertEquals(
            listOf(EXPECTED_MIN, EXPECTED_MAX),
            listOf(SearchQuery.MIN_LENGTH, SearchQuery.MAX_LENGTH)
        )
    }

    private fun validQuery(text: String): SearchQuery =
        assertIs<SearchQuery.Parsed.Valid>(SearchQuery.parse(text)).query

    private companion object {
        const val CUT_AT_SPACE = 99
        const val SPACE_THEN_MORE = " more"
        const val SPACED_TEXT = "  the   office "
        const val NORMALIZED_TEXT = "the office"
        const val UNICODE_SPACED_TEXT = "the 　office"
        const val EXPECTED_MIN = 2
        const val EXPECTED_MAX = 100
        const val LETTER = "a"
        const val EMOJI = "😀"
        const val TEXT = "from"
        const val CLEARED_FIELD = ""
        const val BLANK_TEXT = "   "
        const val ONE_CHARACTER_TEXT = " f "
        const val TWO_CHARACTER_TEXT = "fr"
        const val PADDED_TWO_CHARACTER_TEXT = " fr "
    }
}
