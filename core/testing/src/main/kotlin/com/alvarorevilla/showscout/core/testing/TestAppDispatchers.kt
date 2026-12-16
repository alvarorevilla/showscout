package com.alvarorevilla.showscout.core.testing

import com.alvarorevilla.showscout.core.common.dispatchers.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.TestDispatcher

/** Every dispatcher is [testDispatcher], so work moved to `io` or `default` is in virtual time. */
class TestAppDispatchers(testDispatcher: TestDispatcher) : AppDispatchers {
    override val io: CoroutineDispatcher = testDispatcher
    override val default: CoroutineDispatcher = testDispatcher
}
