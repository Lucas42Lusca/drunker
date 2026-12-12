package com.example.drunker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    val id: Int,
    val username: String,
    val description: String = "",
    val interests: List<String> = emptyList(),
    val createdAt: String = "",
)

@Serializable
data class AuthResponse(val token: String, val user: UserDto)

@Serializable
data class RegisterRequest(
    val username: String,
    val password: String,
    val description: String,
    val interests: List<String>,
)

@Serializable
data class LoginRequest(val username: String, val password: String)

@Serializable
data class ProfileUpdateRequest(val description: String, val interests: List<String>)