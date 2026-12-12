package com.example.drunker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PostDto(
    val id: Int,
    @SerialName("user_id") val userId: Int,
    @SerialName("user_name") val userName: String,
    val tag: String,
    val description: String,
    val origin: String,
    val image: String,
    val thumb: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val tilt: Double? = null,
    val view: Int = 0,
    val date: String,
    @SerialName("avg_rating") val avgRating: Double = 0.0,
    @SerialName("rating_count") val ratingCount: Int = 0,
    @SerialName("comment_count") val commentCount: Int = 0,
    @SerialName("my_rating") val myRating: Int? = null

)

@Serializable
data class CommentDto(
    val id: Int,
    @SerialName("post_id") val postId: Int,
    @SerialName("user_id") val userId: Int,
    @SerialName("user_name") val userName: String,
    val text: String,
    val date: String
)

@Serializable
data class CommentRequestDto(
    val text: String
)

@Serializable
data class RatingRequestDto(
    val rate: Int
)