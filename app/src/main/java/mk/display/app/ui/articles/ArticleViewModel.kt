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
import mk.display.app.data.remote.Article
import mk.display.app.data.remote.ArticleSection
import retrofit2.HttpException

data class ArticleState(
    val article: Article? = null,
    val loading: Boolean = true,
    val fromCache: Boolean = false,
    val notFound: Boolean = false,
    val networkError: Boolean = false,
    val failed: Boolean = false,
)

class ArticleViewModel(
    private val repository: TvRepository,
    private val section: ArticleSection,
    private val slug: String,
) : ViewModel() {

    private val _state = MutableStateFlow(ArticleState())
    val state: StateFlow<ArticleState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, failed = false, notFound = false) }
            try {
                val result = repository.article(section, slug)
                _state.update {
                    it.copy(article = result.value, loading = false, fromCache = result.fromCache)
                }
            } catch (http: HttpException) {
                /*
                 * A 404 here is not only a wrong slug: the server hides an
                 * article whose publish date has not arrived, so a link shared
                 * early lands on this too.
                 */
                _state.update {
                    if (http.code() == 404) it.copy(loading = false, notFound = true)
                    else it.copy(loading = false, failed = true)
                }
            } catch (io: IOException) {
                _state.update { it.copy(loading = false, failed = true, networkError = true) }
            } catch (other: Exception) {
                _state.update { it.copy(loading = false, failed = true) }
            }
        }
    }
}
