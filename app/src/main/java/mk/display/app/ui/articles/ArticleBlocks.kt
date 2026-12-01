package mk.display.app.ui.articles

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import mk.display.app.data.remote.Block
import mk.display.app.data.remote.Network
import mk.display.app.data.remote.Span
import mk.display.app.ui.theme.Indigo
import mk.display.app.ui.theme.InkMuted

/**
 * Turns the generator's inline runs into one styled string. `bold` and `href`
 * are independent, so a bold link keeps both.
 */
@Composable
private fun spansToText(spans: List<Span>): AnnotatedString = buildAnnotatedString {
    for (span in spans) {
        val bold = if (span.bold) SpanStyle(fontWeight = FontWeight.Bold) else null
        val href = span.href

        if (href.isNullOrBlank()) {
            if (bold != null) withStyle(bold) { append(span.text) } else append(span.text)
        } else {
            val link = LinkAnnotation.Url(
                url = href,
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = Indigo,
                        textDecoration = TextDecoration.Underline,
                        fontWeight = if (span.bold) FontWeight.Bold else null,
                    )
                ),
            )
            withLink(link) { append(span.text) }
        }
    }
}

/**
 * One body block. An unknown `type` renders nothing rather than crashing: the
 * generator may learn a new block before the app does, and a missing quote is
 * better than a blank screen.
 */
@Composable
fun ArticleBlock(block: Block, modifier: Modifier = Modifier) {
    when (block.type) {
        "paragraph" -> Text(
            text = spansToText(block.content),
            style = MaterialTheme.typography.bodyLarge,
            modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        )

        "heading" -> Text(
            text = spansToText(block.content),
            // The generator only writes level 3, but respect a shallower one.
            style = if ((block.level ?: 3) <= 2) MaterialTheme.typography.headlineSmall
            else MaterialTheme.typography.titleLarge,
            modifier = modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp),
        )

        "list" -> Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            block.items.forEachIndexed { index, item ->
                Row(Modifier.padding(vertical = 3.dp)) {
                    Text(
                        text = if (block.ordered) "${index + 1}. " else "• ",
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkMuted,
                    )
                    Text(
                        text = spansToText(item),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }

        "image" -> Column(modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            AsyncImage(
                model = Network.absoluteUrl(block.src),
                contentDescription = block.alt,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )
            block.caption?.takeIf { it.isNotBlank() }?.let { caption ->
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
