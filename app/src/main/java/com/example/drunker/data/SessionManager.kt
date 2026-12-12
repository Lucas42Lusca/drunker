package com.example.drunker.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Session(val token: String, val userId: Int, val username: String)
class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences("sessao", Context.MODE_PRIVATE)

    private val _session = MutableStateFlow(readSession())
    val session: StateFlow<Session?> = _session.asStateFlow()

    private fun readSession(): Session? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val id = prefs.getInt(KEY_USER_ID, -1)
        val name = prefs.getString(KEY_USERNAME, "") ?: ""
        return Session(token, id, name)
    }

    fun currentToken(): String? = _session.value?.token

    fun save(token: String, userId: Int, username: String) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putInt(KEY_USER_ID, userId)
            .putString(KEY_USERNAME, username)
            .apply()
        _session.value = Session(token, userId, username)
    }

    fun clear() {
        prefs.edit().clear().apply()
        _session.value = null
    }
    
    var lastNotificationId: Int
        get() = prefs.getInt(KEY_LAST_NOTIFICATION, -1)
        set(value) = prefs.edit().putInt(KEY_LAST_NOTIFICATION, value).apply()

    private companion object {
        const val KEY_TOKEN = "token"
        const val KEY_USER_ID = "user_id"
        const val KEY_USERNAME = "username"
        const val KEY_LAST_NOTIFICATION = "last_notification"
    }
}
