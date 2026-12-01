package mk.display.app

import mk.display.app.data.remote.Article
import mk.display.app.data.remote.ArticleListDto
import mk.display.app.data.remote.Network
import mk.display.app.util.formatArticleDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The fixtures are built from the website's own news.generated.json, shaped the
 * way /api/articles serves it. They were made before the endpoint was deployed,
 * so recapture them from the live API once it is and check they still pass.
 */
class ArticleTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResourceAsStream("/api/$name")) { "missing fixture $name" }
            .bufferedReader()
            .use { it.readText() }

    @Test
    fun `the list parses, newest first, with no article text`() {
        val listing = Network.json.decodeFromString<ArticleListDto>(fixture("articles-novosti.json"))

        assertEquals("novosti", listing.section)
        assertEquals(listing.total, listing.items.size)
        assertTrue(listing.items.isNotEmpty())
        assertTrue(listing.categories.isNotEmpty())
        assertTrue(listing.items.all { it.slug.isNotBlank() })

        // Newest first: each date is no later than the one before it.
        val dates = listing.items.mapNotNull { it.date }
        assertEquals(dates.sortedDescending(), dates)
    }

    @Test
    fun `an article parses with every block type the generator writes`() {
        val article = Network.json.decodeFromString<Article>(fixture("article-detail.json"))

        assertTrue(article.title.isNotBlank())
        assertTrue(article.blocks.isNotEmpty())

        val types = article.blocks.map { it.type }.toSet()
        assertTrue(types.contains("paragraph"))
        assertTrue(types.contains("heading"))
        assertTrue(types.contains("list"))
        assertTrue(types.contains("image"))

        // Each type must actually carry its payload, or it renders as nothing.
        article.blocks.forEach { block ->
            when (block.type) {
                "paragraph", "heading" -> assertTrue(block.content.isNotEmpty())
                "list" -> assertTrue(block.items.isNotEmpty())
                "image" -> assertTrue(!block.src.isNullOrBlank())
            }
        }
    }

    /*
     * bold and href are independent attributes on a run of text, not a choice
     * between two. Both appear in the real articles, and a bold link has to
     * keep being both.
     */
    @Test
    fun `inline runs carry bold and links`() {
        val article = Network.json.decodeFromString<Article>(fixture("article-detail.json"))

        val spans = article.blocks.flatMap { block ->
            block.content + block.items.flatten()
        }
        assertTrue(spans.any { it.bold })
        assertTrue(spans.any { !it.href.isNullOrBlank() })
        // A link with no text would render as an invisible tap target.
        assertTrue(spans.filter { !it.href.isNullOrBlank() }.all { it.text.isNotBlank() })
    }

    @Test
    fun `article images resolve to absolute urls`() {
        val article = Network.json.decodeFromString<Article>(fixture("article-detail.json"))

        article.blocks.filter { it.type == "image" }.forEach { block ->
            assertTrue(Network.absoluteUrl(block.src)!!.startsWith("https://display.mk/"))
        }
    }

    @Test
    fun `dates render the way the site writes them`() {
        assertEquals("23 ноември 2026", formatArticleDate("2026-11-23"))
        assertEquals("5 декември 2026", formatArticleDate("2026-12-05"))
        assertEquals("1 јануари 2027", formatArticleDate("2027-01-01T09:00"))
    }

    @Test
    fun `an unreadable date is left out rather than guessed`() {
        assertNull(formatArticleDate(null))
        assertNull(formatArticleDate(""))
        assertNull(formatArticleDate("2026-13-01"))
        assertNull(formatArticleDate("not a date"))
    }

    /*
     * The server hides an article until its publish date, so the fixture must
     * not contain one dated after it was generated. If this fails, the endpoint
     * is leaking scheduled articles.
     */
    @Test
    fun `no scheduled article appears in the list`() {
        val listing = Network.json.decodeFromString<ArticleListDto>(fixture("articles-novosti.json"))
        assertFalse(listing.items.any { (it.date ?: "") > "2026-12-01" })
    }
}
