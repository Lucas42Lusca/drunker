@file:OptIn(ExperimentalMaterial3Api::class)

package pt.fcup.drunker.ui.notifications

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pt.fcup.drunker.data.remote.NotificationDto
import pt.fcup.drunker.data.repository.NotificationRepository
import pt.fcup.drunker.notifications.NotificationHelper
import pt.fcup.drunker.ui.AppViewModelProvider
import pt.fcup.drunker.ui.components.LoadingBox
import pt.fcup.drunker.ui.components.MessageBox
import pt.fcup.drunker.ui.components.OnResume
import pt.fcup.drunker.ui.components.timeAgo

data class NotificationsUiState(
    val loading: Boolean = true,
    val items: List<NotificationDto> = emptyList(),
    val error: String? = null,
)

class NotificationsViewModel(private val repo: NotificationRepository) : ViewModel() {

    private val _state = MutableStateFlow(NotificationsUiState())
    val state: StateFlow<NotificationsUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            repo.notifications()
                .onSuccess { list ->
                    _state.value = NotificationsUiState(loading = false, items = list)
                    repo.markAllRead()           // abrir o ecrã = "li tudo"
                }
                .onFailure { e -> _state.value = NotificationsUiState(loading = false, error = e.message) }
        }
    }
}

private fun iconFor(type: String) = when (type) {
    "FOLLOW" -> "👤"
    "COMMENT" -> "💬"
    "RATING" -> "⭐"
    "MESSAGE" -> "✉️"
    "SHARE" -> "📤"
    "NEW_CONTENT" -> "🆕"
    else -> "🔔"
}

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onNavigate: (route: String) -> Unit,
    viewModel: NotificationsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    OnResume { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notificações") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
    ) { padding ->
        when {
            state.loading -> LoadingBox(Modifier.padding(padding))
            state.error != null -> MessageBox(state.error!!, Modifier.padding(padding), "Tentar de novo", viewModel::load)
            state.items.isEmpty() -> MessageBox("Sem notificações por agora.", Modifier.padding(padding))
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                items(state.items, key = { it.id }) { n ->
                    ListItem(
                        leadingContent = { Text(iconFor(n.type)) },
                        headlineContent = {
                            Text(n.title, fontWeight = if (n.read) FontWeight.Normal else FontWeight.Bold)
                        },
                        supportingContent = { Text("${n.body} · ${timeAgo(n.createdAt)}") },
                        modifier = Modifier.clickable { onNavigate(NotificationHelper.routeFor(n)) },
                    )
                }
            }
        }
    }
}
