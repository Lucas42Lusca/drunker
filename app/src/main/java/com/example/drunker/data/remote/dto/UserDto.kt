package com.example.drunker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    val id: Int,
    val username: String,
    val description: String,
    val date: String
)

@Serializable
data class LoginRequestDto(
    val username: String,
    val password: String
)

@Serializable
data class RegisterRequestDto(
    val username: String,
    val password: String,
    val description: String = ""
)

@Serializable
data class LoginResponseDto(
    val token: String,
    val user: UserDto
)

@Serializable
data class UpdateProfileRequestDto(
    val description: String
)
