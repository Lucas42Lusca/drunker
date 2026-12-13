@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package pt.fcup.drunker.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pt.fcup.drunker.ui.AppViewModelProvider
import pt.fcup.drunker.ui.components.Avatar
import pt.fcup.drunker.ui.components.ContentCard
import pt.fcup.drunker.ui.components.MessageBox
import pt.fcup.drunker.ui.components.OnResume

@Composable
fun ProfileScreen(
    canGoBack: Boolean,
    onBack: () -> Unit,
    onOpenContent: (Int) -> Unit,
    onOpenPeople: (userId: Int, mode: String) -> Unit,
    onEditProfile: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLists: () -> Unit,
    onMessage: (userId: Int, username: String) -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    OnResume { viewModel.load() }        // recarrega ao voltar (ex.: depois de editar o perfil)
    LaunchedEffect(state.loggedOut) { if (state.loggedOut) onLoggedOut() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.user?.username ?: "Perfil") },
                navigationIcon = {
                    if (canGoBack) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
                    }
                },
                actions = {
                    if (state.isMe) {
                        IconButton(onClick = viewModel::logout) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, "Terminar sessão")
                        }
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---------- cabeçalho (serviço de utilizadores) ----------
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val user = state.user
                    if (user == null) {
                        MessageBox(
                            state.userError ?: "A carregar...",
                            actionLabel = if (state.userError != null) "Tentar de novo" else null,
                            onAction = viewModel::load,
                        )
                    } else {
                        Avatar(user.username, size = 72)
                        Text(user.username, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            user.description.ifBlank { "Sem descrição." },
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            user.interests.forEach { AssistChip(onClick = {}, label = { Text(it) }) }
                        }
                    }
                }
            }
            // ---------- números (serviço social + conteúdos) ----------
            item {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Counter("Publicações", "${state.contents.size}") {}
                        Counter("Seguidores", state.follow?.followers?.toString() ?: "–") {
                            onOpenPeople(viewModel.userId, "followers")
                        }
                        Counter("A seguir", state.follow?.following?.toString() ?: "–") {
                            onOpenPeople(viewModel.userId, "following")
                        }
                    }
                    state.followError?.let {
                        Text("Seguidores indisponíveis: $it", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            // ---------- ações ----------
            item {
                if (state.isMe) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onEditProfile) { Text("Editar") }
                        Button(onClick = onOpenStats) { Text("Estatísticas") }
                        OutlinedButton(onClick = onOpenLists) { Text("Listas") }
                    }
                } else if (state.loggedIn && state.user != null) {
                    val user = state.user!!
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.follow?.iFollow == true) {
                            OutlinedButton(onClick = viewModel::toggleFollow) { Text("A seguir ✓") }
                        } else {
                            Button(onClick = viewModel::toggleFollow) { Text("Seguir") }
                        }
                        OutlinedButton(onClick = { onMessage(user.id, user.username) }) { Text("Mensagem") }
                    }
                }
            }
            // ---------- histórico de publicações (serviço de conteúdos) ----------
            item { Text("Publicações", style = MaterialTheme.typography.titleMedium) }
            state.contentsError?.let { error -> item { MessageBox("Publicações indisponíveis: $error") } }
            if (state.contents.isEmpty() && state.contentsError == null) {
                item { MessageBox("Ainda não publicou nada.") }
            }
            items(state.contents, key = { it.id }) { content ->
                ContentCard(content, onClick = { onOpenContent(content.id) })
            }
        }
    }
}

@Composable
private fun Counter(label: String, value: String, onClick: () -> Unit) {
    Column(
        Modifier.clickable(onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
