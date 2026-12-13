package pt.fcup.drunker.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pt.fcup.drunker.data.remote.StatsDto
import pt.fcup.drunker.data.repository.ContentRepository

data class StatsUiState(
    val loading: Boolean = true,
    val stats: StatsDto? = null,
    val error: String? = null,
)

class StatsViewModel(private val contents: ContentRepository) : ViewModel() {

    private val _state = MutableStateFlow(StatsUiState())
    val state: StateFlow<StatsUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = StatsUiState(loading = true)
            contents.myStats()
                .onSuccess { _state.value = StatsUiState(loading = false, stats = it) }
                .onFailure { _state.value = StatsUiState(loading = false, error = it.message) }
        }
    }
}
