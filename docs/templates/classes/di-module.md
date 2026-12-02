# Class — DI module

Each module provides its own bindings; no logic inside providers.

```kotlin
// :feature:shows:data · data.di
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ShowDataModule {
    @Binds @Singleton abstract fun bindRepository(impl: ShowRepositoryImpl): ShowRepository
    @Binds abstract fun bindRemote(impl: ShowRemoteDataSourceImpl): ShowRemoteDataSource

    companion object {
        @Provides @Singleton
        fun provideApi(retrofit: Retrofit): TvMazeApi = retrofit.create(TvMazeApi::class.java)
    }
}

// :core:architecture:data · core bindings
@Module
@InstallIn(SingletonComponent::class)
object CoreDataModule {
    @Provides @Singleton fun provideDispatchers(): AppDispatchers = DefaultAppDispatchers()
    @Provides @Singleton fun provideTimeSource(): TimeSource.WithComparableMarks = TimeSource.Monotonic
}

// :core:network · base URL is its own binding so E2E tests can replace it
@Module
@InstallIn(SingletonComponent::class)
object BaseUrlModule {
    @Provides @BaseUrl fun provideBaseUrl(): String = "https://api.tvmaze.com/"
}
```
