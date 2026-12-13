@file:OptIn(ExperimentalMaterial3Api::class)

package pt.fcup.drunker.ui.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pt.fcup.drunker.notifications.NotificationHelper
import pt.fcup.drunker.ui.AppViewModelProvider
import pt.fcup.drunker.ui.components.CategoryChips
import pt.fcup.drunker.ui.components.ContentCard
import pt.fcup.drunker.ui.components.LoadingBox
import pt.fcup.drunker.ui.components.MessageBox

@Composable
fun HomeScreen(
    onOpenContent: (Int) -> Unit,
    onOpenNotifications: () -> Unit,
    onLogin: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Drunker")
                        Text(
                            if (state.personal) "Para ti" else "Populares",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Atualizar")
                    }
                    if (state.loggedIn) {
                        IconButton(onClick = onOpenNotifications) {
                            BadgedBox(badge = { if (state.unread > 0) Badge { Text("${state.unread}") } }) {
                                Icon(Icons.Outlined.Notifications, contentDescription = "Notificações")
                            }
                        }
                    } else {
                        TextButton(onClick = onLogin) { Text("Entrar") }
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.loggedIn) {
                item { NotificationPermissionCard() }
            }
            item {
                CategoryChips(
                    categories = state.categories,
                    selected = state.selectedCategory,
                    onSelect = viewModel::selectCategory,
                )
            }
            if (state.fromCache) {
                item {
                    MessageBox("Não foi possível falar com o servidor (${state.message}). A mostrar conteúdos guardados.")
                }
            }
            when {
                state.loading && state.items.isEmpty() -> item { LoadingBox(Modifier.padding(48.dp)) }
                state.items.isEmpty() -> item {
                    MessageBox("Ainda não há conteúdos aqui.", actionLabel = "Tentar de novo", onAction = viewModel::refresh)
                }
                else -> items(state.items, key = { it.id }) { content ->
                    ContentCard(
                        content = content,
                        onClick = { onOpenContent(content.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

/** Pede a permissão de notificações no momento certo, explicando porquê (Android 13+). */
@Composable
private fun NotificationPermissionCard() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    var granted by remember { mutableStateOf(NotificationHelper.canNotify(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
    }
    if (granted) return
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Queres saber quando te seguem, comentam ou publicam algo novo?")
            TextButton(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                Text("Ativar notificações")
            }
        }
    }
}
