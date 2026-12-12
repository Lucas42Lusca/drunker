package com.example.drunker.ui.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {

    @Serializable
    data object Login : AppRoute

    @Serializable
    data object Register : AppRoute

    @Serializable
    data object Feed : AppRoute

    @Serializable
    data object CreatePost : AppRoute

    @Serializable
    data class PostDetail(val postId: String) : AppRoute

    @Serializable
    data class Profile(val userId: String? = null) : AppRoute

    @Serializable
    data object SocialAlerts : AppRoute
}