package com.example.drunker.data.local

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name= "drunker_session")

data class UserSession(
    val token: String? = null,
    val userId: Int? = null,
    val username: String? = null
){
    val isLogged: Boolean get() = !token.isNullOrBlank() && userId != null
}

class SessionDataStore(private val context: Context){
    companion object{
        private val KEY_TOKEN = stringPreferencesKey("auth_token")
        private val KEY_USERID = intPreferencesKey("user_id")
        private val KEY_USERNAME = stringPreferencesKey("username")
    }
    val sessionFlow: Flow<UserSession> = context.sessionDataStore.data.map{prefs ->
        UserSession(
            token= prefs[KEY_TOKEN],
            userId = prefs[KEY_USERID],
            username = prefs[KEY_USERNAME]
        )
    }

    suspend fun getToken(): String? =sessionFlow.first().token
    suspend fun saveSession(token:String,userId:Int, username: String){
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            prefs[KEY_USERID] = userId
            prefs[KEY_USERNAME] = username
        }
    }
    suspend fun clearSession(){
        context.sessionDataStore.edit{prefs->
            prefs.clear()
        }
    }
}
