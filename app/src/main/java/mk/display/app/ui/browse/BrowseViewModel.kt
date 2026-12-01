package mk.display.app.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.Job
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
)

enum class BrowseError { NETWORK, GENERIC }

class BrowseViewModel(private val repository: TvRepository) : ViewModel() {

    private val _state = MutableStateFlow(BrowseState())
    val state: StateFlow<BrowseState> = _state.asStateFlow()

    private var loadJob: Job? = null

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

    fun onSearchChange(value: String) {
        _state.update { it.copy(query = it.query.copy(search = value)) }
    }

    fun onSearchSubmit() = load()

    fun setSort(sort: TvSort) {
        _state.update { it.copy(query = it.query.copy(sort = sort)) }
        load()
    }

    fun applyQuery(query: TvQuery) {
        _state.update { it.copy(query = query) }
        load()
    }

    fun clearFilters() {
        _state.update { it.copy(query = it.query.cleared()) }
        load()
    }

    fun toggleSaved(tv: TvDto) {
        viewModelScope.launch { repository.toggleSaved(tv) }
    }
}
