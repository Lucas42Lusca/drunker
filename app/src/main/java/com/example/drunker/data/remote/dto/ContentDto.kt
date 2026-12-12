package com.example.drunker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ContentDto(
    val id: Int,
    val authorId: Int,
    val authorName: String,
    val title: String,
    val description: String,
    val category: String,
    val source: String,
    val imagePath: String,
    val thumbPath: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val tilt: Double? = null,
    val views: Int,
    val createdAt: String,
    val avgRating: Double,
    val ratingCount: Int,
    val commentCount: Int,
    val myRating: Int? = null,
)

@Serializable
data class CommentDto(
    val id: Int,
    val contentId: Int,
    val authorId: Int,
    val authorName: String,
    val text: String,
    val createdAt: String,
)

@Serializable
data class CommentRequest(val text: String)

@Serializable
data class RatingRequest(val stars: Int)

@Serializable
data class ViewsResponse(val views: Int)

@Serializable
data class ContentStatDto(
    val id: Int,
    val title: String,
    val thumbPath: String,
    val views: Int,
    val commentCount: Int,
    val ratingCount: Int,
    val avgRating: Double,
    val createdAt: String,
)

@Serializable
data class StatsDto(
    val totalContents: Int,
    val totalViews: Int,
    val totalComments: Int,
    val totalRatings: Int,
    val avgRating: Double,
    val histogram: List<Int>,
    val byCategory: Map<String, Int>,
    val contents: List<ContentStatDto>,
)