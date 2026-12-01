package mk.display.app.ui.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import mk.display.app.R
import mk.display.app.data.TvSort
import mk.display.app.ui.LocalCompareStore
import mk.display.app.ui.components.EmptyState
import mk.display.app.ui.components.ErrorState
import mk.display.app.ui.components.LoadingState
import mk.display.app.ui.components.OfflineNotice
import mk.display.app.ui.components.TvCard
import mk.display.app.ui.repositoryViewModel
import mk.display.app.ui.theme.InkMuted

@OptIn(ExperimentalMaterial3Api::class, kotlinx.coroutines.FlowPreview::class)
@Composable
fun BrowseScreen(onOpenTv: (brand: String, model: String) -> Unit) {
    val viewModel = repositoryViewModel("browse") { BrowseViewModel(it) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val compareStore = LocalCompareStore.current

    val gridState = rememberLazyGridState()
    val keyboard = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showFilters by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val compareFullMessage = stringResource(R.string.compare_full)
    val scope = rememberCoroutineScope()

    /*
     * The next page loads when the user is four rows from the end, rather than
     * at the very end, so the grid does not stutter while scrolling.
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

            OutlinedTextField(
                value = state.query.search.orEmpty(),
                onValueChange = viewModel::onSearchChange,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (!state.query.search.isNullOrEmpty()) {
                        IconButton(onClick = {
                            viewModel.onSearchChange("")
                            viewModel.onSearchSubmit()
                        }) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.search_clear),
                            )
                        }
                    }
                },
                singleLine = true,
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
                Text(
                    text = stringResource(R.string.results_count, state.total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                )

                Row {
                    TextButton(onClick = { showFilters = true }) {
                        Icon(Icons.Outlined.FilterList, contentDescription = null)
                        Text(
                            text = if (state.query.activeFilterCount > 0) {
                                stringResource(R.string.filters_active, state.query.activeFilterCount)
                            } else {
                                stringResource(R.string.filters)
                            },
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }

                    Box {
                        TextButton(onClick = { showSort = true }) {
                            Icon(Icons.Outlined.SwapVert, contentDescription = null)
                            Text(
                                text = stringResource(sortLabel(state.query.sort)),
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                        DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                            TvSort.entries.forEach { sort ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(sortLabel(sort))) },
                                    onClick = {
                                        showSort = false
                                        viewModel.setSort(sort)
                                    },
                                )
                            }
                        }
                    }
                }
            }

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
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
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
                        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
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
        ) { data -> Snackbar(snackbarData = data) }
    }

    if (showFilters && state.filters != null) {
        ModalBottomSheet(
            onDismissRequest = { showFilters = false },
            sheetState = sheetState,
        ) {
            FilterSheet(
                filters = state.filters!!,
                initial = state.query,
                resultCount = state.total,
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
