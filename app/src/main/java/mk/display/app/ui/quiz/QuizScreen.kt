package mk.display.app.ui.quiz

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mk.display.app.R
import mk.display.app.data.remote.GamingWishes
import mk.display.app.data.remote.Pick
import mk.display.app.ui.components.ErrorState
import mk.display.app.ui.components.LoadingState
import mk.display.app.ui.components.OutlinedPill
import mk.display.app.ui.components.SpecChip
import mk.display.app.ui.repositoryViewModel
import mk.display.app.ui.theme.CanvasDim
import mk.display.app.ui.theme.CardShape
import mk.display.app.ui.theme.Indigo
import mk.display.app.ui.theme.IndigoSurface
import mk.display.app.ui.theme.InkMuted
import mk.display.app.ui.theme.Pill
import mk.display.app.util.formatPrice

@Composable
fun QuizScreen(onOpenTv: (brand: String, model: String) -> Unit) {
    val viewModel = repositoryViewModel("quiz") { QuizViewModel(it) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (state.phase) {
        QuizPhase.INTRO -> QuizIntro(
            catalogueSize = state.options?.catalogueSize ?: 0,
            onStart = viewModel::start,
        )

        QuizPhase.QUESTIONS -> QuizQuestions(state, viewModel)

        QuizPhase.LOADING -> LoadingState()

        QuizPhase.FAILED -> ErrorState(
            message = stringResource(
                if (state.networkError) R.string.error_network else R.string.error_generic
            ),
            onRetry = viewModel::submit,
        )

        QuizPhase.RESULTS -> QuizResults(state, viewModel, onOpenTv)
    }
}

@Composable
private fun QuizIntro(catalogueSize: Int, onStart: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.quiz_intro_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.quiz_intro_body),
            style = MaterialTheme.typography.bodyLarge,
            color = InkMuted,
            modifier = Modifier.padding(top = 14.dp),
        )
        if (catalogueSize > 0) {
            Text(
                text = stringResource(R.string.quiz_considered, catalogueSize),
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        Button(
            onClick = onStart,
            shape = Pill,
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
            modifier = Modifier.padding(top = 24.dp),
        ) {
            Text(stringResource(R.string.quiz_start))
        }
        Text(
            text = stringResource(R.string.quiz_duration),
            style = MaterialTheme.typography.labelMedium,
            color = InkMuted,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizQuestions(state: QuizState, viewModel: QuizViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        LinearProgressIndicator(
            progress = { (state.stepIndex + 1f) / QuizStep.entries.size },
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .height(6.dp)
                .clip(Pill),
        )
        Text(
            text = stringResource(
                R.string.quiz_step,
                state.stepIndex + 1,
                QuizStep.entries.size,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = InkMuted,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            text = stringResource(state.step.titleRes),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
        )

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (state.step) {
                QuizStep.DISTANCE -> DISTANCE_CHOICES.forEach { choice ->
                    ChoiceRow(choice.label, state.distance == choice.id) {
                        viewModel.setDistance(if (state.distance == choice.id) null else choice.id)
                    }
                }

                QuizStep.SIZE -> {
                    ChoiceRow(stringResource(R.string.quiz_size_any), state.preferredSize == null) {
                        viewModel.setSize(null)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SIZE_CHOICES.forEach { size ->
                            FilterChip(
                                selected = state.preferredSize == size,
                                onClick = {
                                    viewModel.setSize(
                                        if (state.preferredSize == size) null else size
                                    )
                                },
                                label = { Text("$size\"") },
                                shape = Pill,
                                colors = pillChipColors(),
                            )
                        }
                    }
                }

                QuizStep.LIGHT -> LIGHT_CHOICES.forEach { choice ->
                    ChoiceRow(choice.label, state.light == choice.id) {
                        viewModel.setLight(if (state.light == choice.id) null else choice.id)
                    }
                }

                QuizStep.USE -> USE_CHOICES.forEach { choice ->
                    ChoiceRow(choice.label, state.use == choice.id) {
                        viewModel.setUse(if (state.use == choice.id) null else choice.id)
                    }
                }

                QuizStep.PRIORITY -> PRIORITY_CHOICES.forEach { choice ->
                    ChoiceRow(choice.label, state.priority == choice.id) {
                        viewModel.setPriority(
                            if (state.priority == choice.id) null else choice.id
                        )
                    }
                }

                /*
                 * Gaming features are wishes, not filters: the recommender
                 * scores them up rather than throwing out everything without
                 * them, so several can be ticked at once.
                 */
                QuizStep.GAMING -> {
                    GamingToggle("120 Hz или повеќе", state.gaming.hz120) {
                        viewModel.setGaming(state.gaming.copy(hz120 = it))
                    }
                    GamingToggle("VRR", state.gaming.vrr) {
                        viewModel.setGaming(state.gaming.copy(vrr = it))
                    }
                    GamingToggle("ALLM", state.gaming.allm) {
                        viewModel.setGaming(state.gaming.copy(allm = it))
                    }
                }

                QuizStep.BUDGET -> state.options?.budgets?.forEach { option ->
                    ChoiceRow(option.label, state.budget?.id == option.id) {
                        viewModel.setBudget(if (state.budget?.id == option.id) null else option)
                    }
                }

                QuizStep.BRANDS -> {
                    ChoiceRow(stringResource(R.string.quiz_brands_any), state.brands.isEmpty()) {
                        viewModel.clearBrands()
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.options?.brands?.forEach { option ->
                            FilterChip(
                                selected = state.brands.contains(option.brand),
                                onClick = { viewModel.toggleBrand(option.brand) },
                                label = { Text("${option.brand}  ${option.count}") },
                                shape = Pill,
                                colors = pillChipColors(),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = viewModel::back, shape = Pill) {
                Text(stringResource(R.string.quiz_back))
            }
            Button(
                onClick = viewModel::next,
                shape = Pill,
                contentPadding = PaddingValues(horizontal = 26.dp, vertical = 13.dp),
            ) {
                Text(
                    stringResource(
                        if (state.isLastStep) R.string.quiz_finish else R.string.quiz_next
                    )
                )
            }
        }
    }
}

@Composable
private fun pillChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = IndigoSurface,
    selectedLabelColor = Indigo,
)

/*
 * Еден избор по ред, како пилула преку целата широчина: доволно голема
 * површина за палец, а избраната се познава по бојата, не по чекирање.
 */
@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(Pill)
            .background(if (selected) IndigoSurface else CanvasDim)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) Indigo else Color.Transparent,
                shape = Pill,
            )
            .selectable(selected = selected, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 15.dp),
    ) {
        Text(
            text = label,
            color = if (selected) Indigo else MaterialTheme.colorScheme.onSurface,
            style = if (selected) MaterialTheme.typography.titleSmall
            else MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun GamingToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(Pill)
            .background(if (checked) IndigoSurface else CanvasDim)
            .toggleable(value = checked, onValueChange = onChange)
            .padding(end = 20.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (checked) Indigo else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun QuizResults(
    state: QuizState,
    viewModel: QuizViewModel,
    onOpenTv: (String, String) -> Unit,
) {
    val result = state.result

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 24.dp, end = 24.dp, top = 16.dp, bottom = 32.dp
        ),
    ) {
        item {
            Text(
                text = stringResource(R.string.quiz_results_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            if (result != null && result.consideredCount > 0) {
                Text(
                    text = stringResource(R.string.quiz_considered, result.consideredCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                )
            }
            result?.brandNote?.let { note -> NoteText(note) }
            result?.sizeNote?.let { note -> NoteText(note) }
        }

        val picks = result?.picks.orEmpty()

        if (picks.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.quiz_no_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            }
        }

        items(picks.size) { index ->
            PickCard(picks[index], onOpenTv)
        }

        result?.stretch?.let { stretch ->
            item { PickCard(stretch, onOpenTv) }
        }

        item {
            OutlinedPill(
                text = stringResource(R.string.quiz_restart),
                onClick = viewModel::restart,
                modifier = Modifier.padding(top = 20.dp),
            )
        }
    }
}

@Composable
private fun NoteText(note: String) {
    Text(
        text = note,
        style = MaterialTheme.typography.bodyMedium,
        color = InkMuted,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun PickCard(pick: Pick, onOpenTv: (String, String) -> Unit) {
    val tv = pick.tv

    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Text(
            text = tv.brand.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = InkMuted,
        )
        Text(text = tv.model, style = MaterialTheme.typography.titleLarge)

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            tv.size?.let { SpecChip("$it\"") }
            tv.technology?.let { SpecChip(it) }
            tv.refreshRate?.let { SpecChip("$it Hz") }
        }

        Text(
            text = stringResource(R.string.price_denar, formatPrice(tv.price)),
            style = MaterialTheme.typography.titleMedium,
            color = Indigo,
            modifier = Modifier.padding(top = 6.dp),
        )

        if (pick.reasons.isNotEmpty()) {
            Text(
                text = stringResource(R.string.quiz_reasons),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
            pick.reasons.forEach { reason ->
                Text(text = "• $reason", style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (pick.warnings.isNotEmpty()) {
            Text(
                text = stringResource(R.string.quiz_warnings),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
            pick.warnings.forEach { warning ->
                Text(
                    text = "• $warning",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                )
            }
        }

        pick.advantage?.let { advantage ->
            Text(
                text = advantage,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        pick.tradeoff?.let { tradeoff ->
            Text(
                text = tradeoff,
                style = MaterialTheme.typography.bodyMedium,
                color = InkMuted,
            )
        }

        Button(
            onClick = { onOpenTv(tv.brand, tv.model) },
            shape = Pill,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            modifier = Modifier.padding(top = 14.dp),
        ) {
            Text(stringResource(R.string.nav_browse))
        }
      }
    }
}
