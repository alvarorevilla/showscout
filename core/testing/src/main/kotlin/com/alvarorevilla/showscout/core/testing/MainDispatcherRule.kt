package com.alvarorevilla.showscout.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Replaces `Dispatchers.Main` (used by `viewModelScope`) with [testDispatcher] for each test.
 *
 * A `StandardTestDispatcher` runs nothing until the test advances virtual time, so debounce,
 * delays and cancellation are deterministic. Pass the same dispatcher to `runTest` to share its
 * scheduler.
 *
 * `setMain`/`resetMain` are still marked experimental in kotlinx-coroutines-test, but they are the
 * official way to replace `Dispatchers.Main` in tests (the Android testing guide uses them).
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class MainDispatcherRule(
    public val testDispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description): Unit = Dispatchers.setMain(testDispatcher)

    override fun finished(description: Description): Unit = Dispatchers.resetMain()
}
