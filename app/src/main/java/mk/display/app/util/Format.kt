package mk.display.app.util

/**
 * The site writes prices as "25.999 ден." — a dot every three digits. Matching
 * it matters: the same number has to read the same in the app as on the page
 * the user came from.
 */
fun formatPrice(value: Int?): String {
    if (value == null) return "—"
    val digits = value.toString()
    val out = StringBuilder()
    for ((index, char) in digits.withIndex()) {
        if (index > 0 && (digits.length - index) % 3 == 0) out.append('.')
        out.append(char)
    }
    return out.toString()
}

/** Percent off, for a card that shows a struck-through regular price. */
fun discountPercent(price: Int?, regularPrice: Int?): Int? {
    if (price == null || regularPrice == null) return null
    if (regularPrice <= price) return null
    return ((regularPrice - price) * 100.0 / regularPrice).toInt()
}
