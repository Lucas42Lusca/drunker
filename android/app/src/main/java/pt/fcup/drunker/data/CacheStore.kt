package pt.fcup.drunker.data

import android.content.Context
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import pt.fcup.drunker.data.remote.AppJson
import pt.fcup.drunker.data.remote.ContentDto
import java.io.File

/**
 * Cache offline: guarda a última lista de conteúdos que veio do servidor num ficheiro JSON.
 * Sem Internet, a app mostra o que está aqui. (As imagens ficam na cache do Coil.)
 * Chamar SEMPRE fora da main thread (Dispatchers.IO): ler/escrever ficheiros demora.
 */
class CacheStore(context: Context) {

    private val folder = File(context.filesDir, "cache_offline").apply { mkdirs() }

    fun saveContents(key: String, items: List<ContentDto>) {
        runCatching { File(folder, "$key.json").writeText(AppJson.encodeToString(items)) }
    }

    fun loadContents(key: String): List<ContentDto> = runCatching {
        AppJson.decodeFromString<List<ContentDto>>(File(folder, "$key.json").readText())
    }.getOrDefault(emptyList())
}
