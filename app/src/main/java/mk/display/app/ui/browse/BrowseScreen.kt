package mk.display.app.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import mk.display.app.R
import mk.display.app.data.TvSort
import mk.display.app.ui.LocalCompareStore
import mk.display.app.ui.components.EmptyState
import mk.display.app.ui.components.ErrorState
import mk.display.app.ui.components.LoadingState
import mk.display.app.ui.components.OfflineNotice
import mk.display.app.ui.components.PillButton
import mk.display.app.ui.components.PillSelector
import mk.display.app.ui.components.TvCard
import mk.display.app.ui.repositoryViewModel
import mk.display.app.ui.theme.CanvasDim
import mk.display.app.ui.theme.InkMuted
import mk.display.app.ui.theme.Pill

@OptIn(ExperimentalMaterial3Api::class, kotlinx.coroutines.FlowPreview::class)
@Composable
fun BrowseScreen(onOpenTv: (brand: String, model: String) -> Unit) {
    val viewModel = repositoryViewModel("browse") { BrowseViewModel(it) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val compareStore = LocalCompareStore.current

    val gridState = rememberLazyGridState()
    val keyboard = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showFilters by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val compareFullMessage = stringResource(R.string.compare_full)

    /*
     * The next page loads while the user is still several rows from the end,
     * rather than at the very end, so the grid does not stutter.
     */
    LaunchedEffect(gridState) {
        snapshotFlow {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last to gridState.layoutInfo.totalItemsCount
        }
            .distinctUntilChanged()
            .debounce(80)
            .collect { (last, total) ->
                if (total > 0 && last >= total - 8) viewModel.loadMore()
            }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {

            // A filled pill rather than an outlined box: one less line on screen.
            TextField(
                value = state.query.search.orEmpty(),
                onValueChange = viewModel::onSearchChange,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = InkMuted)
                },
                trailingIcon = {
                    if (!state.query.search.isNullOrEmpty()) {
                        IconButton(onClick = {
                            viewModel.onSearchChange("")
                            viewModel.onSearchSubmit()
                        }) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.search_clear),
                                tint = InkMuted,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = Pill,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = CanvasDim,
                    unfocusedContainerColor = CanvasDim,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    keyboard?.hide()
                    viewModel.onSearchSubmit()
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                PillButton(
                    text = if (state.query.activeFilterCount > 0) {
                        stringResource(R.string.filters_active, state.query.activeFilterCount)
                    } else {
                        stringResource(R.string.filters)
                    },
                    highlighted = state.query.activeFilterCount > 0,
                    onClick = { showFilters = true },
                    leading = {
                        Icon(
                            Icons.Outlined.FilterList,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )

                Text(
                    text = stringResource(R.string.results_count, state.total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                )
            }

            /*
             * Sort is four options, so it is a row of pills rather than a menu:
             * the current one is visible without a tap, and changing it is one
             * tap instead of two.
             */
            PillSelector(
                options = TvSort.entries,
                selected = state.query.sort,
                label = { stringResource(sortLabel(it)) },
                onSelect = viewModel::setSort,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )

            if (state.fromCache) OfflineNotice()

            when {
                state.loading && state.items.isEmpty() -> LoadingState()

                state.error != null && state.items.isEmpty() -> ErrorState(
                    message = stringResource(
                        when (state.error) {
                            BrowseError.NETWORK -> R.string.error_network
                            else -> R.string.error_generic
                        }
                    ),
                    onRetry = viewModel::load,
                )

                state.items.isEmpty() -> EmptyState(
                    message = stringResource(R.string.empty_results),
                    actionLabel = stringResource(R.string.empty_results_action),
                    onAction = viewModel::clearFilters,
                )

                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    state = gridState,
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.items, key = { it.id }) { tv ->
                        TvCard(
                            tv = tv,
                            isSaved = state.savedIds.contains(tv.id),
                            inCompare = compareStore.contains(tv.id),
                            onClick = { onOpenTv(tv.brand, tv.model) },
                            onToggleSaved = { viewModel.toggleSaved(tv) },
                            onToggleCompare = {
                                // Tray holds three; say so instead of ignoring the tap.
                                if (!compareStore.toggle(tv.id)) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(compareFullMessage)
                                    }
                                }
                            },
                        )
                    }

                    if (state.loadingMore) {
                        item(span = { GridItemSpan(2) }) {
                            Box(
                                Modifier.fillMaxWidth().padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        ) { data ->
            Snackbar(snackbarData = data, shape = Pill)
        }
    }

    if (showFilters && state.filters != null) {
        ModalBottomSheet(
            onDismissRequest = {
                showFilters = false
                viewModel.endPreview()
            },
            sheetState = sheetState,
        ) {
            FilterSheet(
                filters = state.filters!!,
                initial = state.query,
                /* The draft's own count, never the list's behind the sheet. */
                resultCount = state.draftTotal,
                onDraftChange = viewModel::previewFilters,
                onApply = { query ->
                    showFilters = false
                    viewModel.applyQuery(query)
                },
                onClear = { viewModel.clearFilters() },
            )
        }
    }
}

private fun sortLabel(sort: TvSort): Int = when (sort) {
    TvSort.NEWEST -> R.string.sort_newest
    TvSort.OLDEST -> R.string.sort_oldest
    TvSort.SIZE_SMALL -> R.string.sort_size_small
    TvSort.SIZE_LARGE -> R.string.sort_size_large
}
