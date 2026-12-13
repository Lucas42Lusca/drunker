package pt.fcup.drunker.ui.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.fcup.drunker.data.SessionManager
import pt.fcup.drunker.data.remote.ContentDto
import pt.fcup.drunker.data.remote.FollowStatsDto
import pt.fcup.drunker.data.remote.UserDto
import pt.fcup.drunker.data.repository.ContentRepository
import pt.fcup.drunker.data.repository.SocialRepository
import pt.fcup.drunker.data.repository.UserRepository

/** Cada parte do perfil vem de um serviço diferente e tem o seu próprio erro. */
data class ProfileUiState(
    val user: UserDto? = null,
    val userError: String? = null,              // serviço de utilizadores
    val contents: List<ContentDto> = emptyList(),
    val contentsError: String? = null,          // serviço de conteúdos
    val follow: FollowStatsDto? = null,
    val followError: String? = null,            // serviço social
    val isMe: Boolean = false,
    val loggedIn: Boolean = false,
    val loggedOut: Boolean = false,
)

class ProfileViewModel(
    savedStateHandle: SavedStateHandle,
    private val users: UserRepository,
    private val contentRepo: ContentRepository,
    private val social: SocialRepository,
    private val session: SessionManager,
) : ViewModel() {

    val userId: Int = checkNotNull(savedStateHandle["userId"])

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    fun load() {
        val me = session.session.value
        _state.update { it.copy(isMe = me?.userId == userId, loggedIn = me != null) }
        // Três pedidos em paralelo, independentes: se um serviço cair, os outros aparecem na mesma.
        viewModelScope.launch {
            users.user(userId)
                .onSuccess { u -> _state.update { it.copy(user = u, userError = null) } }
                .onFailure { e -> _state.update { it.copy(userError = e.message) } }
        }
        viewModelScope.launch {
            contentRepo.byAuthor(userId)
                .onSuccess { list -> _state.update { it.copy(contents = list, contentsError = null) } }
                .onFailure { e -> _state.update { it.copy(contentsError = e.message) } }
        }
        viewModelScope.launch {
            social.followStats(userId)
                .onSuccess { f -> _state.update { it.copy(follow = f, followError = null) } }
                .onFailure { e -> _state.update { it.copy(followError = e.message) } }
        }
    }

    fun toggleFollow() {
        val user = _state.value.user ?: return
        val following = _state.value.follow?.iFollow == true
        viewModelScope.launch {
            val result = if (following) social.unfollow(userId) else social.follow(userId, user.username)
            result.onSuccess {
                social.followStats(userId).onSuccess { f -> _state.update { it.copy(follow = f) } }
            }.onFailure { e -> _state.update { it.copy(followError = e.message) } }
        }
    }

    fun logout() {
        users.logout()
        _state.update { it.copy(loggedOut = true) }
    }
}
