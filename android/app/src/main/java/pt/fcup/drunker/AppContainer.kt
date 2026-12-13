package pt.fcup.drunker

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import pt.fcup.drunker.data.CacheStore
import pt.fcup.drunker.data.SessionManager
import pt.fcup.drunker.data.remote.ApiClient
import pt.fcup.drunker.data.repository.ContentRepository
import pt.fcup.drunker.data.repository.NetworkContentRepository
import pt.fcup.drunker.data.repository.NotificationRepository
import pt.fcup.drunker.data.repository.SocialRepository
import pt.fcup.drunker.data.repository.UserRepository
import pt.fcup.drunker.device.ConnectivityObserver
import pt.fcup.drunker.device.DeviceInfo
import pt.fcup.drunker.device.LocationProvider
import pt.fcup.drunker.device.PhotoTools
import pt.fcup.drunker.device.TiltSensor

/**
 * A "caixa de ferramentas" da app: cria UMA vez cada peça e entrega-a a quem precisar.
 * (Chama-se injeção de dependências manual.)
 */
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
