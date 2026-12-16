package com.alvarorevilla.showscout.core.network.di

import com.alvarorevilla.showscout.core.network.BuildConfig
import com.alvarorevilla.showscout.core.network.json.NetworkJson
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

/** The app's one HTTP stack; Coil shares the `OkHttpClient`, so there is one connection pool. */
@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {

    @Provides
    fun provideJson(): Json = NetworkJson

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

/** OkHttp's default timeouts; `BASIC` logging in debug only. See decision "HTTP logging". */
internal fun buildOkHttpClient(isDebug: Boolean): OkHttpClient = OkHttpClient.Builder()
    .apply {
        if (isDebug) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            addInterceptor(logging)
        }
    }
    .build()
