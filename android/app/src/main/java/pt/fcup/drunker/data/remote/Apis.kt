package pt.fcup.drunker.data.remote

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

/**
 * As rotas de cada serviço, escritas como interfaces Kotlin: o Retrofit gera o código HTTP.
 */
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

interface SocialApi {
    // ----- seguir -----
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

interface NotificationsApi {
    @GET("notifications")
    suspend fun list(@Query("after_id") afterId: Int): List<NotificationDto>

    @GET("notifications/unread-count")
    suspend fun unreadCount(): UnreadCountDto

    @POST("notifications/read-all")
    suspend fun readAll(): Response<Unit>
}
