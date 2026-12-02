package mk.display.app.data.remote

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit

object Network {

    const val BASE_URL = "https://display.mk/"

    /** Image and store paths come back relative; the UI needs absolute URLs. */
    fun absoluteUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        return when {
            path.startsWith("http://") || path.startsWith("https://") -> path
            path.startsWith("/") -> "https://display.mk$path"
            else -> "https://display.mk/$path"
        }
    }

    /*
     * The API hands back a raw per-store identifier, not a usable link: Anhoch
     * sends a bare slug, Setec a Shopify `handle`, and Neptun an absolute URL
     * whose path is only a real page under /categories/. Assembling them is
     * the client's job, and the display.mk web frontend carries the same four
     * branches; if a retailer changes its scheme, both have to change.
     */
    fun storeUrl(store: String, offer: StoreOffer): String? = when (store) {
        "Anhoch" -> offer.url?.takeIf { it.isNotBlank() }
            ?.let { "https://www.anhoch.com/products/$it" }

        "Setec" -> offer.handle?.takeIf { it.isNotBlank() }
            ?.let { "https://setec.mk/products/$it" }

        /*
         * Neptun's value is already absolute but its path is only a page under
         * /categories/, so the host comes off and goes back on. Stripping a
         * category segment the server may start sending keeps it from being
         * doubled.
         */
        "Neptun" -> offer.url?.takeIf { it.isNotBlank() }
            ?.removePrefix("https://www.neptun.mk/")
            ?.removePrefix("https://neptun.mk/")
            ?.removePrefix("categories/")
            ?.let { "https://www.neptun.mk/categories/$it" }

        /*
         * DDStore sends a complete link. A store added server-side gets the
         * same benefit of the doubt, but only if its value is already a usable
         * URL: passing a bare slug to absoluteUrl would point it at display.mk
         * and produce exactly the dead link this function exists to prevent.
         */
        else -> offer.url?.takeIf {
            it.startsWith("https://") || it.startsWith("http://")
        }
    }

    val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    fun create(): DisplayMkApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(DisplayMkApi::class.java)
    }
}
