package mk.display.app.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mk.display.app.data.TvRepository
import mk.display.app.data.remote.BudgetAnswer
import mk.display.app.data.remote.BudgetOption
import mk.display.app.data.remote.GamingWishes
import mk.display.app.data.remote.QuizOptions
import mk.display.app.data.remote.RecommendRequest
import mk.display.app.data.remote.RecommendResponse

enum class QuizPhase { INTRO, QUESTIONS, LOADING, RESULTS, FAILED }

data class QuizState(
    val phase: QuizPhase = QuizPhase.INTRO,
    val options: QuizOptions? = null,
    val stepIndex: Int = 0,
    val distance: String? = null,
    val preferredSize: Int? = null,
    val light: String? = null,
    val use: String? = null,
    val priority: String? = null,
    val gaming: GamingWishes = GamingWishes(),
    /** Одговорено е и со „не играм“, па празните желби не значат прескокнато. */
    val noGaming: Boolean = false,
    val budget: BudgetOption? = null,
    val brands: Set<String> = emptySet(),
    val result: RecommendResponse? = null,
    val networkError: Boolean = false,
) {
    val step: QuizStep get() = QuizStep.entries[stepIndex]
    val isLastStep: Boolean get() = stepIndex == QuizStep.entries.lastIndex

    /*
     * Големината и брендовите носат свој одговор за „нема значење“, па таму
     * празното е избор и се оди натаму. Останатите прашања бараат допир:
     * инаку препораката се прави од претпоставки што никој не ги кажал.
     */
    val canAdvance: Boolean
        get() = when (step) {
            QuizStep.SIZE, QuizStep.BRANDS -> true
            QuizStep.DISTANCE -> distance != null
            QuizStep.LIGHT -> light != null
            QuizStep.USE -> use != null
            QuizStep.PRIORITY -> priority != null
            QuizStep.GAMING -> noGaming || gaming.hz120 || gaming.vrr || gaming.allm
            QuizStep.BUDGET -> budget != null
        }
}

class QuizViewModel(private val repository: TvRepository) : ViewModel() {

    private val _state = MutableStateFlow(QuizState())
    val state: StateFlow<QuizState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { repository.quizOptions() }
                .onSuccess { result -> _state.update { it.copy(options = result.value) } }
        }
    }

    fun start() = _state.update { it.copy(phase = QuizPhase.QUESTIONS, stepIndex = 0) }

    fun back() {
        val current = _state.value
        if (current.stepIndex == 0) {
            _state.update { it.copy(phase = QuizPhase.INTRO) }
        } else {
            _state.update { it.copy(stepIndex = it.stepIndex - 1) }
        }
    }

    /**
     * Чекорот мора да е одговорен; canAdvance кажува кои прашања носат свој
     * одговор за „нема значење“ и затоа поминуваат празни.
     */
    fun next() {
        val current = _state.value
        if (!current.canAdvance) return
        if (current.isLastStep) submit() else _state.update { it.copy(stepIndex = it.stepIndex + 1) }
    }

    fun setDistance(id: String?) = _state.update { it.copy(distance = id) }
    fun setSize(size: Int?) = _state.update { it.copy(preferredSize = size) }
    fun setLight(id: String?) = _state.update { it.copy(light = id) }
    fun setUse(id: String?) = _state.update { it.copy(use = id) }
    fun setPriority(id: String?) = _state.update { it.copy(priority = id) }
    fun setBudget(option: BudgetOption?) = _state.update { it.copy(budget = option) }

    /** Желбите и „не играм“ се исклучуваат меѓусебно. */
    fun setGaming(wishes: GamingWishes) =
        _state.update { it.copy(gaming = wishes, noGaming = false) }

    fun toggleNoGaming() = _state.update {
        if (it.noGaming) it.copy(noGaming = false)
        else it.copy(noGaming = true, gaming = GamingWishes())
    }

    fun toggleBrand(brand: String) = _state.update { current ->
        current.copy(
            brands = if (current.brands.contains(brand)) current.brands - brand
            else current.brands + brand
        )
    }

    fun clearBrands() = _state.update { it.copy(brands = emptySet()) }

    fun submit() {
        val current = _state.value

        viewModelScope.launch {
            _state.update { it.copy(phase = QuizPhase.LOADING, networkError = false) }
            try {
                val response = repository.recommend(
                    RecommendRequest(
                        distance = current.distance,
                        light = current.light,
                        use = current.use,
                        priority = current.priority,
                        preferredSize = current.preferredSize,
                        budget = current.budget?.let { option ->
                            BudgetAnswer(
                                id = option.id,
                                min = option.min,
                                // No upper bound means "no limit" to the server too.
                                max = option.max ?: Int.MAX_VALUE,
                            )
                        },
                        brands = current.brands.toList(),
                        gamingWishes = current.gaming,
                    )
                )
                _state.update { it.copy(phase = QuizPhase.RESULTS, result = response) }
            } catch (io: IOException) {
                _state.update { it.copy(phase = QuizPhase.FAILED, networkError = true) }
            } catch (other: Exception) {
                _state.update { it.copy(phase = QuizPhase.FAILED) }
            }
        }
    }

    fun restart() {
        val options = _state.value.options
        _state.value = QuizState(options = options)
    }
}
