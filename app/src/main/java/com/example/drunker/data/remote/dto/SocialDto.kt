package com.example.drunker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FollowRequest(val username: String)

@Serializable
data class FollowStatsDto(val followers: Int, val following: Int, val iFollow: Boolean)

@Serializable
data class PersonDto(val id: Int, val username: String)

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