package com.example.drunker.data.remote

import com.example.drunker.data.local.SessionDataStore
import com.example.drunker.data.remote.api.NotificationApi
import com.example.drunker.data.remote.api.PostApi
import com.example.drunker.data.remote.api.SocialApi
import com.example.drunker.data.remote.api.UserApi
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

object ApiClient {

    // Confere a porta exposta pelo gateway no teu Docker (ex.: 8080 ou 80)
    const val BASE_URL = "http://10.0.2.2:8000/"

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun createRetrofit(sessionDataStore: SessionDataStore): Retrofit {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val token = runBlocking { sessionDataStore.getToken() }
                val requestBuilder = chain.request().newBuilder()
                if (!token.isNullOrBlank()) {
                    requestBuilder.addHeader("Authorization", "Bearer $token")
                }
                chain.proceed(requestBuilder.build())
            }
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    fun createUserApi(retrofit: Retrofit): UserApi =
        retrofit.create(UserApi::class.java)

    fun createPostApi(retrofit: Retrofit): PostApi =
        retrofit.create(PostApi::class.java)

    fun createSocialApi(retrofit: Retrofit): SocialApi =
        retrofit.create(SocialApi::class.java)

    fun createNotificationApi(retrofit: Retrofit): NotificationApi =
        retrofit.create(NotificationApi::class.java)
}