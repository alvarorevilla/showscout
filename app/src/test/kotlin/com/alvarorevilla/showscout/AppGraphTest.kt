package com.alvarorevilla.showscout

import com.alvarorevilla.showscout.core.common.log.Logger
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import com.alvarorevilla.showscout.log.loggerFor
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import kotlin.test.assertEquals
import kotlin.test.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The real Hilt graph of the app (every production module, only the base URL replaced by
 * [TestBaseUrlModule]) provides the repository the screens inject and the Logger of its build type.
 * Dagger only validates requested bindings, so a missing or wrong one would otherwise surface only
 * at runtime.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class AppGraphTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var repository: ShowRepository

    @Inject
    lateinit var logger: Logger

    @Inject
    lateinit var networkMonitor: NetworkMonitor

    @Inject
    lateinit var otherNetworkMonitor: NetworkMonitor

    @Before
    fun setUp() = hiltRule.inject()

    @Test
    fun `GIVEN the app graph WHEN injecting the repository THEN it resolves to the data layer's`() {
        // Then: the binding from :feature:shows:data is in the graph. Screens share its caches
        // because the caches are @Singleton (Konsist: NamingRulesTest); the stateless repository is
        // not scoped.
        assertEquals(REPOSITORY_IMPL, repository::class.simpleName)
    }

    @Test
    fun `GIVEN the app graph WHEN injecting the Logger THEN it resolves to the build type's`() {
        // Then: the choice itself is tested in LoggerModuleTest
        assertEquals(loggerFor(BuildConfig.DEBUG)::class, logger::class)
    }

    @Test
    fun `GIVEN the app graph WHEN two screens inject the NetworkMonitor THEN the same one`() {
        // Then: one monitor, so one shared system callback for every screen
        assertSame(networkMonitor, otherNetworkMonitor)
    }
}

private const val REPOSITORY_IMPL = "ShowRepositoryImpl"
