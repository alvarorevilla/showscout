package com.alvarorevilla.showscout.e2e

import androidx.test.platform.app.InstrumentationRegistry
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.rules.ExternalResource

/** The start screen's request: the index page, sent as soon as the activity starts. */
internal const val INDEX_TARGET = "/shows?page=0"
private const val NOT_FOUND_CODE = 404

/**
 * A fresh MockWebServer per test, started before the activity triggers injection (rule order)
 * and closed afterwards, so responses and recorded requests never leak between tests.
 *
 * One recording dispatcher is installed before the server starts, so the start screen's request,
 * sent as the activity launches and before the test body runs, is always answered ([startScreen])
 * and recorded. Every other request goes to [answer], which each test sets before it acts.
 * *Rejected:* each test installing its own dispatcher in its body: the start screen's request could
 * arrive first and wait in the default queue, so it could be missed or recorded late.
 */
class MockWebServerRule(private val startScreen: () -> MockResponse) : ExternalResource() {
    val server = MockWebServer()

    /** Answers every request but the start screen's; a 404 until the test sets it. */
    @Volatile
    var answer: (target: String) -> MockResponse = {
        MockResponse.Builder().code(NOT_FOUND_CODE).build()
    }

    private val targets = mutableListOf<String>()

    /** Every request target the server received, in order. */
    val requests: List<String>
        get() = synchronized(targets) { targets.toList() }

    override fun before() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val target = request.target
                synchronized(targets) { targets += target }
                return if (target == INDEX_TARGET) startScreen() else answer(target)
            }
        }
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
