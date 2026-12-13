package pt.fcup.drunker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.fcup.drunker.data.SessionManager
import pt.fcup.drunker.data.remote.ContentDto
import pt.fcup.drunker.data.repository.Categories
import pt.fcup.drunker.data.repository.ContentRepository
import pt.fcup.drunker.data.repository.NotificationRepository
import pt.fcup.drunker.data.repository.SocialRepository
import pt.fcup.drunker.data.repository.UserRepository

data class HomeUiState(
    val loading: Boolean = true,
    val items: List<ContentDto> = emptyList(),
    val categories: List<String> = Categories.DEFAULT,
    val selectedCategory: String? = null,
    val personal: Boolean = false,      // true = "Para ti" (com conta); false = "Populares"
    val fromCache: Boolean = false,     // true = sem servidor, a mostrar o que estava guardado
    val message: String? = null,
    val unread: Int = 0,                // notificações por ler
    val loggedIn: Boolean = false,
)

/** Filtra por categoria (null = todas). Fora da classe para ser fácil de testar. */
fun filterByCategory(items: List<ContentDto>, category: String?): List<ContentDto> =
    if (category == null) items else items.filter { it.category == category }

class HomeViewModel(
    private val contents: ContentRepository,
    private val users: UserRepository,
    private val social: SocialRepository,
    private val notifications: NotificationRepository,
    private val session: SessionManager,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var allItems: List<ContentDto> = emptyList()

    init {
        // Sempre que alguém entra ou sai da conta, o feed é recarregado.
        viewModelScope.launch { session.session.collect { refresh() } }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val me = session.session.value
            val result = if (me == null) {
                contents.feed(personal = false, interests = emptyList(), following = emptyList())
            } else {
                // Se um destes serviços falhar, seguimos com listas vazias (o feed continua a funcionar).
                val interests = users.me().getOrNull()?.interests ?: emptyList()
                val following = social.following(me.userId).getOrNull()?.map { it.id } ?: emptyList()
                contents.feed(personal = true, interests = interests, following = following)
            }
            allItems = result.items
            val unread = if (me == null) 0 else notifications.unreadCount().getOrDefault(0)
            val categories = contents.categories()
            _state.update {
                it.copy(
                    loading = false,
                    items = filterByCategory(allItems, it.selectedCategory),
                    categories = categories,
                    personal = me != null,
                    fromCache = result.fromCache,
                    message = result.message,
                    unread = unread,
                    loggedIn = me != null,
                )
            }
        }
    }

    fun selectCategory(category: String?) {
        _state.update { it.copy(selectedCategory = category, items = filterByCategory(allItems, category)) }
    }
}
