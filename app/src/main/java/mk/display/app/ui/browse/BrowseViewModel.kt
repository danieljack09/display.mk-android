package mk.display.app.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mk.display.app.data.TvQuery
import mk.display.app.data.TvRepository
import mk.display.app.data.TvSort
import mk.display.app.data.remote.FiltersDto
import mk.display.app.data.remote.TvDto

data class BrowseState(
    val query: TvQuery = TvQuery(),
    val filters: FiltersDto? = null,
    val items: List<TvDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val hasMore: Boolean = false,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val fromCache: Boolean = false,
    val error: BrowseError? = null,
    val savedIds: Set<String> = emptySet(),
    /* What the filter sheet's button promises for a draft nobody applied yet. */
    val draftTotal: Int? = null,
)

/* Long enough that a word is one request, short enough to feel immediate. */
private const val SEARCH_DEBOUNCE_MS = 300L
private const val PREVIEW_DEBOUNCE_MS = 250L

enum class BrowseError { NETWORK, GENERIC }

class BrowseViewModel(private val repository: TvRepository) : ViewModel() {

    private val _state = MutableStateFlow(BrowseState())
    val state: StateFlow<BrowseState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var searchJob: Job? = null
    private var previewJob: Job? = null

    init {
        viewModelScope.launch {
            repository.savedIds().collect { ids ->
                _state.update { it.copy(savedIds = ids.toSet()) }
            }
        }
        viewModelScope.launch { repository.pruneCache() }
        loadFilters()
        load()
    }

    private fun loadFilters() {
        viewModelScope.launch {
            runCatching { repository.filters() }
                .onSuccess { result -> _state.update { it.copy(filters = result.value) } }
        }
    }

    /** Replaces the list. Cancels an in-flight load so a fast typist gets the last query. */
    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val result = repository.tvs(_state.value.query, page = 1)
                _state.update {
                    it.copy(
                        items = result.value.items,
                        total = result.value.total,
                        page = result.value.page,
                        hasMore = result.value.hasMore,
                        loading = false,
                        fromCache = result.fromCache,
                        error = null,
                    )
                }
            } catch (io: IOException) {
                _state.update { it.copy(loading = false, error = BrowseError.NETWORK) }
            } catch (other: Exception) {
                _state.update { it.copy(loading = false, error = BrowseError.GENERIC) }
            }
        }
    }

    fun loadMore() {
        val current = _state.value
        if (current.loadingMore || current.loading || !current.hasMore) return

        viewModelScope.launch {
            _state.update { it.copy(loadingMore = true) }
            try {
                val result = repository.tvs(current.query, page = current.page + 1)
                _state.update {
                    it.copy(
                        items = it.items + result.value.items,
                        page = result.value.page,
                        hasMore = result.value.hasMore,
                        loadingMore = false,
                    )
                }
            } catch (ignored: Exception) {
                // A failed next page leaves the list as it is; the user can scroll again.
                _state.update { it.copy(loadingMore = false) }
            }
        }
    }

    /**
     * Live search. The text reaches state at once so the field stays
     * responsive, and the request waits for a pause in the typing: load()
     * cancels the one before it, so a fast typist ends up with the last query
     * rather than whichever response happens to land last.
     */
    fun onSearchChange(value: String) {
        _state.update { it.copy(query = it.query.copy(search = value)) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            load()
        }
    }

    /** The keyboard's search key skips the wait. */
    fun onSearchSubmit() {
        searchJob?.cancel()
        load()
    }

    /**
     * The count for a draft the filter sheet is still building. Without it the
     * button showed the total of the list behind the sheet, so it could offer
     * 27 results for a combination that has none. The fetch doubles as a
     * prefetch: applying the draft then comes from cache.
     */
    fun previewFilters(query: TvQuery) {
        previewJob?.cancel()
        /* Drop the previous answer rather than show it against a new draft. */
        _state.update { it.copy(draftTotal = null) }
        previewJob = viewModelScope.launch {
            delay(PREVIEW_DEBOUNCE_MS)
            runCatching { repository.tvs(query, page = 1) }
                .onSuccess { result -> _state.update { it.copy(draftTotal = result.value.total) } }
        }
    }

    /** The sheet is gone: the next one starts from the applied list again. */
    fun endPreview() {
        previewJob?.cancel()
        _state.update { it.copy(draftTotal = null) }
    }

    fun setSort(sort: TvSort) {
        _state.update { it.copy(query = it.query.copy(sort = sort)) }
        load()
    }

    fun applyQuery(query: TvQuery) {
        endPreview()
        _state.update { it.copy(query = query) }
        load()
    }

    fun clearFilters() {
        endPreview()
        _state.update { it.copy(query = it.query.cleared()) }
        load()
    }

    fun toggleSaved(tv: TvDto) {
        viewModelScope.launch { repository.toggleSaved(tv) }
    }
}
