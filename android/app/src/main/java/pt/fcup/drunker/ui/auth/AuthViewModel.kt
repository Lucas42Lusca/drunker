package pt.fcup.drunker.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pt.fcup.drunker.data.repository.UserRepository

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val done: Boolean = false,          // true = entrou com sucesso → o ecrã pode fechar
)

class AuthViewModel(private val users: UserRepository) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _state.value = AuthUiState(error = "Preenche o utilizador e a palavra-passe.")
            return
        }
        viewModelScope.launch {
            _state.value = AuthUiState(loading = true)
            users.login(username.trim(), password)
                .onSuccess { _state.value = AuthUiState(done = true) }
                .onFailure { _state.value = AuthUiState(error = it.message) }
        }
    }

    fun register(username: String, password: String, description: String, interests: List<String>) {
        val problem = validateRegistration(username.trim(), password)
        if (problem != null) {
            _state.value = AuthUiState(error = problem)
            return
        }
        viewModelScope.launch {
            _state.value = AuthUiState(loading = true)
            users.register(username.trim(), password, description.trim(), interests)
                .onSuccess { _state.value = AuthUiState(done = true) }
                .onFailure { _state.value = AuthUiState(error = it.message) }
        }
    }
}

/** As mesmas regras do servidor, verificadas antes de gastar um pedido. null = tudo bem. */
fun validateRegistration(username: String, password: String): String? = when {
    username.length !in 3..20 -> "O nome de utilizador precisa de 3 a 20 caracteres."
    !username.all { it.isLetterOrDigit() || it == '_' } -> "Usa só letras, números e _ no nome."
    password.length < 6 -> "A palavra-passe precisa de pelo menos 6 caracteres."
    else -> null
}
