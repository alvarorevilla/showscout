package com.alvarorevilla.showscout.e2e

import androidx.test.platform.app.InstrumentationRegistry
import mockwebserver3.MockWebServer
import org.junit.rules.ExternalResource

/**
 * A fresh MockWebServer per test, started before the activity triggers injection (rule order)
 * and closed afterwards, so responses and recorded requests never leak between tests.
 */
class MockWebServerRule : ExternalResource() {
    val server = MockWebServer()

    override fun before() {
        server.start()
        current = this
    }

    override fun after() {
        server.close()
        // Fails fast if a later test ever reads it before its own server starts.
        current = null
    }

    companion object {
        /** Read by [TestBaseUrlModule] when Hilt builds the graph for the running test. */
        var current: MockWebServerRule? = null
            private set
    }
}

/** Reads a real TVMaze response stored in `src/androidTest/assets`. */
internal fun fixture(name: String): String =
    InstrumentationRegistry.getInstrumentation().context.assets.open(name).bufferedReader().use {
        it.readText()
    }
