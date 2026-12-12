package com.example.drunker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NotificationDto(
    val id: Int,
    val type: String,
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
