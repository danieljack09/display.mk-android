package mk.display.app.ui.articles

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import mk.display.app.R
import mk.display.app.data.remote.ArticleSection
import mk.display.app.data.remote.ArticleSummary
import mk.display.app.data.remote.Network
import mk.display.app.ui.components.EmptyState
import mk.display.app.ui.components.ErrorState
import mk.display.app.ui.components.LoadingState
import mk.display.app.ui.components.OfflineNotice
import mk.display.app.ui.components.PillSelector
import mk.display.app.ui.components.SpecChip
import mk.display.app.ui.repositoryViewModel
import mk.display.app.ui.theme.CanvasDim
import mk.display.app.ui.theme.CardShape
import mk.display.app.ui.theme.InkMuted
import mk.display.app.ui.theme.PlateShape
import mk.display.app.util.formatArticleDate

/**
 * Новости and Едукација share this screen. They are the same shape on the
 * server and read the same way, so two tabs beat two entries in the bottom bar,
 * which is already carrying four.
 */
@Composable
fun ArticlesScreen(onOpenArticle: (ArticleSection, String) -> Unit) {
    val viewModel = repositoryViewModel("articles") { ArticlesViewModel(it) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        /*
         * Пилули наместо табови: истата функција, но без линијата под екранот,
         * па насловот на статијата останува првото нешто што се чита.
         */
        PillSelector(
            options = ArticleSection.entries,
            selected = state.section,
            label = { section ->
                stringResource(
                    when (section) {
                        ArticleSection.NOVOSTI -> R.string.section_novosti
                        ArticleSection.EDU -> R.string.section_edu
                    }
                )
            },
            onSelect = viewModel::setSection,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
        )

        if (state.fromCache) OfflineNotice()

        when {
            state.loading && state.items.isEmpty() -> LoadingState()

            state.failed && state.items.isEmpty() -> ErrorState(
                message = stringResource(
                    if (state.networkError) R.string.error_network else R.string.error_generic
                ),
                onRetry = { viewModel.load() },
            )

            state.items.isEmpty() -> EmptyState(message = stringResource(R.string.articles_empty))

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp
                ),
            ) {
                item {
                    Text(
                        text = stringResource(
                            when (state.section) {
                                ArticleSection.NOVOSTI -> R.string.news_subtitle
                                ArticleSection.EDU -> R.string.edu_subtitle
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }

                items(state.items, key = { it.id }) { article ->
                    ArticleRow(
                        article = article,
                        onClick = { onOpenArticle(state.section, article.slug) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArticleRow(article: ArticleSummary, onClick: () -> Unit) {
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    ) {
      Column(
        Modifier
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        /*
         * Gated on the path alone: the API sends hasImage:false on every
         * article while image still carries a path that serves a real file,
         * so trusting the flag hid every picture.
         */
        val imageUrl = Network.absoluteUrl(article.image)
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(PlateShape)
                    .background(CanvasDim),
            )
        }

        article.category?.takeIf { it.isNotBlank() }?.let { category ->
            SpecChip(category, Modifier.padding(top = 10.dp))
        }

        Text(
            text = article.title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 8.dp),
        )

        Text(
            text = article.excerpt,
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            formatArticleDate(article.date)?.let { date ->
                Text(text = date, style = MaterialTheme.typography.labelMedium, color = InkMuted)
            }
            article.readTime?.let { minutes ->
                Text(
                    text = "· " + stringResource(R.string.read_time, minutes),
                    style = MaterialTheme.typography.labelMedium,
                    color = InkMuted,
                )
            }
        }
      }
    }
}
