package mk.display.app

import mk.display.app.data.remote.Network
import mk.display.app.data.remote.TvDto
import mk.display.app.ui.components.bestOffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TvDtoTest {

    /** A real /api/tvs item, trimmed. Unknown fields must not break parsing. */
    private val json = """
        {
          "id": "beko-65-biq-8000",
          "brand": "BEKO",
          "model": "65 BIQ 8000",
          "size": 65,
          "technology": "QLED",
          "resolution": "4K",
          "refreshRate": 60,
          "vrr": false,
          "allm": false,
          "somethingTheServerAddedLater": 42,
          "image": "/images/tvs/neptun/beko.jpg",
          "stores": {
            "Neptun": {
              "price": 25999, "regularPrice": 32999, "inStock": true,
              "url": "https://www.neptun.mk/84123493-BEKO-65-BIQ-8000"
            },
            "Anhoch": { "price": 24500, "inStock": false, "url": "tv-beko-65-biq-8000-8493" }
          }
        }
    """.trimIndent()

    @Test
    fun `a TV parses and tolerates a field the app does not know`() {
        val tv = Network.json.decodeFromString<TvDto>(json)
        assertEquals("beko-65-biq-8000", tv.id)
        assertEquals(65, tv.size)
        assertEquals(2, tv.stores.size)
        // Absent optional specs stay null rather than becoming 0 or "".
        assertNull(tv.year)
        assertTrue(tv.hdrFormats.isEmpty())
    }

    /*
     * Anhoch is cheaper but out of stock. The card must show Neptun, because a
     * price the buyer cannot act on is not the best price.
     */
    @Test
    fun `the best offer is the cheapest one in stock`() {
        val tv = Network.json.decodeFromString<TvDto>(json)
        val best = tv.bestOffer()
        assertEquals("Neptun", best?.first)
        assertEquals(25999, best?.second?.price)
    }

    @Test
    fun `an out of stock only TV still shows a price`() {
        val soldOut = Network.json.decodeFromString<TvDto>(
            json.replace("\"inStock\": true", "\"inStock\": false")
        )
        assertEquals(24500, soldOut.bestOffer()?.second?.price)
    }

    @Test
    fun `relative paths become absolute, and absolute ones are left alone`() {
        assertEquals("https://display.mk/images/tvs/x.jpg", Network.absoluteUrl("/images/tvs/x.jpg"))
        assertEquals("https://display.mk/tv-beko-8493", Network.absoluteUrl("tv-beko-8493"))
        assertEquals("https://www.neptun.mk/841", Network.absoluteUrl("https://www.neptun.mk/841"))
        assertNull(Network.absoluteUrl(null))
        assertNull(Network.absoluteUrl(""))
    }
}
