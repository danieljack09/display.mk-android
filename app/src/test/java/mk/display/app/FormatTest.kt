package mk.display.app

import mk.display.app.util.discountPercent
import mk.display.app.util.formatPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatTest {

    /*
     * The site writes 25999 as "25.999". If the app ever drifts from that, the
     * same TV reads as a different price in two places, which is the one thing
     * a price comparison must not do.
     */
    @Test
    fun `prices group in threes with a dot`() {
        assertEquals("999", formatPrice(999))
        assertEquals("7.499", formatPrice(7499))
        assertEquals("25.999", formatPrice(25999))
        assertEquals("131.999", formatPrice(131999))
        assertEquals("1.000.000", formatPrice(1000000))
    }

    @Test
    fun `a missing price shows an em dash, not zero`() {
        assertEquals("—", formatPrice(null))
    }

    @Test
    fun `discount is only shown when the regular price is genuinely higher`() {
        assertEquals(21, discountPercent(25999, 32999))
        assertNull(discountPercent(25999, 25999))
        assertNull(discountPercent(25999, 19999))
        assertNull(discountPercent(25999, null))
        assertNull(discountPercent(null, 32999))
    }
}
