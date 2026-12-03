package com.alvarorevilla.showscout.core.testing

import com.alvarorevilla.showscout.core.common.dispatchers.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.TestDispatcher

/**
 * [AppDispatchers] for tests: every dispatcher is [testDispatcher], so work moved to `io` (e.g. by
 * `BaseDataSource.safeCall`) runs on the test scheduler and virtual time controls it.
 */
class TestAppDispatchers(testDispatcher: TestDispatcher) : AppDispatchers {
    override val io: CoroutineDispatcher = testDispatcher
    override val default: CoroutineDispatcher = testDispatcher
    override val main: CoroutineDispatcher = testDispatcher
}
