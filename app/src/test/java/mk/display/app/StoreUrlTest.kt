package mk.display.app

import mk.display.app.data.remote.Network
import mk.display.app.data.remote.StoreOffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The API returns a raw per-store identifier rather than a usable link, so the
 * four branches here are the only thing standing between a price row and a
 * 404. Each expectation below was checked against the live retailer.
 */
class StoreUrlTest {

    @Test
    fun `Anhoch slug becomes a product link`() {
        val offer = StoreOffer(url = "tv-hisense-32a4k-32-hd-ready-smart-led-5779")
        assertEquals(
            "https://www.anhoch.com/products/tv-hisense-32a4k-32-hd-ready-smart-led-5779",
            Network.storeUrl("Anhoch", offer),
        )
    }

    /** Setec sends `handle`, never `url`; reading `url` is what hid the button. */
    @Test
    fun `Setec handle becomes a product link`() {
        val offer = StoreOffer(handle = "haier-h43k85gux")
        assertEquals(
            "https://setec.mk/products/haier-h43k85gux",
            Network.storeUrl("Setec", offer),
        )
    }

    /** Neptun's own value is absolute but 404s; the page lives under /categories/. */
    @Test
    fun `Neptun url is rehosted under categories`() {
        val offer = StoreOffer(url = "https://www.neptun.mk/84123493-BEKO-65-BIQ-8000")
        assertEquals(
            "https://www.neptun.mk/categories/84123493-BEKO-65-BIQ-8000",
            Network.storeUrl("Neptun", offer),
        )
    }

    @Test
    fun `DDStore url is already complete`() {
        val url = "https://ddstore.mk/mk/ce-tv-led-smart-55-metz-55muf7000z.html"
        assertEquals(url, Network.storeUrl("DDStore", StoreOffer(url = url)))
    }

    /** A store added server-side is trusted only if its link is already usable. */
    @Test
    fun `unknown store passes an absolute url through`() {
        val url = "https://technomarket.mk/tv/some-model"
        assertEquals(url, Network.storeUrl("Technomarket", StoreOffer(url = url)))
    }

    /*
     * The bug that started this: a relative value run through absoluteUrl
     * becomes a display.mk link that cannot exist. No button beats a dead one.
     */
    @Test
    fun `unknown store with a bare slug yields nothing`() {
        assertNull(Network.storeUrl("Technomarket", StoreOffer(url = "some-tv-slug-123")))
        assertNull(Network.storeUrl("Technomarket", StoreOffer(url = "/tv/some-model")))
        assertNull(Network.storeUrl("Technomarket", StoreOffer(price = 1000)))
    }

    /** If Neptun ever sends the category segment itself, it must not double. */
    @Test
    fun `Neptun categories prefix is not doubled`() {
        assertEquals(
            "https://www.neptun.mk/categories/84123493-BEKO-65-BIQ-8000",
            Network.storeUrl(
                "Neptun",
                StoreOffer(url = "https://www.neptun.mk/categories/84123493-BEKO-65-BIQ-8000"),
            ),
        )
    }

    /** No identifier at all means no button, for every store. */
    @Test
    fun `missing identifier yields nothing`() {
        assertNull(Network.storeUrl("Anhoch", StoreOffer(price = 1000)))
        assertNull(Network.storeUrl("Setec", StoreOffer(price = 1000)))
        assertNull(Network.storeUrl("Neptun", StoreOffer(price = 1000)))
        assertNull(Network.storeUrl("Setec", StoreOffer(handle = "")))
    }

    /** Setec's handle must not be mistaken for another store's identifier. */
    @Test
    fun `handle is only read for Setec`() {
        assertNull(Network.storeUrl("Anhoch", StoreOffer(handle = "haier-h43k85gux")))
    }
}
