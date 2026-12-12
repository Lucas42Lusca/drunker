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

interface SocialApi {
    @POST("follow/{id}")
    suspend fun follow(@Path("id") userId: Int, @Body body: FollowRequest): Response<Unit>

    @DELETE("follow/{id}")
    suspend fun unfollow(@Path("id") userId: Int): Response<Unit>

    @GET("users/{id}/follow-stats")
    suspend fun followStats(@Path("id") userId: Int): FollowStatsDto

    @GET("users/{id}/followers")
    suspend fun followers(@Path("id") userId: Int): List<PersonDto>

    @GET("users/{id}/following")
    suspend fun following(@Path("id") userId: Int): List<PersonDto>

    // ----- mensagens -----
    @POST("messages")
    suspend fun send(@Body body: MessageRequest): MessageDto

    @GET("messages/conversations")
    suspend fun conversations(): List<ConversationDto>

    @GET("messages/with/{id}")
    suspend fun chat(@Path("id") otherId: Int): List<MessageDto>

    // ----- partilhas -----
    @POST("shares")
    suspend fun share(@Body body: ShareRequest): ShareDto

    // ----- listas de favoritos -----
    @GET("lists")
    suspend fun lists(): List<FavoriteListDto>

    @POST("lists")
    suspend fun createList(@Body body: ListRequest): FavoriteListDto

    @DELETE("lists/{id}")
    suspend fun deleteList(@Path("id") listId: Int): Response<Unit>

    @GET("lists/{id}/items")
    suspend fun listItems(@Path("id") listId: Int): List<ListItemDto>

    @POST("lists/{id}/items")
    suspend fun addToList(@Path("id") listId: Int, @Body body: ListItemRequest): Response<Unit>

    @DELETE("lists/{id}/items/{contentId}")
    suspend fun removeFromList(
        @Path("id") listId: Int,
        @Path("contentId") contentId: Int,
    ): Response<Unit>
}

