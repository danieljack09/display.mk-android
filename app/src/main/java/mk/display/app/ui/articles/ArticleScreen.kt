package mk.display.app.ui.articles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import mk.display.app.R
import mk.display.app.data.remote.ArticleSection
import mk.display.app.data.remote.Network
import mk.display.app.ui.components.ErrorState
import mk.display.app.ui.components.LoadingState
import mk.display.app.ui.components.OfflineNotice
import mk.display.app.ui.repositoryViewModel
import mk.display.app.ui.theme.InkMuted
import mk.display.app.util.formatArticleDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleScreen(
    section: ArticleSection?,
    slug: String,
    onBack: () -> Unit,
) {
    if (section == null) {
        UnknownSection(onBack)
        return
    }

    val viewModel = repositoryViewModel("article:${section.apiValue}/$slug") {
        ArticleViewModel(it, section, slug)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Рабовите веќе ги одмести надворешниот Scaffold; види DetailScreen.
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            when (section) {
                                ArticleSection.NOVOSTI -> R.string.section_novosti
                                ArticleSection.EDU -> R.string.section_edu
                            }
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        val article = state.article

        when {
            state.loading && article == null -> LoadingState(Modifier.padding(padding))

            state.notFound -> ErrorState(
                message = stringResource(R.string.error_not_found),
                modifier = Modifier.padding(padding),
            )

            state.failed && article == null -> ErrorState(
                message = stringResource(
                    if (state.networkError) R.string.error_network else R.string.error_generic
                ),
                onRetry = viewModel::load,
                modifier = Modifier.padding(padding),
            )

            article != null -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 20.dp, end = 20.dp, bottom = 24.dp
                ),
            ) {
                if (state.fromCache) item { OfflineNotice() }

                item {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 10.dp),
                    ) {
                        formatArticleDate(article.date)?.let { date ->
                            Text(
                                text = date,
                                style = MaterialTheme.typography.labelMedium,
                                color = InkMuted,
                            )
                        }
                        article.readTime?.let { minutes ->
                            Text(
                                text = "· " + stringResource(R.string.read_time, minutes),
                                style = MaterialTheme.typography.labelMedium,
                                color = InkMuted,
                            )
                        }
                        article.author?.takeIf { it.isNotBlank() }?.let { author ->
                            Text(
                                text = "· $author",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkMuted,
                            )
                        }
                    }

                    // hasImage is false on every article the API serves; the
                    // path is what actually says whether there is a picture.
                    val imageUrl = Network.absoluteUrl(article.image)
                    if (imageUrl != null) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .padding(top = 16.dp),
                        )
                        article.imageCaption?.takeIf { it.isNotBlank() }?.let { caption ->
                            Text(
                                text = caption,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }

                items(article.blocks.size) { index ->
                    ArticleBlock(article.blocks[index])
                }

                /*
                 * If the generator ever writes an article with no blocks, the
                 * plain-text body is still there. Without this the page would
                 * show a headline and nothing else.
                 */
                if (article.blocks.isEmpty()) {
                    items(article.body.size) { index ->
                        Text(
                            text = article.body[index],
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/** A link whose first path segment is not novosti or edu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnknownSection(onBack: () -> Unit) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        ErrorState(
            message = stringResource(R.string.error_not_found),
            modifier = Modifier.padding(padding),
        )
    }
}
