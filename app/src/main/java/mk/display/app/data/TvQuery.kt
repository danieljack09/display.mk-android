package mk.display.app.data

/** The sort values the server accepts, with the label the site uses. */
enum class TvSort(val apiValue: String) {
    NEWEST("newest"),
    OLDEST("oldest"),
    SIZE_SMALL("size-small"),
    SIZE_LARGE("size-large"),
}

/**
 * Everything the browse screen can ask of /api/tvs. The server takes one value
 * per field, not a list, so the filter UI is single-select per group.
 */
data class TvQuery(
    val search: String? = null,
    val brand: String? = null,
    val size: Int? = null,
    val technology: String? = null,
    val minRefreshRate: Int? = null,
    val sort: TvSort = TvSort.NEWEST,
) {
    val activeFilterCount: Int
        get() = listOfNotNull(brand, size, technology, minRefreshRate).size

    fun cleared() = TvQuery(search = search, sort = sort)

    fun cacheKey(): String =
        listOf(search.orEmpty(), brand.orEmpty(), size?.toString().orEmpty(),
            technology.orEmpty(), minRefreshRate?.toString().orEmpty(), sort.apiValue)
            .joinToString("|")
}
