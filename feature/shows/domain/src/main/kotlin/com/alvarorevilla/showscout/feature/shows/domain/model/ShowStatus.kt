package com.alvarorevilla.showscout.feature.shows.domain.model

/**
 * Where a show is in its life, as TVMaze reports it. Typed so the rules that depend on it ("Since
 * 2022" only while running) are decided here, and presentation maps each case to its text instead
 * of comparing TVMaze's spellings. *Rejected:* a plain `String`, which spread the spelling
 * `"Running"` into the UI; an enum without [Other], which would hide a status TVMaze adds later.
 */
public sealed interface ShowStatus {
    /** Still airing new episodes. */
    public data object Running : ShowStatus

    public data object Ended : ShowStatus

    /** Between seasons, renewal not decided. */
    public data object ToBeDetermined : ShowStatus

    /** Announced, not yet airing. */
    public data object InDevelopment : ShowStatus

    /** A status the app does not know; shown as received, never hidden. */
    public data class Other(val raw: String) : ShowStatus
}
