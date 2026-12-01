package mk.display.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import mk.display.app.DisplayMkApplication
import mk.display.app.data.TvRepository

/** Hands the repository to a ViewModel without a DI framework. */
@Suppress("UNCHECKED_CAST")
class RepositoryViewModelFactory(
    private val repository: TvRepository,
    private val create: (TvRepository) -> ViewModel,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T = create(repository) as T
}

@Composable
fun rememberRepository(): TvRepository {
    val context = LocalContext.current
    return (context.applicationContext as DisplayMkApplication).repository
}

@Composable
inline fun <reified VM : ViewModel> repositoryViewModel(
    key: String? = null,
    noinline create: (TvRepository) -> VM,
): VM {
    val repository = rememberRepository()
    return viewModel(key = key, factory = RepositoryViewModelFactory(repository) { create(it) })
}
