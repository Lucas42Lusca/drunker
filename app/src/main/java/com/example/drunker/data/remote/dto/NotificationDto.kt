package com.example.drunker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NotificationDto(
    val id: Int,
    val type: String,
    val title: String,
    val body: String,
    @SerialName("content_id") val contentId: Int? = null,
    @SerialName("from_user_id") val fromUserId: Int? = null,
    @SerialName("from_username") val fromUsername: String? = null,
    val read: Boolean,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class UnreadCountDto(
    val unread: Int
)
