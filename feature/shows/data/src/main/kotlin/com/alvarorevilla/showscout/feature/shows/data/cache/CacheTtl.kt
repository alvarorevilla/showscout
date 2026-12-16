package com.alvarorevilla.showscout.feature.shows.data.cache

import kotlin.time.Duration.Companion.minutes

/** One TTL for the three caches. See decision "Cache". */
internal val cacheTtl = 5.minutes
