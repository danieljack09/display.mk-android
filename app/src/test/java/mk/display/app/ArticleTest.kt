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
 * The fixtures are real responses, captured from the live /api/articles on
 * 2026-12-01: both section lists, and one article from each section. Recapture
 * them if the endpoint changes shape.
 *
 * The two articles are deliberately different. The novosti one contains an
 * image block; the edu one has none, which is the case that would otherwise
 * only show up on a phone.
 */
class ArticleTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResourceAsStream("/api/$name")) { "missing fixture $name" }
            .bufferedReader()
            .use { it.readText() }

    @Test
    fun `both section lists parse, newest first`() {
        listOf("novosti" to "articles-novosti.json", "edu" to "articles-edu.json")
            .forEach { (section, file) ->
                val listing = Network.json.decodeFromString<ArticleListDto>(fixture(file))

                assertEquals(section, listing.section)
                assertEquals(listing.total, listing.items.size)
                assertTrue(listing.items.isNotEmpty())
                assertTrue(listing.categories.isNotEmpty())
                assertTrue(listing.items.all { it.slug.isNotBlank() })
                assertTrue(listing.items.all { it.title.isNotBlank() })

                // Newest first: each date is no later than the one before it.
                val dates = listing.items.mapNotNull { it.date }
                assertEquals(dates.sortedDescending(), dates)
            }
    }

    /*
     * The list route must not carry the article text. Fourteen articles with
     * their bodies is megabytes over a phone connection for a screen that
     * shows titles, so this is the assertion that catches it regressing.
     */
    @Test
    fun `the list carries no article body`() {
        listOf("articles-novosti.json", "articles-edu.json").forEach { file ->
            val raw = fixture(file)
            assertFalse(raw.contains("\"blocks\""))
            assertFalse(raw.contains("\"body\""))
            assertFalse(raw.contains("\"imageCandidates\""))
        }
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
    }

    /** An article with no image block still has to render its text. */
    @Test
    fun `an article without images parses`() {
        val article = Network.json.decodeFromString<Article>(fixture("article-detail-edu.json"))

        assertTrue(article.blocks.none { it.type == "image" })
        assertTrue(article.blocks.count { it.type == "paragraph" } > 1)
    }

    /*
     * A block whose payload is empty renders as nothing, so a headline would
     * sit above a blank space. Checked across both articles.
     */
    @Test
    fun `every block carries the payload its type needs`() {
        listOf("article-detail.json", "article-detail-edu.json").forEach { file ->
            val article = Network.json.decodeFromString<Article>(fixture(file))
            article.blocks.forEach { block ->
                when (block.type) {
                    "paragraph", "heading" -> assertTrue(block.content.isNotEmpty())
                    "list" -> assertTrue(block.items.isNotEmpty())
                    "image" -> assertTrue(!block.src.isNullOrBlank())
                }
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

        val images = article.blocks.filter { it.type == "image" }
        assertTrue(images.isNotEmpty())
        images.forEach { block ->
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
     * The server hides an article until its publish date. When these fixtures
     * were captured, edu held two articles dated ahead (2026-12-05 and
     * 2026-12-15) and the live endpoint returned 13 of 15, so a future date
     * appearing here means the endpoint started leaking them.
     */
    @Test
    fun `no scheduled article appears in either list`() {
        listOf("articles-novosti.json", "articles-edu.json").forEach { file ->
            val listing = Network.json.decodeFromString<ArticleListDto>(fixture(file))
            assertFalse(listing.items.any { (it.date ?: "") > "2026-12-01" })
        }
    }
}
