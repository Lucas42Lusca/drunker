package com.example.drunker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val id: Int,
    val userId: Int,
    val userName: String,
    val tag: String,
    val description: String,
    val origin: String,
    val image: String,
    val thumb: String,
    val latitude: Double?,
    val longitude: Double?,
    val tilt: Double?,
    val view: Int,
    val date: String,
    val avgRating: Double,
    val ratingCount: Int,
    val commentCount: Int,
    val myRating: Int?
)
