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

/** The Macedonian month names, for the one place a date is shown. */
private val MONTHS = listOf(
    "јануари", "февруари", "март", "април", "мај", "јуни",
    "јули", "август", "септември", "октомври", "ноември", "декември",
)

/**
 * Articles carry an ISO date like "2026-11-23", which the site renders as
 * "23 ноември 2026". Parsed by hand rather than with a formatter, because the
 * JVM's Macedonian month names are the genitive form ("ноември" vs "ноември")
 * and would not match the site.
 *
 * Returns null for a missing or unreadable date, so the caller can leave the
 * line out instead of printing something wrong.
 */
fun formatArticleDate(date: String?): String? {
    val iso = date?.takeIf { it.length >= 10 } ?: return null
    val year = iso.substring(0, 4).toIntOrNull() ?: return null
    val month = iso.substring(5, 7).toIntOrNull() ?: return null
    val day = iso.substring(8, 10).toIntOrNull() ?: return null
    if (month !in 1..12) return null
    return "$day ${MONTHS[month - 1]} $year"
}

/**
 * /api/tvs пишува „Mini LED“, а /api/recommend го враќа истото како MINI_LED.
 * Истиот телевизор не смее да се чита на два начина, па вредноста од
 * препораките се преведува во пишувањето на каталогот. Вредност без долна
 * црта поминува недопрена, значи каталогот останува како што е.
 */
fun formatTechnology(value: String?): String? {
    val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (!raw.contains('_')) return raw
    return raw.split('_').filter { it.isNotEmpty() }.joinToString(" ") { part ->
        when (val upper = part.uppercase()) {
            "LED", "QLED", "OLED", "QNED", "ULED", "DLED", "RGB" -> upper
            "NANOCELL" -> "NanoCell"
            else -> upper.lowercase().replaceFirstChar { it.uppercase() }
        }
    }
}
