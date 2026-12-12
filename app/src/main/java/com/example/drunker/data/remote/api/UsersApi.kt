package com.example.drunker.data.remote.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import com.example.drunker.data.remote.dto.*


interface UsersApi {
    @POST("register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("me")
    suspend fun me(): UserDto

    @PUT("me")
    suspend fun updateMe(@Body body: ProfileUpdateRequest): UserDto

    @GET("users")
    suspend fun search(@Query("q") query: String): List<UserDto>

    @GET("users/{id}")
    suspend fun user(@Path("id") id: Int): UserDto
}
