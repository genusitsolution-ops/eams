package com.mark2day.eams.di

import com.google.gson.Gson
import com.mark2day.eams.BuildConfig
import com.mark2day.eams.core.constants.ApiConstants
import com.mark2day.eams.core.network.ApiService
import com.mark2day.eams.core.network.AuthInterceptor
import com.mark2day.eams.core.network.RetrofitClient
import com.mark2day.eams.core.network.TokenAuthenticator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides @Singleton
    fun provideOkHttp(
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator
    ): OkHttpClient {
        // Release builds must talk to the API over HTTPS only (network_security_config also
        // forbids cleartext). Fail fast rather than ship a misconfigured base URL.
        check(BuildConfig.DEBUG || ApiConstants.BASE_URL.startsWith("https://")) {
            "Release builds require an https:// eamsApiBaseUrl"
        }
        val builder = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            // Selfie uploads and face comparison can take several seconds on slow networks.
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)

        if (BuildConfig.DEBUG) {
            // BASIC logs method, URL, status and timing only: no bodies (OTPs, tokens, selfies)
            // and no headers, so nothing secret reaches logcat even in debug builds.
            builder.addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
        }
        return builder.build()
    }

    @Provides @Singleton
    fun provideGson(): Gson = Gson()

    @Provides @Singleton
    fun provideRetrofit(client: OkHttpClient, gson: Gson): Retrofit =
        RetrofitClient.create(ApiConstants.BASE_URL, client, gson)

    @Provides @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService = retrofit.create(ApiService::class.java)
}
