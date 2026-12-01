package mk.display.app.data.remote

import kotlinx.serialization.Serializable

/*
 * Articles come from /api/articles, which serves the files that
 * scripts/buildNews.js compiles. Two sections share one shape: novosti is news
 * and edu is lasting explainers.
 *
 * The list response omits the article text, so ArticleSummary and Article are
 * separate types rather than one with nullable blocks: that way the reader
 * cannot be handed a summary and silently render an empty page.
 */

enum class ArticleSection(val apiValue: String) {
    NOVOSTI("novosti"),
    EDU("edu"),
}

@Serializable
data class ArticleSummary(
    val id: String,
    val slug: String,
    val title: String = "",
    val excerpt: String = "",
    val category: String? = null,
    val author: String? = null,
    val date: String? = null,
    val readTime: Int? = null,
    val image: String? = null,
    val imageCaption: String? = null,
    val hasImage: Boolean = false,
    val featured: Boolean = false,
)

@Serializable
data class ArticleListDto(
    val section: String = "",
    val categories: List<String> = emptyList(),
    val total: Int = 0,
    val items: List<ArticleSummary> = emptyList(),
)

/**
 * One inline run of text. `bold` and `href` can both be set, so a link can be
 * bold; the renderer has to handle that rather than treating them as a choice.
 */
@Serializable
data class Span(
    val text: String = "",
    val bold: Boolean = false,
    val href: String? = null,
)

/**
 * A block of article body. The `type` decides which of the other fields carry
 * anything, which is why they are all optional: a paragraph has `content`, a
 * list has `items`, an image has `src`.
 */
@Serializable
data class Block(
    val type: String = "",
    val level: Int? = null,
    val content: List<Span> = emptyList(),
    val ordered: Boolean = false,
    val items: List<List<Span>> = emptyList(),
    val src: String? = null,
    val alt: String? = null,
    val caption: String? = null,
)

@Serializable
data class Article(
    val id: String,
    val slug: String,
    val title: String = "",
    val excerpt: String = "",
    val category: String? = null,
    val author: String? = null,
    val date: String? = null,
    val publishAt: String? = null,
    val readTime: Int? = null,
    val image: String? = null,
    val imageCaption: String? = null,
    val hasImage: Boolean = false,
    val featured: Boolean = false,
    val blocks: List<Block> = emptyList(),
    /** The plain-text fallback the generator also writes. Unused while blocks exist. */
    val body: List<String> = emptyList(),
)
