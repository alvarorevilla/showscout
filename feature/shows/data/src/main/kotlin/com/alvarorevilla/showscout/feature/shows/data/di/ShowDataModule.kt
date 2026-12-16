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

@Module
@InstallIn(SingletonComponent::class)
internal interface ShowDataModule {

    // Not scoped: stateless, its caches are the app-scoped singletons.
    @Binds
    fun bindRepository(impl: ShowRepositoryImpl): ShowRepository

    @Binds
    fun bindRemoteDataSource(impl: ShowRemoteDataSourceImpl): ShowRemoteDataSource

    companion object {
        // Not scoped: a stateless proxy; Retrofit keeps the parsed methods in the shared instance.
        @Provides
        fun provideTvMazeApi(retrofit: Retrofit): TvMazeApi = retrofit.create()
    }
}
