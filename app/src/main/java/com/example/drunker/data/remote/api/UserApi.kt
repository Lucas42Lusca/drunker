package com.example.drunker.data.remote.api



import com.example.drunker.data.remote.dto.*
import retrofit2.http.GET
import retrofit2.http.Query
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.*

interface UserApi {
    @POST("users/login")
    suspend fun login(@Body body: LoginRequestDto): LoginResponseDto

    @POST("users/register")
    suspend fun register(@Body body: RegisterRequestDto): LoginResponseDto

    @GET("users/users")
    suspend fun searchUsers(@Query("q") query: String = ""): List<UserDto>

    @GET("users/users/{id}")
    suspend fun getUser(@Path("id") userId: Int): UserDto

    @PUT("users/users/{id}/profile")
    suspend fun updateProfile(
        @Path("id") userId: Int,
        @Body body: UpdateProfileRequestDto
    ): UserDto
}