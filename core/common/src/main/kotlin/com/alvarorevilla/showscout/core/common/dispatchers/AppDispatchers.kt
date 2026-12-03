package com.alvarorevilla.showscout.core.common.dispatchers

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Dispatchers used by the app, injected so tests can replace them with a `TestDispatcher`.
 * Production implementation: [DefaultAppDispatchers], bound with Hilt in `:core:architecture:data`.
 */
interface AppDispatchers {
    /** Blocking I/O (network, disk). Used by `BaseDataSource.safeCall`. */
    val io: CoroutineDispatcher

    /** CPU-bound work (large mapping, sorting). */
    val default: CoroutineDispatcher

    /** UI thread. Rarely needed explicitly: `viewModelScope` already runs on main. */
    val main: CoroutineDispatcher
}
