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
 * One scope per process, never canceled; a `SupervisorJob`, so a failing child never cancels the
 * others. See decision "Shared network monitor".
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
