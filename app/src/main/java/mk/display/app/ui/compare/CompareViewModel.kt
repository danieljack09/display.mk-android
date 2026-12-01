package mk.display.app.ui.compare

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mk.display.app.data.TvRepository
import mk.display.app.data.remote.TvDto

data class CompareState(
    val tvs: List<TvDto> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false,
    val onlyDifferences: Boolean = false,
)

class CompareViewModel(private val repository: TvRepository) : ViewModel() {

    private val _state = MutableStateFlow(CompareState())
    val state: StateFlow<CompareState> = _state.asStateFlow()

    private var loadedIds: List<String> = emptyList()

    /** Called whenever the tray changes; skips the request when nothing moved. */
    fun sync(ids: List<String>) {
        if (ids == loadedIds) return
        loadedIds = ids

        if (ids.isEmpty()) {
            _state.update { it.copy(tvs = emptyList(), loading = false, failed = false) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(loading = true, failed = false) }
            try {
                val tvs = repository.byIds(ids)
                // Keep the order the user added them in, not the server's.
                val ordered = ids.mapNotNull { id -> tvs.firstOrNull { it.id == id } }
                _state.update { it.copy(tvs = ordered, loading = false) }
            } catch (error: Exception) {
                _state.update { it.copy(loading = false, failed = true) }
            }
        }
    }

    fun toggleOnlyDifferences() {
        _state.update { it.copy(onlyDifferences = !it.onlyDifferences) }
    }
}
