package mk.display.app.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mk.display.app.data.TvRepository
import mk.display.app.data.remote.TvDto

class SavedViewModel(private val repository: TvRepository) : ViewModel() {

    /*
     * Each saved row holds the TV's JSON as it was when saved, so the list
     * renders with no network at all. Prices can go stale; opening the TV
     * fetches it again.
     */
    val tvs: StateFlow<List<TvDto>> = repository.savedTvs()
        .map { rows -> rows.mapNotNull { row -> runCatching { repository.savedTv(row) }.getOrNull() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleSaved(tv: TvDto) {
        viewModelScope.launch { repository.toggleSaved(tv) }
    }
}
