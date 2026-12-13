package pt.fcup.drunker.ui.lists

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.fcup.drunker.data.remote.FavoriteListDto
import pt.fcup.drunker.data.remote.ListItemDto
import pt.fcup.drunker.data.repository.SocialRepository

// ---------- todas as minhas listas ----------
data class ListsUiState(
    val loading: Boolean = true,
    val lists: List<FavoriteListDto> = emptyList(),
    val error: String? = null,
)

class ListsViewModel(private val social: SocialRepository) : ViewModel() {

    private val _state = MutableStateFlow(ListsUiState())
    val state: StateFlow<ListsUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            social.lists()
                .onSuccess { l -> _state.update { it.copy(loading = false, lists = l, error = null) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }

    fun create(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            social.createList(name.trim())
                .onSuccess { load() }
                .onFailure { e -> _state.update { it.copy(error = e.message) } }
        }
    }

    fun delete(listId: Int) {
        viewModelScope.launch {
            social.deleteList(listId)
                .onSuccess { load() }
                .onFailure { e -> _state.update { it.copy(error = e.message) } }
        }
    }
}

// ---------- o conteúdo de UMA lista ----------
data class ListDetailUiState(
    val loading: Boolean = true,
    val items: List<ListItemDto> = emptyList(),
    val error: String? = null,
)

class ListDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val social: SocialRepository,
) : ViewModel() {

    private val listId: Int = checkNotNull(savedStateHandle["listId"])
    val listName: String = savedStateHandle["listName"] ?: "Lista"

    private val _state = MutableStateFlow(ListDetailUiState())
    val state: StateFlow<ListDetailUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            social.listItems(listId)
                .onSuccess { items -> _state.update { it.copy(loading = false, items = items, error = null) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }

    fun remove(contentId: Int) {
        viewModelScope.launch {
            social.removeFromList(listId, contentId).onSuccess { load() }
        }
    }
}
