package pt.fcup.drunker.ui.messages

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.fcup.drunker.data.SessionManager
import pt.fcup.drunker.data.remote.ConversationDto
import pt.fcup.drunker.data.remote.MessageDto
import pt.fcup.drunker.data.repository.SocialRepository

// ---------- lista de conversas ----------
data class ConversationsUiState(
    val loading: Boolean = true,
    val conversations: List<ConversationDto> = emptyList(),
    val error: String? = null,
)

class ConversationsViewModel(private val social: SocialRepository) : ViewModel() {

    private val _state = MutableStateFlow(ConversationsUiState())
    val state: StateFlow<ConversationsUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            social.conversations()
                .onSuccess { c -> _state.update { it.copy(loading = false, conversations = c, error = null) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }
}

// ---------- uma conversa ----------
data class ChatUiState(
    val messages: List<MessageDto> = emptyList(),
    val error: String? = null,
    val sending: Boolean = false,
)

class ChatViewModel(
    savedStateHandle: SavedStateHandle,
    private val social: SocialRepository,
    session: SessionManager,
) : ViewModel() {

    val otherId: Int = checkNotNull(savedStateHandle["userId"])
    val otherName: String = savedStateHandle["username"] ?: ""
    val myId: Int = session.session.value?.userId ?: -1

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    /** Chamado de 5 em 5 segundos pelo ecrã, enquanto está visível. */
    fun refresh() {
        viewModelScope.launch {
            social.chat(otherId)
                .onSuccess { m -> _state.update { it.copy(messages = m, error = null) } }
                .onFailure { e -> _state.update { it.copy(error = e.message) } }
        }
    }

    fun send(text: String, onSent: () -> Unit) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(sending = true) }
            social.send(otherId, otherName, text.trim())
                .onSuccess { msg ->
                    _state.update { it.copy(sending = false, messages = it.messages + msg) }
                    onSent()
                }
                .onFailure { e -> _state.update { it.copy(sending = false, error = e.message) } }
        }
    }
}
