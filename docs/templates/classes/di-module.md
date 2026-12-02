# DI module (Hilt)

- **Module:** `:feature:shows:data` · pkg `data.di`
- `@Binds` interface→impl; `@Provides` for things without an `@Inject` constructor. No logic inside providers.

```kotlin
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ShowDataModule {
    @Binds @Singleton
    abstract fun bindRepository(impl: ShowRepositoryImpl): ShowRepository

    @Binds
    abstract fun bindRemoteDataSource(impl: ShowRemoteDataSourceImpl): ShowRemoteDataSource

    companion object {
        @Provides @Singleton
        fun provideCache(): InMemoryShowCache = InMemoryShowCache()

        @Provides @Singleton
        fun provideApi(retrofit: Retrofit): TvMazeApi = retrofit.create(TvMazeApi::class.java)
    }
}
```
