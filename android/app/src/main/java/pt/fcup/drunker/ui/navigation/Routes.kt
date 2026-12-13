package pt.fcup.drunker.ui.navigation

import android.net.Uri

/** Os "endereços" dos ecrãs. {nome} = argumento que vai dentro do endereço. */
object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val PUBLISH = "publish"
    const val MESSAGES = "messages"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val NOTIFICATIONS = "notifications"
    const val STATS = "stats"
    const val LISTS = "lists"
    const val EDIT_PROFILE = "edit_profile"

    const val DETAIL = "content/{contentId}"
    fun detail(contentId: Int) = "content/$contentId"

    const val PROFILE = "profile/{userId}"
    fun profile(userId: Int) = "profile/$userId"

    const val CHAT = "chat/{userId}/{username}"
    fun chat(userId: Int, username: String) = "chat/$userId/${Uri.encode(username)}"

    const val LIST_DETAIL = "list/{listId}/{listName}"
    fun listDetail(listId: Int, name: String) = "list/$listId/${Uri.encode(name)}"

    const val PEOPLE = "people/{userId}/{mode}"     // mode = "followers" ou "following"
    fun people(userId: Int, mode: String) = "people/$userId/$mode"
}
