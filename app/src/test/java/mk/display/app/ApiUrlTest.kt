package mk.display.app

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.runBlocking
import mk.display.app.data.remote.DisplayMkApi
import mk.display.app.data.remote.Network
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit

/**
 * What the app actually puts on the wire. These assert the request line, not a
 * parsed response, because the bugs they guard against are in URL building.
 */
class ApiUrlTest {

    private lateinit var server: MockWebServer
    private lateinit var api: DisplayMkApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(Network.json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(DisplayMkApi::class.java)
    }

    @After
    fun tearDown() = server.shutdown()

    private fun requestLine(body: String, call: suspend () -> Unit): String {
        server.enqueue(MockResponse().setBody(body))
        runBlocking { runCatching { call() } }
        return server.takeRequest().path!!
    }

    /*
     * Fourteen Philips models carry a slash in the model name, like
     * "43PFS6808/12". A raw slash would read as another path segment and the
     * server answers 404 for it, as checked against the live API. The slash has
     * to go out percent-encoded.
     */
    @Test
    fun `a model with a slash is encoded, not split into a path segment`() {
        val path = requestLine("{\"id\":\"x\"}") { api.tv("philips", "43PFS6808/12") }

        assertEquals("/api/tvs/philips/43PFS6808%2F12", path)
    }

    @Test
    fun `a plain model needs no encoding`() {
        val path = requestLine("{\"id\":\"x\"}") { api.tv("aiwa", "43N21") }

        assertEquals("/api/tvs/aiwa/43N21", path)
    }

    @Test
    fun `an empty search is left off the query rather than sent blank`() {
        val path = requestLine("{}") {
            api.tvs(search = null, brand = "SAMSUNG", size = 55, sort = "size-large")
        }

        assertEquals("/api/tvs?brand=SAMSUNG&size=55&sort=size-large&page=1&limit=24", path)
    }

    /** Cyrillic search terms have to survive the round trip. */
    @Test
    fun `a cyrillic search term is encoded`() {
        val path = requestLine("{}") { api.tvs(search = "телевизор") }

        assertEquals(
            "/api/tvs?search=%D1%82%D0%B5%D0%BB%D0%B5%D0%B2%D0%B8%D0%B7%D0%BE%D1%80" +
                "&sort=newest&page=1&limit=24",
            path,
        )
    }

    @Test
    fun `compare sends its ids comma separated`() {
        val path = requestLine("{\"items\":[]}") { api.byIds("a,b,c") }

        assertEquals("/api/tvs/by-id?ids=a%2Cb%2Cc", path)
    }

    @Test
    fun `articles ask for one section`() {
        val path = requestLine("{\"items\":[]}") { api.articles("edu") }

        assertEquals("/api/articles?section=edu", path)
    }

    @Test
    fun `an article is fetched by section and slug`() {
        val path = requestLine("{\"id\":\"x\",\"slug\":\"y\"}") {
            api.article("novosti", "xbox-cloud-gaming-samsung-2020-televizori")
        }

        assertEquals("/api/articles/novosti/xbox-cloud-gaming-samsung-2020-televizori", path)
    }
}
