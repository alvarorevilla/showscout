package com.alvarorevilla.showscout.core.common.dispatchers

import kotlinx.coroutines.CoroutineDispatcher

/** Injected dispatchers, so tests run on a `TestDispatcher`. */
interface AppDispatchers {
    val io: CoroutineDispatcher

    val default: CoroutineDispatcher
}
