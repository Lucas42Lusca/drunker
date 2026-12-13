package pt.fcup.drunker

import pt.fcup.drunker.data.remote.ApiError
import pt.fcup.drunker.data.remote.CommentDto
import pt.fcup.drunker.data.remote.ContentDto
import pt.fcup.drunker.data.remote.StatsDto
import pt.fcup.drunker.data.repository.Categories
import pt.fcup.drunker.data.repository.ContentRepository
import pt.fcup.drunker.data.repository.FeedResult
import pt.fcup.drunker.data.repository.NewPublication

/**
 * Um repositório "de mentira" para testes: não usa rede, devolve dados que nós controlamos.
 * Funciona porque os ViewModels dependem da INTERFACE ContentRepository, não da classe real.
 */
class FakeContentRepository(
    private val stats: StatsDto? = null,
    private val failWith: String? = null,
) : ContentRepository {

    private fun <T> answer(value: T): Result<T> =
        if (failWith != null) Result.failure(ApiError(failWith)) else Result.success(value)

    override suspend fun categories() = Categories.DEFAULT
    override suspend fun feed(personal: Boolean, interests: List<String>, following: List<Int>) =
        FeedResult(emptyList(), fromCache = false, message = null)
    override suspend fun search(query: String, category: String?, sort: String) = answer(emptyList<ContentDto>())
    override suspend fun byAuthor(authorId: Int) = answer(emptyList<ContentDto>())
    override suspend fun content(id: Int) = answer(sampleContent(id))
    override suspend fun registerView(id: Int) = answer(1)
    override suspend fun comments(id: Int) = answer(emptyList<CommentDto>())
    override suspend fun addComment(id: Int, text: String) =
        answer(CommentDto(1, id, 1, "ana", text, "2026-12-03T10:00:00+00:00"))
    override suspend fun rate(id: Int, stars: Int) = answer(sampleContent(id))
    override suspend fun publish(publication: NewPublication) = answer(sampleContent(99))
    override suspend fun delete(id: Int) = answer(Unit)
    override suspend fun myStats(): Result<StatsDto> =
        if (failWith != null) Result.failure(ApiError(failWith)) else Result.success(checkNotNull(stats))
}

fun sampleContent(id: Int, category: String = "Cerveja") = ContentDto(
    id = id, authorId = 1, authorName = "ana", title = "Título $id", description = "",
    category = category, source = "CAMERA", imagePath = "media/a.jpg", thumbPath = "media/a_t.jpg",
    views = 0, createdAt = "2026-12-03T10:00:00+00:00", avgRating = 0.0, ratingCount = 0, commentCount = 0,
)
