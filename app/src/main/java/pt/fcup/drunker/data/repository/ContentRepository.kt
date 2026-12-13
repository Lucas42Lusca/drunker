package pt.fcup.drunker.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import pt.fcup.drunker.data.CacheStore
import pt.fcup.drunker.data.remote.ApiClient
import pt.fcup.drunker.data.remote.CommentDto
import pt.fcup.drunker.data.remote.CommentRequest
import pt.fcup.drunker.data.remote.ContentDto
import pt.fcup.drunker.data.remote.RatingRequest
import pt.fcup.drunker.data.remote.StatsDto
import pt.fcup.drunker.data.remote.safeApiCall
import pt.fcup.drunker.data.remote.throwIfError

/** As categorias que a app conhece. Usadas se o servidor não responder (degradação graciosa). */
object Categories {
    val DEFAULT = listOf("Cerveja", "Vinho", "Cocktail", "Destilado", "Sem álcool", "Outro")
}

/** Uma publicação nova, ainda no telemóvel, pronta a enviar. */
class NewPublication(
    val title: String,
    val description: String,
    val category: String,
    val source: String,                // "CAMERA" (ao vivo) ou "GALLERY" (dados locais)
    val imageBytes: ByteArray,
    val latitude: Double?,
    val longitude: Double?,
    val tilt: Double?,
)

/** Resultado do feed: os itens + se vieram da cache (sem Internet) + mensagem de aviso. */
data class FeedResult(
    val items: List<ContentDto>,
    val fromCache: Boolean,
    val message: String?,
)

/** O "contrato": o que qualquer repositório de conteúdos tem de saber fazer. */
interface ContentRepository {
    suspend fun categories(): List<String>
    suspend fun feed(personal: Boolean, interests: List<String>, following: List<Int>): FeedResult
    suspend fun search(query: String, category: String?, sort: String): Result<List<ContentDto>>
    suspend fun byAuthor(authorId: Int): Result<List<ContentDto>>
    suspend fun content(id: Int): Result<ContentDto>
    suspend fun registerView(id: Int): Result<Int>
    suspend fun comments(id: Int): Result<List<CommentDto>>
    suspend fun addComment(id: Int, text: String): Result<CommentDto>
    suspend fun rate(id: Int, stars: Int): Result<ContentDto>
    suspend fun publish(publication: NewPublication): Result<ContentDto>
    suspend fun delete(id: Int): Result<Unit>
    suspend fun myStats(): Result<StatsDto>
}

/** A implementação "a sério": fala com o serviço de conteúdos e usa a cache offline. */
class NetworkContentRepository(
    private val api: ApiClient,
    private val cache: CacheStore,
) : ContentRepository {

    override suspend fun categories(): List<String> =
        safeApiCall { api.content.categories() }.getOrDefault(Categories.DEFAULT)

    override suspend fun feed(
        personal: Boolean,
        interests: List<String>,
        following: List<Int>,
    ): FeedResult {
        val cacheKey = if (personal) "feed_pessoal" else "feed_populares"
        val result = safeApiCall {
            if (personal) {
                api.content.feed(interests.joinToString(","), following.joinToString(","))
            } else {
                api.content.list(sort = "popular")
            }
        }
        return result.fold(
            onSuccess = { items ->
                withContext(Dispatchers.IO) { cache.saveContents(cacheKey, items) }
                FeedResult(items, fromCache = false, message = null)
            },
            onFailure = { error ->
                val cached = withContext(Dispatchers.IO) { cache.loadContents(cacheKey) }
                FeedResult(cached, fromCache = true, message = error.message)
            },
        )
    }

    override suspend fun search(query: String, category: String?, sort: String) =
        safeApiCall { api.content.list(query = query.ifBlank { null }, category = category, sort = sort) }

    override suspend fun byAuthor(authorId: Int) =
        safeApiCall { api.content.list(authorId = authorId, sort = "recent") }

    override suspend fun content(id: Int) = safeApiCall { api.content.content(id) }

    override suspend fun registerView(id: Int) = safeApiCall { api.content.registerView(id).views }

    override suspend fun comments(id: Int) = safeApiCall { api.content.comments(id) }

    override suspend fun addComment(id: Int, text: String) =
        safeApiCall { api.content.addComment(id, CommentRequest(text)) }

    override suspend fun rate(id: Int, stars: Int) =
        safeApiCall { api.content.rate(id, RatingRequest(stars)) }

    override suspend fun publish(publication: NewPublication): Result<ContentDto> = safeApiCall {
        val image = MultipartBody.Part.createFormData(
            "image", "foto.jpg",
            publication.imageBytes.toRequestBody("image/jpeg".toMediaType()),
        )
        api.content.publish(
            title = publication.title.asText(),
            description = publication.description.asText(),
            category = publication.category.asText(),
            source = publication.source.asText(),
            latitude = publication.latitude?.toString()?.asText(),
            longitude = publication.longitude?.toString()?.asText(),
            tilt = publication.tilt?.toString()?.asText(),
            image = image,
        )
    }

    override suspend fun delete(id: Int) = safeApiCall { api.content.delete(id).throwIfError() }

    override suspend fun myStats() = safeApiCall { api.content.myStats() }

    private fun String.asText(): RequestBody = toRequestBody("text/plain".toMediaType())
}
