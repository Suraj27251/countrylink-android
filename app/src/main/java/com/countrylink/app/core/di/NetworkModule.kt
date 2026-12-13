package com.countrylink.app.core.di

import com.countrylink.app.BuildConfig
import com.countrylink.app.core.config.EnvironmentConfig
import com.countrylink.app.core.network.AuthInterceptor
import com.countrylink.app.core.network.CountryLinkApi
import com.countrylink.app.core.network.TokenRefreshApi
import com.countrylink.app.core.network.TokenRefreshInterceptor
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideTokenRefreshApi(config: EnvironmentConfig, json: Json): TokenRefreshApi = Retrofit.Builder()
        .baseUrl(config.baseUrl)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(TokenRefreshApi::class.java)

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        tokenRefreshInterceptor: TokenRefreshInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(tokenRefreshInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply {
            // Never BODY-log authenticated traffic: it would leak bearer tokens.
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        })
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(config: EnvironmentConfig, json: Json, okHttpClient: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(config.baseUrl)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideCountryLinkApi(retrofit: Retrofit): CountryLinkApi = retrofit.create(CountryLinkApi::class.java)
}
