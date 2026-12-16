package com.alvarorevilla.showscout.feature.shows.domain.model

/** A show's status as TVMaze reports it. See decision "Show status". */
sealed interface ShowStatus {
    data object Running : ShowStatus

    data object Ended : ShowStatus

    /** Between seasons, renewal not decided. */
    data object ToBeDetermined : ShowStatus

    /** Announced, not yet airing. */
    data object InDevelopment : ShowStatus

    /** A status the app does not know, shown as received. */
    data class Other(val raw: String) : ShowStatus
}
