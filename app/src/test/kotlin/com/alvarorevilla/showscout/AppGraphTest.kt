package com.alvarorevilla.showscout

import com.alvarorevilla.showscout.core.common.log.Logger
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import com.alvarorevilla.showscout.log.LogcatLogger
import com.alvarorevilla.showscout.log.NoOpLogger
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import javax.inject.Inject
import kotlin.test.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The real Hilt graph of the app (every production module) provides the repository the screens
 * inject and the Logger its build type chooses (Logcat in debug, nothing in release). Dagger only
 * validates requested bindings, so a missing or wrong one would otherwise surface only at runtime.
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
    fun `GIVEN the build type WHEN injecting the Logger THEN Logcat in debug, none in release`() {
        // Given
        val expected = if (BuildConfig.DEBUG) LogcatLogger::class else NoOpLogger::class

        // Then
        assertEquals(expected, logger::class)
    }
}

private const val REPOSITORY_IMPL = "ShowRepositoryImpl"
