package com.alvarorevilla.showscout.core.common.dispatchers

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Dispatchers used by the app, injected so tests can replace them with a `TestDispatcher`.
 * Production implementation: [DefaultAppDispatchers], bound with Hilt in `:core:architecture:data`.
 */
public interface AppDispatchers {
    /** Blocking I/O (network, disk). Used by `BaseDataSource.safeCall`. */
    public val io: CoroutineDispatcher

    /** CPU work and app-wide coroutines (the shared network monitor's upstream). */
    public val default: CoroutineDispatcher
}
