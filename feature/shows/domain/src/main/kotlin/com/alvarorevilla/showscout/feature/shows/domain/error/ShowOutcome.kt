package com.alvarorevilla.showscout.feature.shows.domain.error

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome

/** Result of every shows operation: a value or a [DataError]. */
typealias ShowOutcome<T> = Outcome<T, DataError>
