package com.example.drunker.data.repository

import com.example.drunker.data.local.dao.PostDao
import com.example.drunker.data.local.dao.SocialDao
import com.example.drunker.data.local.entity.ListEntity
import com.example.drunker.data.local.entity.PostEntity
import com.example.drunker.data.remote.api.PostApi
import com.example.drunker.data.remote.api.SocialApi
import com.example.drunker.data.remote.dto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SocialRepository (
    private val socialApi: SocialApi,
    private val socialDao: SocialDao
) {
    fun observerList(): Flow<List<ListEntity>> = socialDao.observeLists()

    fun observeListId(id:Int): Flow<ListEntity?> = socialDao.observeListById(id)

    suspend fun createList(name: String): Result<ListEntity> = withContext(Dispatchers.IO) {
        try {
            val created = socialApi.createList(ListRequestDto(name = name)).toEntity()
            socialDao.upsertList(created)
            Result.success(created)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun deleteList(id:Int):Result<Unit> = withContext(Dispatchers.IO){
        try{
            socialApi.deleteList(id)
            socialDao.deleteListById(id)
            Result.success(Unit)
        }catch (e: Exception){
            Result.failure(e)
        }
    }

    suspend fun refresh(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val entities = socialApi.getMyLists().map { it.toEntity() }
            socialDao.upsertLists(entities)
            Result.success(Unit)
        } catch (e: Exception){
            Result.failure(e)
        }
    }

    //addToLIst
    suspend fun addToList(id: Int, contentId: Int, contentTitle: String,
                          contentThumb: String):
            Result<Unit> = withContext(Dispatchers.IO) {
        try{
            socialApi.addToList (
                id, ListItemRequestDto(
                    contentId, contentTitle, contentThumb
                )
            )
            refresh()
            Result.success(Unit)
        } catch(e:Exception){
            Result.failure(e)
        }
    }

    //RemoveFromList
    suspend fun removeFromList(id: Int, contentId: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                socialApi.removeFromList(listId = id, contentId = contentId)
                refresh()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    //getListIems
    suspend fun getListItems(id: Int): Result<List<ListItemDto>> = withContext(Dispatchers.IO) {
        try {
            Result.success(socialApi.getListItems(id))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    //follow
    suspend fun follow(id: Int, username: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            socialApi.follow(userId = id, body = FollowRequestDto(username = username))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    //unfollow
    suspend fun unfollow(userId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            socialApi.unfollow(userId = userId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    //getFollowStats
    suspend fun getFollowStats(id:Int): Result<FollowStatsDto> = withContext(Dispatchers.IO){
        try{
            Result.success(socialApi.getFollowStats(id))
        } catch(e: Exception){
            Result.failure(e)
        }
    }

    //getFollowers
    suspend fun getFollowers(id: Int): Result<List<PersonDto>> = withContext(Dispatchers.IO) {
        try {
            Result.success(socialApi.getFollowers(id))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    //getFollowing
    suspend fun getFollowing(id: Int): Result<List<PersonDto>> = withContext(Dispatchers.IO) {
        try {
            Result.success(socialApi.getFollowing(id))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    //getConversations
    suspend fun getConversations(): Result<List<ConversationDto>> = withContext(Dispatchers.IO) {
        try {
            Result.success(socialApi.getConversations())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    //getChatWith
    suspend fun getChatWith(otherId: Int): Result<List<MessageDto>> = withContext(Dispatchers.IO) {
        try {
            Result.success(socialApi.getChatWith(otherId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    //sendMessage
    suspend fun sendMessage(toId: Int, toName: String, text: String): Result<MessageDto> =
        withContext(Dispatchers.IO) {
            try {
                val msg = socialApi.sendMessage(
                    MessageRequestDto(toId = toId, toName = toName, text = text)
                )
                Result.success(msg)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    //shareContent
    suspend fun shareContent(
        contentId: Int,
        contentTitle: String,
        toId: Int,
        toName: String,
        note: String = ""
    ): Result<ShareDto> = withContext(Dispatchers.IO) {
        try {
            val shared = socialApi.shareContent(
                ShareRequestDto(
                    contentId = contentId,
                    contentTitle = contentTitle,
                    toId = toId,
                    toName = toName,
                    note = note
                )
            )
            Result.success(shared)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    //getReceiveShares
    suspend fun getReceivedShares(): Result<List<ShareDto>> = withContext(Dispatchers.IO) {
        try {
            Result.success(socialApi.getReceivedShares())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

    

private fun InterestListDto.toEntity(): ListEntity = ListEntity(
    id = id,
    name = name,
    itemCount = itemCount,
    date = createdAt
)