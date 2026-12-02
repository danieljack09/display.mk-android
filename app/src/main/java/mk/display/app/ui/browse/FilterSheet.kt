package mk.display.app.ui.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mk.display.app.R
import mk.display.app.data.TvQuery
import mk.display.app.data.remote.FiltersDto
import mk.display.app.ui.theme.Indigo
import mk.display.app.ui.theme.IndigoSurface
import mk.display.app.ui.theme.Pill

/**
 * The filter options and their counts come from /api/filters, never from a
 * hardcoded list, so a brand the scrapers add at night appears here by itself.
 *
 * The server takes one value per field, so each group is single-select: tapping
 * an active chip clears it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    filters: FiltersDto,
    initial: TvQuery,
    resultCount: Int?,
    onDraftChange: (TvQuery) -> Unit,
    onApply: (TvQuery) -> Unit,
    onClear: () -> Unit,
) {
    var draft by remember { mutableStateOf(initial) }

    /* Every chip changes what the button can promise, so it asks again. */
    LaunchedEffect(draft) { onDraftChange(draft) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.filters),
                style = MaterialTheme.typography.titleLarge,
            )
            TextButton(onClick = { draft = draft.cleared(); onClear() }) {
                Text(stringResource(R.string.filter_clear))
            }
        }

        FilterGroup(stringResource(R.string.filter_size)) {
            filters.sizes.forEach { option ->
                val selected = draft.size == option.size
                FilterChip(
                    selected = selected,
                    onClick = { draft = draft.copy(size = if (selected) null else option.size) },
                    label = {
                        Text(stringResource(R.string.inches, option.size) + "  ${option.count}")
                    },
                    shape = Pill,
                    colors = pillChipColors(),
                )
            }
        }

        FilterGroup(stringResource(R.string.filter_brand)) {
            filters.brands.forEach { option ->
                val selected = draft.brand.equals(option.brand, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = { draft = draft.copy(brand = if (selected) null else option.brand) },
                    label = { Text("${option.brand}  ${option.count}") },
                    shape = Pill,
                    colors = pillChipColors(),
                )
            }
        }

        FilterGroup(stringResource(R.string.filter_technology)) {
            filters.technologies.forEach { option ->
                val selected = draft.technology == option.technology
                FilterChip(
                    selected = selected,
                    onClick = {
                        draft = draft.copy(
                            technology = if (selected) null else option.technology
                        )
                    },
                    label = { Text("${option.technology}  ${option.count}") },
                    shape = Pill,
                    colors = pillChipColors(),
                )
            }
        }

        /*
         * refreshRate is a minimum on the server, not an exact match, so these
         * read as "120 Hz and above" — which is what a gamer is looking for.
         */
        FilterGroup(stringResource(R.string.filter_refresh)) {
            listOf(100, 120, 144).forEach { hz ->
                val selected = draft.minRefreshRate == hz
                FilterChip(
                    selected = selected,
                    onClick = {
                        draft = draft.copy(minRefreshRate = if (selected) null else hz)
                    },
                    label = { Text("${hz} Hz+") },
                    shape = Pill,
                    colors = pillChipColors(),
                )
            }
        }

        /*
         * A draft with nothing behind it says so and cannot be applied, rather
         * than sending the user to an empty list.
         */
        val empty = resultCount == 0

        Button(
            onClick = { onApply(draft) },
            enabled = !empty,
            shape = Pill,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .height(52.dp),
        ) {
            Text(
                when {
                    empty -> stringResource(R.string.filter_apply_empty)
                    resultCount != null -> stringResource(R.string.filter_apply, resultCount)
                    /* The count for this draft has not come back yet. */
                    else -> stringResource(R.string.filters)
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterGroup(title: String, content: @Composable () -> Unit) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/** The selected chip carries the brand tint; the rest stay quiet. */
@Composable
private fun pillChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = IndigoSurface,
    selectedLabelColor = Indigo,
)
