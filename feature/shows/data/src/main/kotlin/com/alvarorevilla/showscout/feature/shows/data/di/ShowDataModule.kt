package com.alvarorevilla.showscout.feature.shows.data.di

import com.alvarorevilla.showscout.feature.shows.data.remote.ShowRemoteDataSource
import com.alvarorevilla.showscout.feature.shows.data.remote.ShowRemoteDataSourceImpl
import com.alvarorevilla.showscout.feature.shows.data.remote.TvMazeApi
import com.alvarorevilla.showscout.feature.shows.data.repository.ShowRepositoryImpl
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.create

/**
 * Bindings of the shows data layer. Implementations stay `internal`; `:app` only includes this
 * module.
 */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ShowDataModule {

    /**
     * Stateless (its caches are the app-scoped singletons), so not scoped: decision "DI scoping".
     */
    @Binds
    abstract fun bindRepository(impl: ShowRepositoryImpl): ShowRepository

    @Binds
    abstract fun bindRemoteDataSource(impl: ShowRemoteDataSourceImpl): ShowRemoteDataSource

    companion object {
        /**
         * Reuses the shared Retrofit (single OkHttp client and Json) from `:core:network`. Not
         * scoped (decision "DI scoping"): the service is a stateless proxy, and Retrofit keeps the
         * parsed methods in the shared instance.
         */
        @Provides
        fun provideTvMazeApi(retrofit: Retrofit): TvMazeApi = retrofit.create()
    }
}
