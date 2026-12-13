@file:OptIn(ExperimentalMaterial3Api::class)

package pt.fcup.drunker.ui.detail

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import pt.fcup.drunker.data.remote.ApiConfig
import pt.fcup.drunker.data.remote.ContentDto
import pt.fcup.drunker.data.remote.FavoriteListDto
import pt.fcup.drunker.data.remote.UserDto
import pt.fcup.drunker.ui.AppViewModelProvider
import pt.fcup.drunker.ui.components.LoadingBox
import pt.fcup.drunker.ui.components.MessageBox
import pt.fcup.drunker.ui.components.StarRatingInput
import pt.fcup.drunker.ui.components.StarsSummary
import pt.fcup.drunker.ui.components.UserRow
import pt.fcup.drunker.ui.components.oneDecimal
import pt.fcup.drunker.ui.components.timeAgo

@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onOpenProfile: (Int) -> Unit,
    onLogin: () -> Unit,
    viewModel: DetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val network by viewModel.network.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHost = remember { SnackbarHostState() }

    var showLists by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbar) {
        state.snackbar?.let { snackbarHost.showSnackbar(it); viewModel.messageShown() }
    }
    LaunchedEffect(state.deleted) { if (state.deleted) onBack() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            TopAppBar(
                title = { Text(state.content?.title ?: "Conteúdo") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
                },
                actions = {
                    state.content?.let { c ->
                        IconButton(onClick = { shareOutside(context, c) }) {
                            Icon(Icons.Outlined.Share, "Partilhar fora da app")
                        }
                    }
                    if (state.isMine) {
                        IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, "Apagar") }
                    }
                },
            )
        },
        bottomBar = {
            if (state.loggedIn && state.content != null) {
                CommentInput(
                    enabled = network.online && !state.sendingComment,
                    onSend = viewModel::addComment,
                )
            }
        },
    ) { padding ->
        val content = state.content
        when {
            state.loading && content == null -> LoadingBox(Modifier.padding(padding))
            content == null -> MessageBox(
                state.error ?: "Conteúdo indisponível.",
                modifier = Modifier.padding(padding),
                actionLabel = "Tentar de novo",
                onAction = viewModel::load,
            )
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item { ContentImage(content, metered = network.metered) }
                item {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(content.title, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "${content.category} · ${timeAgo(content.createdAt)} · " +
                                if (content.source == "CAMERA") "📷 tirada ao vivo" else "🖼️ da galeria",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (content.description.isNotBlank()) Text(content.description)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StarsSummary(content.avgRating, content.ratingCount)
                            Spacer(Modifier.width(16.dp))
                            Text("👁 ${content.views}   💬 ${content.commentCount}", style = MaterialTheme.typography.bodySmall)
                        }
                        SensorInfo(content, onOpenMap = { openMap(context, content) })
                    }
                }
                item {
                    Column {
                        UserRow(
                            name = content.authorName,
                            subtitle = "Ver perfil do autor",
                            onClick = { onOpenProfile(content.authorId) },
                        )
                        HorizontalDivider()
                    }
                }
                item {
                    Column {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            if (!state.loggedIn) {
                                Text("Entra na tua conta para avaliar, comentar, guardar e partilhar.")
                                TextButton(onClick = onLogin) { Text("Entrar") }
                            } else {
                                if (!state.isMine) {
                                    Text("A tua avaliação", style = MaterialTheme.typography.titleSmall)
                                    StarRatingInput(content.myRating, enabled = network.online, onRate = viewModel::rate)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { viewModel.loadLists(); showLists = true }) {
                                        Icon(Icons.Outlined.BookmarkAdd, null); Spacer(Modifier.width(6.dp)); Text("Guardar")
                                    }
                                    OutlinedButton(onClick = { showShare = true }) {
                                        Icon(Icons.Outlined.PersonAdd, null); Spacer(Modifier.width(6.dp)); Text("Enviar a alguém")
                                    }
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
                item {
                    Text(
                        "Comentários (${state.comments.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                if (state.comments.isEmpty()) item { MessageBox("Ainda ninguém comentou.") }
                items(state.comments, key = { it.id }) { comment ->
                    UserRow(
                        name = comment.authorName,
                        subtitle = "${comment.text}  ·  ${timeAgo(comment.createdAt)}",
                        onClick = { onOpenProfile(comment.authorId) },
                    )
                }
            }
        }
    }

    if (showLists) {
        ListsDialog(
            lists = state.lists,
            onPick = { list -> viewModel.addToList(list.id, list.name); showLists = false },
            onCreate = { name -> viewModel.createListAndAdd(name); showLists = false },
            onDismiss = { showLists = false },
        )
    }
    if (showShare) {
        ShareDialog(
            results = state.shareResults,
            onSearch = viewModel::searchUsers,
            onPick = { user, note -> viewModel.shareWith(user, note); showShare = false },
            onDismiss = { showShare = false },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Apagar publicação?") },
            text = { Text("Esta ação não pode ser desfeita.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; viewModel.delete() }) { Text("Apagar") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

/**
 * Fidelidade adaptada à rede: em dados móveis mostramos a miniatura (poupa dados)
 * e só carregamos a imagem grande se a pessoa pedir.
 */
@Composable
private fun ContentImage(content: ContentDto, metered: Boolean) {
    var forceFull by rememberSaveable { mutableStateOf(false) }
    val useFull = !metered || forceFull
    Column {
        AsyncImage(
            model = ApiConfig.mediaUrl(if (useFull) content.imagePath else content.thumbPath),
            contentDescription = content.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 220.dp, max = 360.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        if (!useFull) {
            TextButton(onClick = { forceFull = true }, modifier = Modifier.padding(horizontal = 8.dp)) {
                Text("Estás em dados móveis: ver em alta qualidade")
            }
        }
    }
}

/** Mostra os dados de hardware gravados com a publicação (GPS e acelerómetro). */
@Composable
private fun SensorInfo(content: ContentDto, onOpenMap: () -> Unit) {
    if (content.latitude != null && content.longitude != null) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenMap),
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Map, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    "📍 ${"%.5f".format(content.latitude)}, ${"%.5f".format(content.longitude)} — ver no mapa",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
    if (content.tilt != null) {
        Text(
            "📐 Inclinação no momento da foto: ${oneDecimal(content.tilt)}°",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** A caixa de comentário fixa em baixo (só com sessão iniciada). */
@Composable
private fun CommentInput(enabled: Boolean, onSend: (String, () -> Unit) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    Surface(tonalElevation = 3.dp) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(if (enabled) "Escreve um comentário" else "Sem ligação") },
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onSend(text) { text = "" } }, enabled = enabled && text.isNotBlank()) {
                Icon(Icons.AutoMirrored.Filled.Send, "Enviar")
            }
        }
    }
}

/** Diálogo: escolher uma lista existente ou criar uma nova. */
@Composable
private fun ListsDialog(
    lists: List<FavoriteListDto>,
    onPick: (FavoriteListDto) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guardar numa lista") },
        text = {
            Column {
                lists.forEach { list ->
                    TextButton(onClick = { onPick(list) }) { Text("${list.name} (${list.itemCount})") }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Ou cria uma lista nova") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(newName) }, enabled = newName.isNotBlank()) { Text("Criar e guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Diálogo: procurar um utilizador e enviar-lhe a publicação. */
@Composable
private fun ShareDialog(
    results: List<UserDto>,
    onSearch: (String) -> Unit,
    onPick: (UserDto, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enviar a um utilizador") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; if (it.length >= 2) onSearch(it) },
                    label = { Text("Procurar pelo nome") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Mensagem (opcional)") },
                    singleLine = true,
                )
                results.take(6).forEach { user ->
                    TextButton(onClick = { onPick(user, note) }) { Text("Enviar a ${user.username}") }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

/** Partilha para outras apps (WhatsApp, e-mail...) com o menu do sistema. */
private fun shareOutside(context: Context, c: ContentDto) {
    val text = "\"${c.title}\" por ${c.authorName} no Drunker: ${ApiConfig.mediaUrl(c.imagePath)}"
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, "Partilhar com..."))
}

/** Abre a app de mapas no local da publicação. */
private fun openMap(context: Context, c: ContentDto) {
    val lat = c.latitude ?: return
    val lng = c.longitude ?: return
    val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(c.title)})")
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}
