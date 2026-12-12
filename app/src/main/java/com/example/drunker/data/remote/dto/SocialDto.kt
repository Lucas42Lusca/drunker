package com.example.drunker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FollowRequestDto(
    val username: String
)

@Serializable
data class FollowStatsDto(
    val followers: Int,
    val following: Int,
    @SerialName("i_follow") val iFollow: Boolean
)

@Serializable
data class PersonDto(
    val id: Int,
    val username: String
)

@Serializable
data class MessageRequestDto(
    @SerialName("to_id") val toId: Int,
    @SerialName("to_name") val toName: String,
    val text: String
)

@Serializable
data class MessageDto(
    val id: Int,
    @SerialName("from_id") val fromId: Int,
    @SerialName("from_name") val fromName: String,
    @SerialName("to_id") val toId: Int,
    @SerialName("to_name") val toName: String,
    val text: String,
    val read: Boolean,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ConversationDto(
    @SerialName("other_id") val otherId: Int,
    @SerialName("other_name") val otherName: String,
    @SerialName("last_text") val lastText: String,
    @SerialName("last_at") val lastAt: String,
    val unread: Int
)

@Serializable
data class ShareRequestDto(
    @SerialName("content_id") val contentId: Int,
    @SerialName("content_title") val contentTitle: String,
    @SerialName("to_id") val toId: Int,
    @SerialName("to_name") val toName: String,
    val note: String = ""
)

@Serializable
data class ShareDto(
    val id: Int,
    @SerialName("content_id") val contentId: Int,
    @SerialName("content_title") val contentTitle: String,
    @SerialName("from_id") val fromId: Int,
    @SerialName("from_name") val fromName: String,
    @SerialName("to_id") val toId: Int,
    @SerialName("to_name") val toName: String,
    val note: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ListRequestDto(
    val name: String
)

@Serializable
data class InterestListDto(
    val id: Int,
    val name: String,
    @SerialName("item_count") val itemCount: Int,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ListItemRequestDto(
    @SerialName("content_id") val contentId: Int,
    @SerialName("content_title") val contentTitle: String,
    @SerialName("content_thumb") val contentThumb: String
)

@Serializable
data class ListItemDto(
    @SerialName("content_id") val contentId: Int,
    @SerialName("content_title") val contentTitle: String,
    @SerialName("content_thumb") val contentThumb: String,
    @SerialName("added_at") val addedAt: String
)
