package pt.fcup.drunker.data.repository

import pt.fcup.drunker.data.remote.ApiClient
import pt.fcup.drunker.data.remote.ContentDto
import pt.fcup.drunker.data.remote.FollowRequest
import pt.fcup.drunker.data.remote.ListItemRequest
import pt.fcup.drunker.data.remote.ListRequest
import pt.fcup.drunker.data.remote.MessageRequest
import pt.fcup.drunker.data.remote.ShareRequest
import pt.fcup.drunker.data.remote.safeApiCall
import pt.fcup.drunker.data.remote.throwIfError

/** Tudo o que é social: seguir, mensagens, partilhas e listas (fala com o serviço social). */
class SocialRepository(private val api: ApiClient) {

    // ----- seguir -----
    suspend fun follow(userId: Int, username: String) =
        safeApiCall { api.social.follow(userId, FollowRequest(username)).throwIfError() }

    suspend fun unfollow(userId: Int) =
        safeApiCall { api.social.unfollow(userId).throwIfError() }

    suspend fun followStats(userId: Int) = safeApiCall { api.social.followStats(userId) }

    suspend fun followers(userId: Int) = safeApiCall { api.social.followers(userId) }

    suspend fun following(userId: Int) = safeApiCall { api.social.following(userId) }

    // ----- mensagens -----
    suspend fun conversations() = safeApiCall { api.social.conversations() }

    suspend fun chat(otherId: Int) = safeApiCall { api.social.chat(otherId) }

    suspend fun send(toId: Int, toName: String, text: String) =
        safeApiCall { api.social.send(MessageRequest(toId, toName, text)) }

    // ----- partilhas -----
    suspend fun share(content: ContentDto, toId: Int, toName: String, note: String) =
        safeApiCall { api.social.share(ShareRequest(content.id, content.title, toId, toName, note)) }

    // ----- listas de favoritos -----
    suspend fun lists() = safeApiCall { api.social.lists() }

    suspend fun createList(name: String) = safeApiCall { api.social.createList(ListRequest(name)) }

    suspend fun deleteList(listId: Int) =
        safeApiCall { api.social.deleteList(listId).throwIfError() }

    suspend fun listItems(listId: Int) = safeApiCall { api.social.listItems(listId) }

    suspend fun addToList(listId: Int, content: ContentDto) = safeApiCall {
        api.social.addToList(listId, ListItemRequest(content.id, content.title, content.thumbPath))
            .throwIfError()
    }

    suspend fun removeFromList(listId: Int, contentId: Int) =
        safeApiCall { api.social.removeFromList(listId, contentId).throwIfError() }
}
