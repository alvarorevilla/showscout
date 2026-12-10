package com.alvarorevilla.showscout.core.network.di

import com.alvarorevilla.showscout.core.network.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

private const val JSON_MEDIA_TYPE = "application/json"

/**
 * The single HTTP stack of the app. One `OkHttpClient` (one connection pool, shared later by
 * Coil), one `Json` and one `Retrofit`; feature data modules only create their services from it.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {

    /** Unknown fields are ignored: the public API returns far more than the app reads. */
    @Provides
    @Singleton
    fun provideJson(): Json = Json { ignoreUnknownKeys = true }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = buildOkHttpClient(isDebug = BuildConfig.DEBUG)

    @Provides
    @Singleton
    fun provideRetrofit(@BaseUrl baseUrl: String, client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory(JSON_MEDIA_TYPE.toMediaType()))
            .build()
}

/**
 * OkHttp's default timeouts: no app-specific value to maintain. In debug builds a `BASIC` logging
 * interceptor records method, URL, status and duration; release builds log nothing.
 */
internal fun buildOkHttpClient(isDebug: Boolean): OkHttpClient = OkHttpClient.Builder()
    .apply {
        if (isDebug) {
            addInterceptor(
                HttpLoggingInterceptor().apply {
                    level =
                        HttpLoggingInterceptor.Level.BASIC
                }
            )
        }
    }
    .build()
