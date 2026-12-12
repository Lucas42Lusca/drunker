package com.example.drunker.data.repository

import com.example.drunker.data.local.dao.PostDao
import com.example.drunker.data.local.entity.PostEntity
import com.example.drunker.data.remote.api.PostApi
import com.example.drunker.data.remote.dto.PostDto
import com.example.drunker.data.remote.dto.RatingRequestDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class PostRepository(
    private val postApi: PostApi,
    private val postDao: PostDao
) {

    fun observePosts(): Flow<List<PostEntity>> = postDao.observeAll()

    fun observePost(postId: Int): Flow<PostEntity?> = postDao.observeById(postId)

    suspend fun refreshPosts(
        query: String = "",
        tag: String? = null,
        userId: Int? = null,
        sort: String = "recent"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val remotePosts = postApi.getPosts(
                query = query,
                tag = tag,
                userId = userId,
                sort = sort
            )
            val entities = remotePosts.map { it.toEntity() }
            postDao.upsertAll(entities)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ratePost(postId: Int, rate: Int): Result<PostEntity> = withContext(Dispatchers.IO) {
        try {
            val updatedEntity = postApi.ratePost(postId, RatingRequestDto(rate)).toEntity()
            postDao.upsert(updatedEntity)
            Result.success(updatedEntity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

private fun PostDto.toEntity(): PostEntity = PostEntity(
    id = id,
    userId = userId,
    userName = userName,
    tag = tag,
    description = description,
    origin = origin,
    image = image,
    thumb = thumb,
    latitude = latitude,
    longitude = longitude,
    tilt = tilt,
    view = view,
    date = date,
    avgRating = avgRating,
    ratingCount = ratingCount,
    commentCount = commentCount,
    myRating = myRating
)