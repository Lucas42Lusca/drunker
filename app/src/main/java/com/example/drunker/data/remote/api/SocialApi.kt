package com.example.drunker.data.remote.api


import com.example.drunker.data.remote.dto.*
import retrofit2.http.GET
import retrofit2.http.Query
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.*

interface SocialApi {
    // Seguir
    @POST("social/follow/{user_id}")
    suspend fun follow(@Path("user_id") userId: Int, @Body body: FollowRequestDto)

    @DELETE("social/follow/{user_id}")
    suspend fun unfollow(@Path("user_id") userId: Int)

    @GET("social/users/{user_id}/follow-stats")
    suspend fun getFollowStats(@Path("user_id") userId: Int): FollowStatsDto

    @GET("social/users/{user_id}/followers")
    suspend fun getFollowers(@Path("user_id") userId: Int): List<PersonDto>

    @GET("social/users/{user_id}/following")
    suspend fun getFollowing(@Path("user_id") userId: Int): List<PersonDto>

    // Mensagens
    @POST("social/messages")
    suspend fun sendMessage(@Body body: MessageRequestDto): MessageDto

    @GET("social/messages/conversations")
    suspend fun getConversations(): List<ConversationDto>

    @GET("social/messages/with/{other_id}")
    suspend fun getChatWith(@Path("other_id") otherId: Int): List<MessageDto>

    // Partilha
    @POST("social/shares")
    suspend fun shareContent(@Body body: ShareRequestDto): ShareDto

    @GET("social/shares/received")
    suspend fun getReceivedShares(): List<ShareDto>

    // Listas de interesse
    @GET("social/lists")
    suspend fun getMyLists(): List<InterestListDto>

    @POST("social/lists")
    suspend fun createList(@Body body: ListRequestDto): InterestListDto

    @DELETE("social/lists/{list_id}")
    suspend fun deleteList(@Path("list_id") listId: Int)

    @GET("social/lists/{list_id}/items")
    suspend fun getListItems(@Path("list_id") listId: Int): List<ListItemDto>

    @POST("social/lists/{list_id}/items")
    suspend fun addToList(@Path("list_id") listId: Int, @Body body: ListItemRequestDto)

    @DELETE("social/lists/{list_id}/items/{content_id}")
    suspend fun removeFromList(
        @Path("list_id") listId: Int,
        @Path("content_id") contentId: Int
    )
}