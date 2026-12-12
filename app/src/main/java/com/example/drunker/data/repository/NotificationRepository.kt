package com.example.drunker.data.repository

import com.example.drunker.data.remote.api.*
import com.example.drunker.data.remote.dto.*
import com.example.drunker.data.remote.ApiClient
import com.example.drunker.data.remote.safeApiCall
import com.example.drunker.data.remote.throwIfError

/** Os avisos de cada pessoa (fala com o serviço de notificações). */
class NotificationRepository(private val api: ApiClient) {

    /** Avisos com id maior do que afterId (0 = todos). */
    suspend fun notifications(afterId: Int = 0) =
        safeApiCall { api.notifications.list(afterId) }

    /** Quantos avisos ainda não foram lidos (o número no sino). */
    suspend fun unreadCount() = safeApiCall { api.notifications.unreadCount().unread }

    /** Abrir o ecrã de notificações = marcar tudo como lido. */
    suspend fun markAllRead() = safeApiCall { api.notifications.readAll().throwIfError() }
}