package mk.display.app.ui.compare

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import mk.display.app.R
import mk.display.app.data.remote.Network
import mk.display.app.ui.LocalCompareStore
import mk.display.app.ui.components.EmptyState
import mk.display.app.ui.components.ErrorState
import mk.display.app.ui.components.LoadingState
import mk.display.app.ui.detail.specGroups
import mk.display.app.ui.repositoryViewModel
import mk.display.app.ui.theme.CanvasDim
import mk.display.app.ui.theme.Hairline
import mk.display.app.ui.theme.Indigo
import mk.display.app.ui.theme.IndigoSurface
import mk.display.app.ui.theme.InkMuted
import mk.display.app.ui.theme.Pill
import mk.display.app.ui.theme.PlateShape
import mk.display.app.util.formatPrice

private val MIN_COLUMN_WIDTH = 120.dp
private val MAX_COLUMN_WIDTH = 180.dp
private val LABEL_WIDTH = 132.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompareScreen(onOpenTv: (brand: String, model: String) -> Unit) {
    val viewModel = repositoryViewModel("compare") { CompareViewModel(it) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val compareStore = LocalCompareStore.current
    val context = LocalContext.current

    LaunchedEffect(compareStore) {
        snapshotFlow { compareStore.ids.toList() }.collect { viewModel.sync(it) }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.compare_title),
                style = MaterialTheme.typography.titleLarge,
            )
            if (state.tvs.isNotEmpty()) {
                TextButton(onClick = { compareStore.clear() }, shape = Pill) {
                    Text(stringResource(R.string.compare_clear))
                }
            }
        }

        when {
            state.loading && state.tvs.isEmpty() -> LoadingState()

            state.failed && state.tvs.isEmpty() -> ErrorState(
                message = stringResource(R.string.error_generic),
                onRetry = { viewModel.sync(compareStore.ids.toList()) },
            )

            state.tvs.isEmpty() -> EmptyState(message = stringResource(R.string.compare_empty))

            else -> {
                /*
                 * Two or three TVs will not fit side by side on a phone at a
                 * readable size, so the table scrolls sideways with the spec
                 * labels pinned on the left.
                 */
                val horizontal = rememberScrollState()

                FilterChip(
                    selected = state.onlyDifferences,
                    onClick = viewModel::toggleOnlyDifferences,
                    label = { Text(stringResource(R.string.compare_differences)) },
                    shape = Pill,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = IndigoSurface,
                        selectedLabelColor = Indigo,
                    ),
                    modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 8.dp),
                )

                /*
                 * The columns share the width the labels leave. Two TVs fit on
                 * a phone that way; at a fixed 150dp they overran it by a
                 * sliver, so the second TV looked cut off rather than
                 * scrollable. Three still scroll, and the minimum keeps part
                 * of the third in view to show that they do.
                 */
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val columnWidth = ((maxWidth - LABEL_WIDTH) / state.tvs.size)
                        .coerceIn(MIN_COLUMN_WIDTH, MAX_COLUMN_WIDTH)

                    LazyColumn(Modifier.fillMaxSize()) {
                        item {
                            Row {
                                Column(Modifier.width(LABEL_WIDTH)) {}
                                Row(Modifier.horizontalScroll(horizontal)) {
                                    state.tvs.forEach { tv ->
                                        Column(
                                            modifier = Modifier.width(columnWidth).padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                IconButton(onClick = { compareStore.remove(tv.id) }) {
                                                    Icon(
                                                        Icons.Outlined.Close,
                                                        contentDescription = stringResource(
                                                            R.string.compare_remove
                                                        ),
                                                    )
                                                }
                                            }
                                            AsyncImage(
                                                model = Network.absoluteUrl(tv.image),
                                                contentDescription = null,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1.3f)
                                                    .clip(PlateShape)
                                                    .background(CanvasDim),
                                            )
                                            Text(
                                                text = tv.brand.uppercase(),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = InkMuted,
                                            )
                                            TextButton(
                                                onClick = { onOpenTv(tv.brand, tv.model) },
                                                shape = Pill,
                                            ) {
                                                Text(
                                                    text = tv.model,
                                                    style = MaterialTheme.typography.titleSmall,
                                                )
                                            }
                                            val best = tv.stores.values
                                                .mapNotNull { it.price }
                                                .minOrNull()
                                            Text(
                                                text = stringResource(
                                                    R.string.price_denar,
                                                    formatPrice(best)
                                                ),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Indigo,
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = Hairline)
                        }

                        /*
                         * The spec labels come from the first TV's groups. Every TV
                         * is shaped the same way, so a spec one of them is missing
                         * shows as "Нема податок" rather than shifting the rows.
                         */
                        val groups = state.tvs.first().specGroups()

                        groups.forEach { group ->
                            item {
                                Text(
                                    text = stringResource(group.titleRes),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(
                                        start = 20.dp, top = 20.dp, bottom = 6.dp
                                    ),
                                )
                            }

                            val rows = group.rows.map { it.labelRes }

                            items(rows.size) { index ->
                                val labelRes = rows[index]
                                val unknown = stringResource(R.string.value_unknown)
                                val values = state.tvs.map { tv ->
                                    tv.specGroups()
                                        .flatMap { group -> group.rows }
                                        .firstOrNull { row -> row.labelRes == labelRes }
                                        ?.let { row ->
                                            row.value
                                                ?: row.valueRes?.let { context.getString(it) }
                                        }
                                        ?: unknown
                                }

                                val identical = values.distinct().size == 1
                                if (!state.onlyDifferences || !identical) {
                                    Row(Modifier.fillMaxWidth()) {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted,
                                            modifier = Modifier
                                                .width(LABEL_WIDTH)
                                                .padding(start = 20.dp, top = 10.dp, bottom = 10.dp),
                                        )
                                        Row(Modifier.horizontalScroll(horizontal)) {
                                            values.forEach { value ->
                                                Text(
                                                    text = value,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (identical) FontWeight.Normal
                                                    else FontWeight.SemiBold,
                                                    modifier = Modifier
                                                        .width(columnWidth)
                                                        .padding(8.dp),
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(
                                        color = Hairline,
                                        modifier = Modifier.padding(horizontal = 20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
