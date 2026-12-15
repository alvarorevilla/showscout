package com.alvarorevilla.showscout.feature.shows.domain

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome

/** Result of every shows operation: a value or a [DataError]. */
public typealias ShowOutcome<T> = Outcome<T, DataError>
