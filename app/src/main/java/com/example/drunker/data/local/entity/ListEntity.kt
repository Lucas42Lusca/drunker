package com.example.drunker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lists")
data class ListEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val itemCount: Int,
    val date: String
)