package mk.display.app.ui.articles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mk.display.app.data.TvRepository
import mk.display.app.data.remote.ArticleSection
import mk.display.app.data.remote.ArticleSummary

data class ArticlesState(
    val section: ArticleSection = ArticleSection.NOVOSTI,
    val items: List<ArticleSummary> = emptyList(),
    val loading: Boolean = true,
    val fromCache: Boolean = false,
    val networkError: Boolean = false,
    val failed: Boolean = false,
)

class ArticlesViewModel(private val repository: TvRepository) : ViewModel() {

    private val _state = MutableStateFlow(ArticlesState())
    val state: StateFlow<ArticlesState> = _state.asStateFlow()

    /** Each section's list, kept so switching tabs does not refetch. */
    private val loaded = mutableMapOf<ArticleSection, List<ArticleSummary>>()

    init {
        load(ArticleSection.NOVOSTI)
    }

    fun setSection(section: ArticleSection) {
        if (_state.value.section == section) return

        val cached = loaded[section]
        if (cached != null) {
            _state.update { it.copy(section = section, items = cached, loading = false) }
        } else {
            _state.update { it.copy(section = section, items = emptyList()) }
            load(section)
        }
    }

    fun load(section: ArticleSection = _state.value.section) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, failed = false, networkError = false) }
            try {
                val result = repository.articles(section)
                loaded[section] = result.value.items
                _state.update { current ->
                    // The user may have switched tabs while this was in flight.
                    if (current.section != section) current
                    else current.copy(
                        items = result.value.items,
                        loading = false,
                        fromCache = result.fromCache,
                    )
                }
            } catch (io: IOException) {
                _state.update { it.copy(loading = false, failed = true, networkError = true) }
            } catch (other: Exception) {
                _state.update { it.copy(loading = false, failed = true) }
            }
        }
    }
}
