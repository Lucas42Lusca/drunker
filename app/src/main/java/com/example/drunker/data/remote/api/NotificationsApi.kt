package com.example.drunker.data.remote.api

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import com.example.drunker.data.remote.dto.*

interface NotificationsApi {
    @GET("notifications")
    suspend fun list(@Query("after_id") afterId: Int): List<NotificationDto>

    @GET("notifications/unread-count")
    suspend fun unreadCount(): UnreadCountDto

    @POST("notifications/read-all")
    suspend fun readAll(): Response<Unit>
}
