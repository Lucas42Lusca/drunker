package com.example.drunker


import android.app.Application
import com.example.drunker.notifications.NotificationHelper
import com.example.drunker.notifications.NotificationWorker

class DrunkerApp : Application() {

    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannel(this)
        NotificationWorker.schedule(this)
    }
}
