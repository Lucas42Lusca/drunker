package com.example.drunker.data.remote

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import  com.example.drunker.data.SessionManager
import  com.example.drunker.data.remote.dto.*
import  com.example.drunker.data.remote.api.*
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

object ApiConfig {
    // Emulador: 10.0.2.2 é o "localhost" do computador onde corre o Docker.
    // Telemóvel real (mesmo Wi-Fi): troca pelo IP do computador, ex. "http://192.168.1.20:8080/api/".
    const val BASE_URL = "http://10.0.2.2:8080/api/"

    /** O servidor devolve caminhos como "media/abc.jpg"; aqui viram um endereço completo. */
    fun mediaUrl(path: String): String = BASE_URL + "content/" + path
    fun mediaUrl(path: String): String = BASE_URL + "content/" + path
}

@OptIn(ExperimentalSerializationApi::class)
val AppJson = Json {
    ignoreUnknownKeys = true                         // campos novos no servidor não partem a app
    namingStrategy = JsonNamingStrategy.SnakeCase    // authorId  <->  author_id
}

class ApiClient(session: SessionManager) {

    private val okHttp = OkHttpClient.Builder()
        // Interceptor: antes de CADA pedido, junta o token de sessão (se existir).
        .addInterceptor { chain ->
            val token = session.currentToken()
            val request = if (token == null) {
                chain.request()
            } else {
                chain.request().newBuilder().header("Authorization", "Bearer $token").build()
            }
            chain.proceed(request)
        }
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun retrofitFor(service: String): Retrofit = Retrofit.Builder()
        .baseUrl(ApiConfig.BASE_URL + service + "/")
        .client(okHttp)
        .addConverterFactory(AppJson.asConverterFactory("application/json".toMediaType()))
        .build()

    val users: UsersApi = retrofitFor("users").create(UsersApi::class.java)
    val content: ContentApi = retrofitFor("content").create(ContentApi::class.java)
    val social: SocialApi = retrofitFor("social").create(SocialApi::class.java)
    val notifications: NotificationsApi =
        retrofitFor("notifications").create(NotificationsApi::class.java)
}
