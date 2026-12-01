package mk.display.app.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface DisplayMkApi {

    @GET("api/filters")
    suspend fun filters(): FiltersDto

    @GET("api/tvs")
    suspend fun tvs(
        @Query("search") search: String? = null,
        @Query("brand") brand: String? = null,
        @Query("size") size: Int? = null,
        @Query("technology") technology: String? = null,
        @Query("refreshRate") refreshRate: Int? = null,
        @Query("sort") sort: String = "newest",
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 24,
    ): TvPage

    /* Brand and model are path segments on the server, lowercased there too.
       Philips models contain "/", so they must stay encoded. */
    @GET("api/tvs/{brand}/{model}")
    suspend fun tv(
        @Path("brand") brand: String,
        @Path("model", encoded = false) model: String,
    ): TvDto

    /** Up to three ids, for the compare screen. */
    @GET("api/tvs/by-id")
    suspend fun byIds(@Query("ids") ids: String): TvListByIds

    @GET("api/articles")
    suspend fun articles(
        @Query("section") section: String,
        @Query("page") page: Int? = null,
        @Query("limit") limit: Int? = null,
    ): ArticleListDto

    @GET("api/articles/{section}/{slug}")
    suspend fun article(
        @Path("section") section: String,
        @Path("slug") slug: String,
    ): Article

    @GET("api/quiz-options")
    suspend fun quizOptions(): QuizOptions

    @POST("api/recommend")
    suspend fun recommend(@Body request: RecommendRequest): RecommendResponse
}
