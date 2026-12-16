package com.alvarorevilla.showscout.coroutines

import com.alvarorevilla.showscout.core.common.coroutines.ApplicationScope
import com.alvarorevilla.showscout.core.common.dispatchers.AppDispatchers
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

/**
 * The [ApplicationScope] scope, one per process. A `SupervisorJob`, so one failing child never
 * cancels the others; never cancelled, since the process ends with it. *Rejected:* `GlobalScope`,
 * which cannot be replaced in tests and hides that the work is app-wide.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object ApplicationScopeModule {
    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(dispatchers: AppDispatchers): CoroutineScope =
        CoroutineScope(SupervisorJob() + dispatchers.default)
}
