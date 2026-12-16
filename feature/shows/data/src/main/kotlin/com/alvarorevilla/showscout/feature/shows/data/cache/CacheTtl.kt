package com.alvarorevilla.showscout.feature.shows.data.cache

import kotlin.time.Duration.Companion.minutes

/**
 * How long search results, show details and the index page stay valid: one value for the three
 * caches. Five minutes keeps the most cache hits while a show's data rarely changes in that time.
 * *Rejected:* a shorter TTL (more requests for the same data); a TTL per cache (three values to
 * keep apart with no difference in how fast the data changes).
 */
internal val cacheTtl = 5.minutes
