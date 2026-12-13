package pt.fcup.drunker.data.remote

import kotlinx.serialization.Serializable

// DTO = "Data Transfer Object": a forma exata do JSON que viaja entre a app e o servidor.
// Os nomes em camelCase (authorId) são convertidos para snake_case (author_id) pelo AppJson.

// ---------- utilizadores ----------
@Serializable
data class UserDto(
    val id: Int,
    val username: String,
    val description: String = "",
    val interests: List<String> = emptyList(),
    val createdAt: String = "",
)

@Serializable
data class AuthResponse(val token: String, val user: UserDto)

@Serializable
data class RegisterRequest(
    val username: String,
    val password: String,
    val description: String,
    val interests: List<String>,
)

@Serializable
data class LoginRequest(val username: String, val password: String)

@Serializable
data class ProfileUpdateRequest(val description: String, val interests: List<String>)

// ---------- conteúdos ----------
@Serializable
data class ContentDto(
    val id: Int,
    val authorId: Int,
    val authorName: String,
    val title: String,
    val description: String,
    val category: String,
    val source: String,
    val imagePath: String,
    val thumbPath: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val tilt: Double? = null,
    val views: Int,
    val createdAt: String,
    val avgRating: Double,
    val ratingCount: Int,
    val commentCount: Int,
    val myRating: Int? = null,
)

@Serializable
data class CommentDto(
    val id: Int,
    val contentId: Int,
    val authorId: Int,
    val authorName: String,
    val text: String,
    val createdAt: String,
)

@Serializable
data class CommentRequest(val text: String)

@Serializable
data class RatingRequest(val stars: Int)

@Serializable
data class ViewsResponse(val views: Int)

// ---------- estatísticas (dashboard) ----------
@Serializable
data class ContentStatDto(
    val id: Int,
    val title: String,
    val thumbPath: String,
    val views: Int,
    val commentCount: Int,
    val ratingCount: Int,
    val avgRating: Double,
    val createdAt: String,
)

@Serializable
data class StatsDto(
    val totalContents: Int,
    val totalViews: Int,
    val totalComments: Int,
    val totalRatings: Int,
    val avgRating: Double,
    val histogram: List<Int>,              // histogram[0] = nº de 1 estrela ... histogram[4] = 5 estrelas
    val byCategory: Map<String, Int>,
    val contents: List<ContentStatDto>,
)

// ---------- social: seguir ----------
@Serializable
data class FollowRequest(val username: String)

@Serializable
data class FollowStatsDto(val followers: Int, val following: Int, val iFollow: Boolean)

@Serializable
data class PersonDto(val id: Int, val username: String)

// ---------- social: mensagens ----------
@Serializable
data class MessageRequest(val toId: Int, val toName: String, val text: String)

@Serializable
data class MessageDto(
    val id: Int,
    val fromId: Int,
    val fromName: String,
    val toId: Int,
    val toName: String,
    val text: String,
    val read: Boolean,
    val createdAt: String,
)

@Serializable
data class ConversationDto(
    val otherId: Int,
    val otherName: String,
    val lastText: String,
    val lastAt: String,
    val unread: Int,
)

// ---------- social: partilhas ----------
@Serializable
data class ShareRequest(
    val contentId: Int,
    val contentTitle: String,
    val toId: Int,
    val toName: String,
    val note: String,
)

@Serializable
data class ShareDto(
    val id: Int,
    val contentId: Int,
    val contentTitle: String,
    val fromId: Int,
    val fromName: String,
    val toId: Int,
    val toName: String,
    val note: String,
    val createdAt: String,
)

// ---------- social: listas de favoritos ----------
@Serializable
data class ListRequest(val name: String)

@Serializable
data class FavoriteListDto(val id: Int, val name: String, val itemCount: Int, val createdAt: String)

@Serializable
data class ListItemRequest(val contentId: Int, val contentTitle: String, val contentThumb: String)

@Serializable
data class ListItemDto(
    val contentId: Int,
    val contentTitle: String,
    val contentThumb: String,
    val addedAt: String,
)

// ---------- notificações ----------
@Serializable
data class NotificationDto(
    val id: Int,
    val type: String,                      // FOLLOW, COMMENT, RATING, MESSAGE, SHARE, NEW_CONTENT
    val title: String,
    val body: String,
    val contentId: Int? = null,
    val fromUserId: Int? = null,
    val fromUsername: String? = null,
    val read: Boolean,
    val createdAt: String,
)

@Serializable
data class UnreadCountDto(val unread: Int)
