package pt.fcup.drunker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kotlinx.coroutines.flow.MutableStateFlow
import pt.fcup.drunker.notifications.NotificationHelper
import pt.fcup.drunker.ui.navigation.DrunkerRoot
import pt.fcup.drunker.ui.theme.DrunkerTheme

class MainActivity : ComponentActivity() {

    /** Ecrã pedido por uma notificação tocada (deep link). null = nenhum. */
    private val pendingRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) readRoute(intent)   // não repetir ao rodar o ecrã
        val container = (application as DrunkerApp).container
        setContent {
            DrunkerTheme {
                DrunkerRoot(
                    container = container,
                    pendingRoute = pendingRoute,
                    onRouteHandled = { pendingRoute.value = null },
                )
            }
        }
    }

    /** A app já estava aberta e tocaram numa notificação. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readRoute(intent)
    }

    private fun readRoute(intent: Intent?) {
        intent?.getStringExtra(NotificationHelper.EXTRA_ROUTE)?.let { pendingRoute.value = it }
    }
}
