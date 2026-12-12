package com.example.drunker.data.remote.api

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import com.example.drunker.data.remote.dto.*

interface ContentApi {
    @GET("categories")
    suspend fun categories(): List<String>

    @GET("contents")
    suspend fun list(
        @Query("q") query: String? = null,
        @Query("category") category: String? = null,
        @Query("author_id") authorId: Int? = null,
        @Query("sort") sort: String = "recent",
    ): List<ContentDto>

    @GET("feed")
    suspend fun feed(
        @Query("interests") interests: String,
        @Query("following") following: String,
    ): List<ContentDto>

    @GET("contents/{id}")
    suspend fun content(@Path("id") id: Int): ContentDto

    @POST("contents/{id}/view")
    suspend fun registerView(@Path("id") id: Int): ViewsResponse

    @Multipart
    @POST("contents")
    suspend fun publish(
        @Part("title") title: RequestBody,
        @Part("description") description: RequestBody,
        @Part("category") category: RequestBody,
        @Part("source") source: RequestBody,
        @Part("latitude") latitude: RequestBody?,
        @Part("longitude") longitude: RequestBody?,
        @Part("tilt") tilt: RequestBody?,
        @Part image: MultipartBody.Part,
    ): ContentDto

    @DELETE("contents/{id}")
    suspend fun delete(@Path("id") id: Int): Response<Unit>

    @GET("contents/{id}/comments")
    suspend fun comments(@Path("id") id: Int): List<CommentDto>

    @POST("contents/{id}/comments")
    suspend fun addComment(@Path("id") id: Int, @Body body: CommentRequest): CommentDto

    @PUT("contents/{id}/rating")
    suspend fun rate(@Path("id") id: Int, @Body body: RatingRequest): ContentDto

    @GET("stats/me")
    suspend fun myStats(): StatsDto
}
