package com.example.drunker.data.remote.api

import com.example.drunker.data.remote.dto.*
import retrofit2.http.GET
import retrofit2.http.Query
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.*

interface NotificationApi {
    @GET("notifications/notifications")
    suspend fun getNotifications(@Query("after_id") afterId: Int = 0): List<NotificationDto>

    @GET("notifications/notifications/unread-count")
    suspend fun getUnreadCount(): UnreadCountDto

    @POST("notifications/notifications/read-all")
    suspend fun markAllAsRead()
}