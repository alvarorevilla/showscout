package com.alvarorevilla.showscout.core.common.dispatchers

import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * The production [AppDispatchers]. With `ObserveEffects` (UI, main thread), the only production
 * code allowed to reference `Dispatchers.*` directly.
 */
public class DefaultAppDispatchers @Inject constructor() : AppDispatchers {
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
}
