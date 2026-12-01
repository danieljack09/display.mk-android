package mk.display.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import mk.display.app.data.local.CacheDao
import mk.display.app.data.local.CachedResponse
import mk.display.app.data.local.SavedTv
import mk.display.app.data.local.SavedTvDao
import mk.display.app.data.remote.Article
import mk.display.app.data.remote.ArticleListDto
import mk.display.app.data.remote.ArticleSection
import mk.display.app.data.remote.DisplayMkApi
import mk.display.app.data.remote.FiltersDto
import mk.display.app.data.remote.Network
import mk.display.app.data.remote.QuizOptions
import mk.display.app.data.remote.RecommendRequest
import mk.display.app.data.remote.RecommendResponse
import mk.display.app.data.remote.TvDto
import mk.display.app.data.remote.TvPage

/** Where a value came from, so the UI can say "offline, this is the last copy". */
data class Fetched<T>(val value: T, val fromCache: Boolean)

class TvRepository(
    private val api: DisplayMkApi,
    private val cache: CacheDao,
    private val saved: SavedTvDao,
    private val json: Json = Network.json,
) {

    /*
     * Network first, cache as the fallback. The other way round would show a
     * stale price, and a price is the one thing on this site that must be
     * right. When the network fails and nothing is cached, the error is
     * rethrown so the screen can offer a retry.
     */
    private suspend inline fun <reified T> fresh(
        key: String,
        crossinline load: suspend () -> T,
    ): Fetched<T> {
        return try {
            val value = load()
            cache.put(CachedResponse(key, json.encodeToString(value), System.currentTimeMillis()))
            Fetched(value, fromCache = false)
        } catch (networkError: Exception) {
            val cached = cache.get(key)
                ?: throw networkError
            Fetched(json.decodeFromString<T>(cached.json), fromCache = true)
        }
    }

    suspend fun filters(): Fetched<FiltersDto> = fresh("filters") { api.filters() }

    suspend fun tvs(query: TvQuery, page: Int): Fetched<TvPage> =
        fresh("tvs:${query.cacheKey()}:p$page") {
            api.tvs(
                search = query.search?.takeIf { it.isNotBlank() },
                brand = query.brand,
                size = query.size,
                technology = query.technology,
                refreshRate = query.minRefreshRate,
                sort = query.sort.apiValue,
                page = page,
                limit = PAGE_SIZE,
            )
        }

    suspend fun tv(brand: String, model: String): Fetched<TvDto> =
        fresh("tv:${brand.lowercase()}/${model.lowercase()}") { api.tv(brand, model) }

    suspend fun byIds(ids: List<String>): List<TvDto> =
        if (ids.isEmpty()) emptyList() else api.byIds(ids.joinToString(",")).items

    suspend fun quizOptions(): Fetched<QuizOptions> = fresh("quiz-options") { api.quizOptions() }

    suspend fun articles(section: ArticleSection): Fetched<ArticleListDto> =
        fresh("articles:${section.apiValue}") { api.articles(section.apiValue) }

    suspend fun article(section: ArticleSection, slug: String): Fetched<Article> =
        fresh("article:${section.apiValue}/$slug") { api.article(section.apiValue, slug) }

    suspend fun recommend(request: RecommendRequest): RecommendResponse = api.recommend(request)

    /* ---- saved TVs, on the device only: no account, nothing leaves the phone ---- */

    fun savedTvs(): Flow<List<SavedTv>> = saved.all()

    fun savedIds(): Flow<List<String>> = saved.savedIds()

    fun savedTv(row: SavedTv): TvDto = json.decodeFromString(row.json)

    suspend fun toggleSaved(tv: TvDto): Boolean {
        return if (saved.count(tv.id) > 0) {
            saved.remove(tv.id)
            false
        } else {
            saved.save(
                SavedTv(
                    id = tv.id,
                    brand = tv.brand,
                    model = tv.model,
                    json = json.encodeToString(tv),
                    savedAt = System.currentTimeMillis(),
                )
            )
            true
        }
    }

    suspend fun pruneCache() {
        cache.deleteOlderThan(System.currentTimeMillis() - CACHE_TTL_MS)
    }

    companion object {
        const val PAGE_SIZE = 24
        private const val CACHE_TTL_MS = 7L * 24 * 60 * 60 * 1000
    }
}
