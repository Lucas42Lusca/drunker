@file:OptIn(ExperimentalMaterial3Api::class)

package pt.fcup.drunker.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pt.fcup.drunker.ui.AppViewModelProvider
import pt.fcup.drunker.ui.components.CategoryChips
import pt.fcup.drunker.ui.components.ContentCard
import pt.fcup.drunker.ui.components.LoadingBox
import pt.fcup.drunker.ui.components.MessageBox
import pt.fcup.drunker.ui.components.UserRow

@Composable
fun ExploreScreen(
    onOpenContent: (Int) -> Unit,
    onOpenProfile: (Int) -> Unit,
    viewModel: ExploreViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(topBar = { TopAppBar(title = { Text("Explorar") }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text(if (state.showPeople) "Procurar pessoas" else "Procurar conteúdos") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = viewModel::search) { Icon(Icons.Outlined.Search, "Procurar") }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.search() }),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            TabRow(selectedTabIndex = if (state.showPeople) 1 else 0, modifier = Modifier.padding(top = 8.dp)) {
                Tab(selected = !state.showPeople, onClick = { viewModel.showPeople(false) }, text = { Text("Conteúdos") })
                Tab(selected = state.showPeople, onClick = { viewModel.showPeople(true) }, text = { Text("Pessoas") })
            }
            if (!state.showPeople) {
                CategoryChips(
                    categories = state.categories,
                    selected = state.category,
                    onSelect = viewModel::selectCategory,
                    modifier = Modifier.padding(top = 8.dp),
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    items(SortOption.entries) { option ->
                        FilterChip(
                            selected = state.sort == option,
                            onClick = { viewModel.selectSort(option) },
                            label = { Text(option.label) },
                        )
                    }
                }
            }
            when {
                state.loading -> LoadingBox()
                state.error != null -> MessageBox(state.error!!, actionLabel = "Tentar de novo", onAction = viewModel::search)
                state.showPeople -> LazyColumn(Modifier.fillMaxSize()) {
                    if (state.people.isEmpty()) item { MessageBox("Ninguém encontrado.") }
                    items(state.people, key = { it.id }) { user ->
                        UserRow(
                            name = user.username,
                            subtitle = user.description.ifBlank { null },
                            onClick = { onOpenProfile(user.id) },
                        )
                    }
                }
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.contents.isEmpty()) item { MessageBox("Nenhum conteúdo encontrado.") }
                    items(state.contents, key = { it.id }) { content ->
                        ContentCard(content, onClick = { onOpenContent(content.id) })
                    }
                }
            }
        }
    }
}
