@file:OptIn(ExperimentalMaterial3Api::class)

package pt.fcup.drunker.ui.people

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pt.fcup.drunker.data.remote.PersonDto
import pt.fcup.drunker.data.repository.SocialRepository
import pt.fcup.drunker.ui.AppViewModelProvider
import pt.fcup.drunker.ui.components.LoadingBox
import pt.fcup.drunker.ui.components.MessageBox
import pt.fcup.drunker.ui.components.UserRow

data class PeopleUiState(
    val loading: Boolean = true,
    val people: List<PersonDto> = emptyList(),
    val error: String? = null,
)

/** Mostra os seguidores ("followers") ou quem a pessoa segue ("following"). */
class PeopleViewModel(
    savedStateHandle: SavedStateHandle,
    private val social: SocialRepository,
) : ViewModel() {

    private val userId: Int = checkNotNull(savedStateHandle["userId"])
    val mode: String = savedStateHandle["mode"] ?: "followers"

    private val _state = MutableStateFlow(PeopleUiState())
    val state: StateFlow<PeopleUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val result = if (mode == "followers") social.followers(userId) else social.following(userId)
            result
                .onSuccess { _state.value = PeopleUiState(loading = false, people = it) }
                .onFailure { _state.value = PeopleUiState(loading = false, error = it.message) }
        }
    }
}

@Composable
fun PeopleScreen(
    onBack: () -> Unit,
    onOpenProfile: (Int) -> Unit,
    viewModel: PeopleViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (viewModel.mode == "followers") "Seguidores" else "A seguir") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            )
        },
    ) { padding ->
        when {
            state.loading -> LoadingBox(Modifier.padding(padding))
            state.error != null -> MessageBox(state.error!!, Modifier.padding(padding))
            state.people.isEmpty() -> MessageBox("Ninguém por aqui ainda.", Modifier.padding(padding))
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                items(state.people, key = { it.id }) { person ->
                    UserRow(name = person.username, subtitle = null, onClick = { onOpenProfile(person.id) })
                }
            }
        }
    }
}
