package com.example.drunker.data


import android.content.Context
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import com.example.drunker.data.remote.AppJson
import com.example.drunker.data.remote.dto.ContentDto
import java.io.File

class CacheStore(context: Context) {

    private val folder = File(context.filesDir, "cache_offline").apply { mkdirs() }

    fun saveContents(key: String, items: List<ContentDto>) {
        runCatching { File(folder, "$key.json").writeText(AppJson.encodeToString(items)) }
    }

    fun loadContents(key: String): List<ContentDto> = runCatching {
        AppJson.decodeFromString<List<ContentDto>>(File(folder, "$key.json").readText())
    }.getOrDefault(emptyList())
}