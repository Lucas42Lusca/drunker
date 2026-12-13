package pt.fcup.drunker.data.repository

import pt.fcup.drunker.data.SessionManager
import pt.fcup.drunker.data.remote.ApiClient
import pt.fcup.drunker.data.remote.LoginRequest
import pt.fcup.drunker.data.remote.ProfileUpdateRequest
import pt.fcup.drunker.data.remote.RegisterRequest
import pt.fcup.drunker.data.remote.UserDto
import pt.fcup.drunker.data.remote.safeApiCall

/** Tudo o que tem a ver com contas e perfis (fala com o serviço de utilizadores). */
class UserRepository(
    private val api: ApiClient,
    private val session: SessionManager,
) {
    suspend fun login(username: String, password: String): Result<UserDto> =
        safeApiCall { api.users.login(LoginRequest(username, password)) }
            .onSuccess { session.save(it.token, it.user.id, it.user.username) }
            .map { it.user }

    suspend fun register(
        username: String,
        password: String,
        description: String,
        interests: List<String>,
    ): Result<UserDto> =
        safeApiCall { api.users.register(RegisterRequest(username, password, description, interests)) }
            .onSuccess { session.save(it.token, it.user.id, it.user.username) }
            .map { it.user }

    fun logout() = session.clear()

    suspend fun me(): Result<UserDto> = safeApiCall { api.users.me() }

    suspend fun user(id: Int): Result<UserDto> = safeApiCall { api.users.user(id) }

    suspend fun updateProfile(description: String, interests: List<String>): Result<UserDto> =
        safeApiCall { api.users.updateMe(ProfileUpdateRequest(description, interests)) }

    suspend fun search(query: String): Result<List<UserDto>> =
        safeApiCall { api.users.search(query) }
}
