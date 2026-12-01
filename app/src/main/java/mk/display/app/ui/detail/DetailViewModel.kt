package mk.display.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mk.display.app.data.TvRepository
import mk.display.app.data.remote.TvDto
import retrofit2.HttpException

data class DetailState(
    val tv: TvDto? = null,
    val loading: Boolean = true,
    val fromCache: Boolean = false,
    val error: DetailError? = null,
    val isSaved: Boolean = false,
)

enum class DetailError { NETWORK, NOT_FOUND, GENERIC }

class DetailViewModel(
    private val repository: TvRepository,
    private val brand: String,
    private val model: String,
) : ViewModel() {

    private val _state = MutableStateFlow(DetailState())
    val state: StateFlow<DetailState> = _state.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            repository.savedIds().collect { ids ->
                _state.update { current ->
                    current.copy(isSaved = current.tv?.id?.let { ids.contains(it) } ?: false)
                }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val result = repository.tv(brand, model)
                _state.update {
                    it.copy(tv = result.value, loading = false, fromCache = result.fromCache)
                }
            } catch (http: HttpException) {
                val error = if (http.code() == 404) DetailError.NOT_FOUND else DetailError.GENERIC
                _state.update { it.copy(loading = false, error = error) }
            } catch (io: IOException) {
                _state.update { it.copy(loading = false, error = DetailError.NETWORK) }
            } catch (other: Exception) {
                _state.update { it.copy(loading = false, error = DetailError.GENERIC) }
            }
        }
    }

    fun toggleSaved() {
        val tv = _state.value.tv ?: return
        viewModelScope.launch { repository.toggleSaved(tv) }
    }
}
