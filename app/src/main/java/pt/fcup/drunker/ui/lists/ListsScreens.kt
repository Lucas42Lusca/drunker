@file:OptIn(ExperimentalMaterial3Api::class)

package pt.fcup.drunker.ui.lists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import pt.fcup.drunker.data.remote.ApiConfig
import pt.fcup.drunker.ui.AppViewModelProvider
import pt.fcup.drunker.ui.components.LoadingBox
import pt.fcup.drunker.ui.components.MessageBox
import pt.fcup.drunker.ui.components.OnResume

/** Ecrã com todas as minhas listas de favoritos. */
@Composable
fun ListsScreen(
    onBack: () -> Unit,
    onOpenList: (listId: Int, name: String) -> Unit,
    viewModel: ListsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    OnResume { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("As minhas listas") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { creating = true }) { Icon(Icons.Outlined.Add, "Nova lista") }
        },
    ) { padding ->
        when {
            state.loading -> LoadingBox(Modifier.padding(padding))
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                state.error?.let { e -> item { MessageBox(e) } }
                if (state.lists.isEmpty()) item { MessageBox("Ainda não tens listas. Toca em + para criar.") }
                items(state.lists, key = { it.id }) { list ->
                    ListItem(
                        headlineContent = { Text(list.name) },
                        supportingContent = { Text("${list.itemCount} conteúdos") },
                        trailingContent = {
                            IconButton(onClick = { viewModel.delete(list.id) }) { Icon(Icons.Outlined.Delete, "Apagar lista") }
                        },
                        modifier = Modifier.clickable { onOpenList(list.id, list.name) },
                    )
                }
            }
        }
    }

    if (creating) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("Nova lista") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = { viewModel.create(name); creating = false }, enabled = name.isNotBlank()) { Text("Criar") }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Cancelar") } },
        )
    }
}

/** Ecrã com o que está guardado numa lista. */
@Composable
fun ListDetailScreen(
    onBack: () -> Unit,
    onOpenContent: (Int) -> Unit,
    viewModel: ListDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(viewModel.listName) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
    ) { padding ->
        when {
            state.loading -> LoadingBox(Modifier.padding(padding))
            state.error != null -> MessageBox(state.error!!, Modifier.padding(padding), "Tentar de novo", viewModel::load)
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                if (state.items.isEmpty()) item { MessageBox("Lista vazia. Guarda conteúdos a partir do detalhe.") }
                items(state.items, key = { it.contentId }) { item ->
                    ListItem(
                        leadingContent = {
                            AsyncImage(
                                model = ApiConfig.mediaUrl(item.contentThumb),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                            )
                        },
                        headlineContent = { Text(item.contentTitle) },
                        trailingContent = {
                            IconButton(onClick = { viewModel.remove(item.contentId) }) {
                                Icon(Icons.Outlined.Delete, "Tirar da lista")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().clickable { onOpenContent(item.contentId) },
                    )
                }
            }
        }
    }
}
