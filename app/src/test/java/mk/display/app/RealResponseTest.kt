package mk.display.app

import mk.display.app.data.remote.FiltersDto
import mk.display.app.data.remote.Network
import mk.display.app.data.remote.QuizOptions
import mk.display.app.data.remote.RecommendResponse
import mk.display.app.data.remote.TvDto
import mk.display.app.data.remote.TvPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * These fixtures are real responses, captured from display.mk on 2026-12-01.
 * They are here so that a change to the server's shape fails the build instead
 * of showing up as a blank screen on a phone. Recapture them if the API moves.
 */
class RealResponseTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResourceAsStream("/api/$name")) { "missing fixture $name" }
            .bufferedReader()
            .use { it.readText() }

    @Test
    fun `filters parse, and carry the counts the filter sheet shows`() {
        val filters = Network.json.decodeFromString<FiltersDto>(fixture("filters.json"))

        assertTrue(filters.total > 0)
        assertTrue(filters.brands.isNotEmpty())
        assertTrue(filters.sizes.isNotEmpty())
        assertTrue(filters.technologies.isNotEmpty())
        assertTrue(filters.stores.isNotEmpty())
        // A count of zero would mean the sheet shows "SAMSUNG 0".
        assertTrue(filters.brands.all { it.count > 0 })
        assertTrue(filters.sizes.all { it.size > 0 })
    }

    @Test
    fun `the catalogue page parses with its paging fields`() {
        val page = Network.json.decodeFromString<TvPage>(fixture("tvs.json"))

        assertTrue(page.items.isNotEmpty())
        assertTrue(page.total >= page.items.size)
        assertEquals(1, page.page)
        assertTrue(page.hasMore)
        // Every item needs an id: it is the key the grid and the compare tray use.
        assertTrue(page.items.all { it.id.isNotBlank() })
        assertTrue(page.items.any { it.stores.isNotEmpty() })
    }

    @Test
    fun `a TV detail parses, including the specs the site groups`() {
        val tv = Network.json.decodeFromString<TvDto>(fixture("tv-detail.json"))

        assertEquals("aiwa-43n21", tv.id)
        assertEquals("AIWA", tv.brand)
        assertNotNull(tv.year)
        assertTrue(tv.hdrFormats.isNotEmpty())
        assertTrue(tv.stores.isNotEmpty())
    }

    @Test
    fun `quiz options parse, with budget bands the last of which is open ended`() {
        val options = Network.json.decodeFromString<QuizOptions>(fixture("quiz-options.json"))

        assertTrue(options.brands.isNotEmpty())
        assertTrue(options.budgets.isNotEmpty())
        assertTrue(options.catalogueSize > 0)
        // "Без ограничување" has no upper bound, which the request turns into MAX_VALUE.
        assertTrue(options.budgets.any { it.max == null })
    }

    /*
     * A quiz pick's `tv` is a catalogue entry, not the same object as
     * /api/tvs returns: the retailer offers are already merged and sorted and
     * `price` is the cheapest in stock. This is the shape most likely to drift,
     * because it is assembled in the recommender rather than read from a table.
     */
    @Test
    fun `a recommendation parses, with reasons and merged offers`() {
        val result = Network.json.decodeFromString<RecommendResponse>(fixture("recommend.json"))

        assertTrue(result.picks.isNotEmpty())
        assertTrue(result.consideredCount > 0)

        val pick = result.picks.first()
        assertTrue(pick.reasons.isNotEmpty())
        assertTrue(pick.tv.id.isNotBlank())
        assertNotNull(pick.tv.price)
        assertTrue(pick.tv.offers.isNotEmpty())
        assertEquals(pick.tv.offers.first().price, pick.tv.price)
        assertFalse(pick.tv.brand.isBlank())
    }

    /*
     * The quiz's own image URLs are absolute and point at a retailer's CDN,
     * while /api/tvs returns site-relative paths. Both have to end up loadable.
     */
    @Test
    fun `image urls from both endpoints resolve`() {
        val page = Network.json.decodeFromString<TvPage>(fixture("tvs.json"))
        val fromList = page.items.firstNotNullOf { it.image }
        assertTrue(Network.absoluteUrl(fromList)!!.startsWith("https://"))

        val result = Network.json.decodeFromString<RecommendResponse>(fixture("recommend.json"))
        result.picks.firstNotNullOfOrNull { it.tv.image }?.let { image ->
            assertTrue(Network.absoluteUrl(image)!!.startsWith("https://"))
        }
    }
}
