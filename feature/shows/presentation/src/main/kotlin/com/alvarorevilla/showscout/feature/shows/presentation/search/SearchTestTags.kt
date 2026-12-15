package com.alvarorevilla.showscout.feature.shows.presentation.search

/**
 * Stable identifiers for the nodes tests find, independent of the copy: only nodes a test reads get
 * one. Public: the JVM UI tests of this module and the E2E tests in `:app` read both. *Rejected:*
 * finding nodes by their text (a copy change would break the tests).
 */
public object SearchTestTags {
    public const val FIELD: String = "search_field"
    public const val HIGHLY_RATED_HEADING: String = "search_highly_rated_heading"
}
