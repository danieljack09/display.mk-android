package mk.display.app.ui.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mk.display.app.R
import mk.display.app.ui.LocalCompareStore
import mk.display.app.ui.components.EmptyState
import mk.display.app.ui.components.TvCard
import mk.display.app.ui.repositoryViewModel

/**
 * Saved TVs live only on the phone, in the app's own database. There is no
 * account, so nothing here leaves the device.
 */
@Composable
fun SavedScreen(
    onOpenTv: (brand: String, model: String) -> Unit,
    onBrowse: () -> Unit,
) {
    val viewModel = repositoryViewModel("saved") { SavedViewModel(it) }
    val tvs by viewModel.tvs.collectAsStateWithLifecycle()
    val compareStore = LocalCompareStore.current

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(
            text = stringResource(R.string.nav_favorites),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 8.dp),
        )

        if (tvs.isEmpty()) {
            EmptyState(
                message = stringResource(R.string.favorites_empty),
                actionLabel = stringResource(R.string.favorites_empty_action),
                onAction = onBrowse,
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(tvs, key = { it.id }) { tv ->
                    TvCard(
                        tv = tv,
                        isSaved = true,
                        inCompare = compareStore.contains(tv.id),
                        onClick = { onOpenTv(tv.brand, tv.model) },
                        onToggleSaved = { viewModel.toggleSaved(tv) },
                        onToggleCompare = { compareStore.toggle(tv.id) },
                    )
                }
            }
        }
    }
}
