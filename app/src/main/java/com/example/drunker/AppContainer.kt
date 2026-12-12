package com.example.drunker

import android.content.Context
import com.example.drunker.data.local.AppDatabase
import com.example.drunker.data.local.SessionDataStore
import com.example.drunker.data.remote.ApiClient
import com.example.drunker.data.repository.NotificationRepository
import com.example.drunker.data.repository.PostRepository
import com.example.drunker.data.repository.SocialRepository
import com.example.drunker.data.repository.UserRepository

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val sessionDataStore: SessionDataStore by lazy {
        SessionDataStore(appContext)
    }

    private val database: AppDatabase by lazy {
        AppDatabase.getInstance(appContext)
    }

    private val retrofit by lazy {
        ApiClient.createRetrofit(sessionDataStore)
    }

    private val userApi by lazy { ApiClient.createUserApi(retrofit) }
    private val postApi by lazy { ApiClient.createPostApi(retrofit) }
    private val socialApi by lazy { ApiClient.createSocialApi(retrofit) }
    private val notificationApi by lazy { ApiClient.createNotificationApi(retrofit) }

    val userRepository: UserRepository by lazy {
        UserRepository(
            userApi = userApi,
            userDao = database.userDao(),
            sessionDataStore = sessionDataStore
        )
    }

    val postRepository: PostRepository by lazy {
        PostRepository(
            postApi = postApi,
            postDao = database.postDao()
        )
    }

    val socialRepository: SocialRepository by lazy {
        SocialRepository(
            socialApi = socialApi,
            socialDao = database.socialDao()
        )
    }

    val notificationRepository: NotificationRepository by lazy {
        NotificationRepository(notificationApi = notificationApi)
    }
}