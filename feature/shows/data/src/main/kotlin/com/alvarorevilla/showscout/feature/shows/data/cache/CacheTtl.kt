package com.alvarorevilla.showscout.feature.shows.data.cache

import kotlin.time.Duration.Companion.minutes

/**
 * How long search results and show details stay valid. The statement asks for 2–5 minutes; the
 * maximum keeps the most cache hits. One value for the three caches (search, detail, index).
 */
internal val CACHE_TTL = 5.minutes
