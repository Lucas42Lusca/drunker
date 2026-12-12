package com.example.drunker.data.repository

import com.example.drunker.data.remote.api.NotificationApi
import com.example.drunker.data.remote.dto.NotificationDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NotificationRepository(
    private val notificationApi: NotificationApi
) {

    suspend fun getNotifications(afterId: Int = 0): Result<List<NotificationDto>> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(notificationApi.getNotifications(afterId = afterId))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun getUnreadCount(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            Result.success(notificationApi.getUnreadCount().unread)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAllAsRead(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            notificationApi.markAllAsRead()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}