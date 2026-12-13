package pt.fcup.drunker

import android.app.Application
import pt.fcup.drunker.notifications.NotificationHelper
import pt.fcup.drunker.notifications.NotificationWorker

/** Arranca antes de qualquer ecrã. Vive enquanto o processo da app viver. */
class DrunkerApp : Application() {

    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannel(this)
        NotificationWorker.schedule(this)
    }
}
