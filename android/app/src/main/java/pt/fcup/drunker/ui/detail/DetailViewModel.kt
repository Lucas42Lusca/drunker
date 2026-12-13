package pt.fcup.drunker.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.fcup.drunker.data.SessionManager
import pt.fcup.drunker.data.remote.CommentDto
import pt.fcup.drunker.data.remote.ContentDto
import pt.fcup.drunker.data.remote.FavoriteListDto
import pt.fcup.drunker.data.remote.UserDto
import pt.fcup.drunker.data.repository.ContentRepository
import pt.fcup.drunker.data.repository.SocialRepository
import pt.fcup.drunker.data.repository.UserRepository
import pt.fcup.drunker.device.ConnectivityObserver
import pt.fcup.drunker.device.NetStatus

data class DetailUiState(
    val loading: Boolean = true,
    val content: ContentDto? = null,
    val comments: List<CommentDto> = emptyList(),
    val error: String? = null,
    val loggedIn: Boolean = false,
    val isMine: Boolean = false,
    val sendingComment: Boolean = false,
    val lists: List<FavoriteListDto> = emptyList(),
    val shareResults: List<UserDto> = emptyList(),
    val snackbar: String? = null,       // mensagem curta a mostrar em baixo
    val deleted: Boolean = false,
)

class DetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val contents: ContentRepository,
    private val social: SocialRepository,
    private val users: UserRepository,
    private val session: SessionManager,
    connectivity: ConnectivityObserver,
) : ViewModel() {

    private val contentId: Int = checkNotNull(savedStateHandle["contentId"])

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    /** Estado da rede: usado para escolher a qualidade da imagem e desligar botões offline. */
    val network: StateFlow<NetStatus> = connectivity.status

    init {
        load()
        viewModelScope.launch { contents.registerView(contentId) }   // conta 1 visualização
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val me = session.session.value
            contents.content(contentId)
                .onSuccess { c ->
                    _state.update {
                        it.copy(loading = false, content = c, loggedIn = me != null, isMine = me?.userId == c.authorId)
                    }
                }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
            // Os comentários carregam à parte: se falharem, o conteúdo aparece na mesma.
            contents.comments(contentId).onSuccess { list -> _state.update { it.copy(comments = list) } }
        }
    }

    fun rate(stars: Int) {
        viewModelScope.launch {
            contents.rate(contentId, stars)
                .onSuccess { updated -> _state.update { it.copy(content = updated, snackbar = "Avaliaste com $stars ★") } }
                .onFailure { e -> showMessage(e.message) }
        }
    }

    fun addComment(text: String, onSent: () -> Unit) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(sendingComment = true) }
            contents.addComment(contentId, text.trim())
                .onSuccess { comment ->
                    _state.update { s ->
                        s.copy(
                            sendingComment = false,
                            comments = s.comments + comment,
                            content = s.content?.let { c -> c.copy(commentCount = c.commentCount + 1) },
                        )
                    }
                    onSent()
                }
                .onFailure { e ->
                    _state.update { it.copy(sendingComment = false) }
                    showMessage(e.message)
                }
        }
    }

    // ----- listas de favoritos -----
    fun loadLists() {
        viewModelScope.launch {
            social.lists()
                .onSuccess { lists -> _state.update { it.copy(lists = lists) } }
                .onFailure { e -> showMessage(e.message) }
        }
    }

    fun addToList(listId: Int, listName: String) {
        val content = _state.value.content ?: return
        viewModelScope.launch {
            social.addToList(listId, content)
                .onSuccess { showMessage("Guardado em \"$listName\"") }
                .onFailure { e -> showMessage(e.message) }
        }
    }

    fun createListAndAdd(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            social.createList(name.trim())
                .onSuccess { created -> addToList(created.id, created.name) }
                .onFailure { e -> showMessage(e.message) }
        }
    }

    // ----- partilhar com outro utilizador -----
    fun searchUsers(query: String) {
        viewModelScope.launch {
            val myId = session.session.value?.userId
            users.search(query.trim())
                .onSuccess { found -> _state.update { it.copy(shareResults = found.filter { u -> u.id != myId }) } }
                .onFailure { e -> showMessage(e.message) }
        }
    }

    fun shareWith(user: UserDto, note: String) {
        val content = _state.value.content ?: return
        viewModelScope.launch {
            social.share(content, user.id, user.username, note.trim())
                .onSuccess { showMessage("Partilhado com ${user.username}") }
                .onFailure { e -> showMessage(e.message) }
        }
    }

    fun delete() {
        viewModelScope.launch {
            contents.delete(contentId)
                .onSuccess { _state.update { it.copy(deleted = true) } }
                .onFailure { e -> showMessage(e.message) }
        }
    }

    fun showMessage(text: String?) = _state.update { it.copy(snackbar = text) }

    fun messageShown() = _state.update { it.copy(snackbar = null) }
}
