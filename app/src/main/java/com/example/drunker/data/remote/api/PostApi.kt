package com.example.drunker.data.remote.api

import com.example.drunker.data.remote.dto.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.GET
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.*

interface PostApi {
    @GET("posts/tags")
    suspend fun getTags(): List<String>

    @GET("posts/posts")
    suspend fun getPosts(
        @Query("q") query: String = "",
        @Query("tag") tag: String? = null,
        @Query("user_id") userId: Int? = null,
        @Query("sort") sort: String = "recent",
        @Query("limit") limit: Int = 30,
        @Query("offset") offset: Int = 0
    ): List<PostDto>

    @GET("posts/posts/{id}")
    suspend fun getPost(@Path("id") postId: Int): PostDto

    @POST("posts/posts/{id}/view")
    suspend fun registerView(@Path("id") postId: Int)

    @Multipart
    @POST("posts/posts")
    suspend fun createPost(
        @Part("description") description: RequestBody,
        @Part("tag") tag: RequestBody,
        @Part("origin") origin: RequestBody,
        @Part("latitude") latitude: RequestBody?,
        @Part("longitude") longitude: RequestBody?,
        @Part("tilt") tilt: RequestBody?,
        @Part image: MultipartBody.Part
    ): PostDto

    @DELETE("posts/posts/{id}")
    suspend fun deletePost(@Path("id") postId: Int)

    @GET("posts/posts/{id}/comments")
    suspend fun getComments(@Path("id") postId: Int): List<CommentDto>

    @POST("posts/posts/{id}/comments")
    suspend fun addComment(
        @Path("id") postId: Int,
        @Body body: CommentRequestDto
    ): CommentDto

    @PUT("posts/posts/{id}/rating")
    suspend fun ratePost(
        @Path("id") postId: Int,
        @Body body: RatingRequestDto
    ): PostDto
}