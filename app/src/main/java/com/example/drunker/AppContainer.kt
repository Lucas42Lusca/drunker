package com.example.drunker

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.example.drunker.data.*
import com.example.drunker.data.repository.*
import com.example.drunker.data.remote.*
import com.example.drunker.device.*

/*Criada uma vez a cada peça*/
class AppContainer(context: Context) {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val session = SessionManager(context)
    private val api = ApiClient(session)
    private val cache = CacheStore(context)

    val userRepository = UserRepository(api, session)
    val contentRepository: ContentRepository = NetworkContentRepository(api, cache)
    val socialRepository = SocialRepository(api)
    val notificationRepository = NotificationRepository(api)

    val connectivity = ConnectivityObserver(context, appScope)
    val deviceInfo = DeviceInfo(context)
    val locationProvider = LocationProvider(context)
    val tiltSensor = TiltSensor(context)
    val photoTools = PhotoTools(context)
}