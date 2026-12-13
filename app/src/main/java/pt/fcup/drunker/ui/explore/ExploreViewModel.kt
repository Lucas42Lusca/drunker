package pt.fcup.drunker.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.fcup.drunker.data.remote.ContentDto
import pt.fcup.drunker.data.remote.UserDto
import pt.fcup.drunker.data.repository.Categories
import pt.fcup.drunker.data.repository.ContentRepository
import pt.fcup.drunker.data.repository.UserRepository

/** As ordenações que o servidor aceita (o "api" é o valor que vai no pedido). */
enum class SortOption(val api: String, val label: String) {
    RECENT("recent", "Recentes"),
    RATING("rating", "Melhor avaliados"),
    VIEWS("views", "Mais vistos"),
    INTERACTIONS("interactions", "Mais interações"),
}

data class ExploreUiState(
    val query: String = "",
    val showPeople: Boolean = false,          // separador "Pessoas" em vez de "Conteúdos"
    val category: String? = null,
    val sort: SortOption = SortOption.RECENT,
    val categories: List<String> = Categories.DEFAULT,
    val contents: List<ContentDto> = emptyList(),
    val people: List<UserDto> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
)

class ExploreViewModel(
    private val contentRepo: ContentRepository,
    private val users: UserRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ExploreUiState())
    val state: StateFlow<ExploreUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { _state.update { it.copy(categories = contentRepo.categories()) } }
        search()
    }

    fun onQueryChange(text: String) = _state.update { it.copy(query = text) }

    fun showPeople(people: Boolean) {
        _state.update { it.copy(showPeople = people) }
        search()
    }

    fun selectCategory(category: String?) {
        _state.update { it.copy(category = category) }
        search()
    }

    fun selectSort(sort: SortOption) {
        _state.update { it.copy(sort = sort) }
        search()
    }

    fun search() {
        val s = _state.value
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            if (s.showPeople) {
                users.search(s.query.trim())
                    .onSuccess { found -> _state.update { it.copy(loading = false, people = found) } }
                    .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
            } else {
                contentRepo.search(s.query.trim(), s.category, s.sort.api)
                    .onSuccess { found -> _state.update { it.copy(loading = false, contents = found) } }
                    .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
            }
        }
    }
}
