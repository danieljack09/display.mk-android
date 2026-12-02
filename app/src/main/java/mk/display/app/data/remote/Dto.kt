package mk.display.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * These mirror the display.mk JSON exactly. Every optional field is nullable
 * with a default, because the catalogue is assembled from four retailers and a
 * missing spec is normal rather than an error.
 */

@Serializable
data class StoreOffer(
    val price: Int? = null,
    val regularPrice: Int? = null,
    val inStock: Boolean = false,
    val image: String? = null,
    val url: String? = null,
    /* Setec names its product slug `handle`; no other retailer sends it. */
    val handle: String? = null,
)

@Serializable
data class TvDto(
    val id: String,
    val brand: String = "",
    val model: String = "",
    val size: Int? = null,
    val technology: String? = null,
    val resolution: String? = null,
    val refreshRate: Int? = null,
    val year: Int? = null,
    val os: String? = null,
    val hdr: Boolean = false,
    val dolbyVision: Boolean = false,
    val hdmi: Int? = null,
    val usb: Int? = null,
    val vrr: Boolean = false,
    val allm: Boolean = false,
    val pictureProcessor: String? = null,
    val hdrFormats: List<String> = emptyList(),
    val brightness: String? = null,
    val audioPower: Int? = null,
    val audioChannels: String? = null,
    val dolbyAtmos: Boolean = false,
    val freeSync: Boolean = false,
    val gSync: Boolean = false,
    val image: String? = null,
    val stores: Map<String, StoreOffer> = emptyMap(),
    val specsSource: String? = null,
    val specialFeatures: List<String> = emptyList(),
)

@Serializable
data class TvPage(
    val items: List<TvDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 12,
    val hasMore: Boolean = false,
)

@Serializable
data class BrandCount(val brand: String, val count: Int = 0)

@Serializable
data class SizeCount(val size: Int, val count: Int = 0)

@Serializable
data class TechnologyCount(val technology: String, val count: Int = 0)

@Serializable
data class FiltersDto(
    val total: Int = 0,
    val brands: List<BrandCount> = emptyList(),
    val sizes: List<SizeCount> = emptyList(),
    val technologies: List<TechnologyCount> = emptyList(),
    val stores: List<String> = emptyList(),
)

@Serializable
data class TvListByIds(val items: List<TvDto> = emptyList())

/* ---------------------------------------------------------------- *
 * Одбери ТВ — the quiz
 * ---------------------------------------------------------------- */

@Serializable
data class BudgetOption(
    val id: String,
    val label: String,
    val min: Int = 0,
    val max: Int? = null,
)

@Serializable
data class QuizOptions(
    val brands: List<BrandCount> = emptyList(),
    val budgets: List<BudgetOption> = emptyList(),
    val catalogueSize: Int = 0,
)

@Serializable
data class BudgetAnswer(val id: String, val min: Int, val max: Int)

@Serializable
data class GamingWishes(
    val hz120: Boolean = false,
    val vrr: Boolean = false,
    val allm: Boolean = false,
)

@Serializable
data class RecommendRequest(
    val distance: String? = null,
    val light: String? = null,
    val use: String? = null,
    val priority: String? = null,
    val preferredSize: Int? = null,
    val budget: BudgetAnswer? = null,
    val brands: List<String> = emptyList(),
    val gamingWishes: GamingWishes = GamingWishes(),
    val extra: Int = 0,
    val sort: String = "match",
)

/*
 * A quiz pick carries a catalogue entry, not the same object as /api/tvs.
 * It is flatter: the four retailer offers are already merged and sorted, and
 * `price` is the cheapest one in stock.
 */
@Serializable
data class CatalogueOffer(
    val store: String = "",
    val price: Int? = null,
    val regularPrice: Int? = null,
    val inStock: Boolean = false,
    val url: String? = null,
)

@Serializable
data class GamingInfo(
    val vrr: Boolean = false,
    val allm: Boolean = false,
    val hdmi21: Boolean = false,
    val highRefresh: Boolean = false,
    val known: Boolean = false,
)

@Serializable
data class CatalogueTv(
    val id: String,
    val brand: String = "",
    val model: String = "",
    val image: String? = null,
    val size: Int? = null,
    val technology: String? = null,
    val resolution: String? = null,
    val refreshRate: Int? = null,
    val os: String? = null,
    val gaming: GamingInfo = GamingInfo(),
    val offers: List<CatalogueOffer> = emptyList(),
    val price: Int? = null,
    val inStock: Boolean = false,
    val storeCount: Int = 0,
)

@Serializable
data class Pick(
    val kind: String? = null,
    val reasons: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val advantage: String? = null,
    val tradeoff: String? = null,
    val gaps: List<String> = emptyList(),
    val tv: CatalogueTv,
    val extraCost: Int? = null,
    val extraPercent: Int? = null,
)

@Serializable
data class RelaxHint(
    val constraint: String? = null,
    val cheapest: Int? = null,
    val size: Int? = null,
)

@Serializable
data class RecommendResponse(
    val picks: List<Pick> = emptyList(),
    val more: List<Pick> = emptyList(),
    val moreAvailable: Int = 0,
    val blocked: String? = null,
    val relax: RelaxHint? = null,
    val consideredCount: Int = 0,
    val brandNote: String? = null,
    val sizeNote: String? = null,
    val stretch: Pick? = null,
)

@Serializable
data class ApiError(@SerialName("error") val error: String? = null)
