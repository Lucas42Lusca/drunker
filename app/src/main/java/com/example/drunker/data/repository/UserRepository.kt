package com.example.drunker.data.repository

import com.example.drunker.data.local.SessionDataStore
import com.example.drunker.data.local.dao.UserDao
import com.example.drunker.data.local.entity.UserEntity
import com.example.drunker.data.remote.api.UserApi
import com.example.drunker.data.remote.dto.LoginRequestDto
import com.example.drunker.data.remote.dto.RegisterRequestDto
import com.example.drunker.data.remote.dto.UpdateProfileRequestDto
import com.example.drunker.data.remote.dto.UserDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class UserRepository(
    private val userApi: UserApi,
    private val userDao: UserDao,
    private val sessionDataStore: SessionDataStore
) {

    fun observeUser(userId: Int): Flow<UserEntity?> = userDao.observeById(userId)
    fun searchUsersLocal(query: String): Flow<List<UserEntity>> = userDao.searchByUsername(query)

    suspend fun login(username: String, password: String): Result<UserEntity> =
        withContext(Dispatchers.IO) {
            try {
                val response = userApi.login(LoginRequestDto(username = username, password = password))
                val entity = response.user.toEntity()
                //Save user for CurrentSession
                sessionDataStore.saveSession(
                    token = response.token,
                    userId = response.user.id,
                    username = response.user.username
                )
                userDao.upsert(entity)
                Result.success(entity)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun register(username: String,  password: String,
        description: String = ""
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        try {
            val response = userApi.register(
                RegisterRequestDto(
                    username = username,
                    password = password,
                    description = description
                )
            )
            val entity = response.user.toEntity()
            sessionDataStore.saveSession(
                token = response.token,
                userId = response.user.id,
                username = response.user.username
            )
            userDao.upsert(entity)
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout() {
        withContext(Dispatchers.IO) {
            sessionDataStore.clearSession()
        }
    }

    suspend fun refreshUser(userId: Int): Result<UserEntity> = withContext(Dispatchers.IO) {
        try {
            val entity = userApi.getUser(userId).toEntity()
            userDao.upsert(entity)
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchUsersRemote(query: String = ""): Result<List<UserEntity>> =
        withContext(Dispatchers.IO) {
            try {
                val users = userApi.searchUsers(query).map { it.toEntity() }
                userDao.upsertAll(users)
                Result.success(users)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun updateProfile(userId: Int, description: String): Result<UserEntity> =
        withContext(Dispatchers.IO) {
            try {
                val updated = userApi.updateProfile(
                    userId = userId,
                    body = UpdateProfileRequestDto(description = description)
                ).toEntity()
                userDao.upsert(updated)
                Result.success(updated)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}

fun UserDto.toEntity(): UserEntity = UserEntity(
    id = id,
    username = username,
    description = description,
    date = date
)