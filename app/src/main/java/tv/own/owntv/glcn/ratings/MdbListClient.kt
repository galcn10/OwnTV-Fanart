package tv.own.owntv.glcn.ratings

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** One score from one source, ready to show: [label] ("IMDb"), [text] ("7.8", "93%"). */
data class MdbRating(val source: String, val label: String, val text: String)

/**
 * glcn: the scores MDBList holds for a film or show, by its TMDB id. Four are kept — IMDb, Rotten Tomatoes (critics),
 * Metacritic and Letterboxd. Answers are remembered on the device for a week (a miss for a day), so a title is asked
 * for once; a refused or failed call answers null and is asked again later, never turned into an error on screen.
 */
object MdbListClient {
    private val http = OkHttpClient.Builder().connectTimeout(6, TimeUnit.SECONDS).readTimeout(8, TimeUnit.SECONDS).build()
    private val memory = ConcurrentHashMap<String, List<MdbRating>>()
    private var prefs: android.content.SharedPreferences? = null

    fun init(context: Context) { prefs = context.getSharedPreferences("glcn_mdblist_ratings", Context.MODE_PRIVATE) }

    /** The key changed: what was remembered may have been refused before, or belong to nobody now. */
    fun forget() { memory.clear(); prefs?.edit()?.clear()?.apply() }

    suspend fun ratings(tmdbId: Int, show: Boolean): List<MdbRating>? = withContext(Dispatchers.IO) {
        val apiKey = MdbListStore.key.takeIf { it.isNotBlank() } ?: return@withContext null
        val id = (if (show) "show/" else "movie/") + tmdbId
        memory[id]?.let { return@withContext it }
        stored(id)?.let { memory[id] = it; return@withContext it }
        val url = "https://api.mdblist.com/tmdb/$id".toHttpUrlOrNull()?.newBuilder()?.addQueryParameter("apikey", apiKey)?.build()
            ?: return@withContext null
        val body = runCatching {
            http.newCall(Request.Builder().url(url).build()).execute().use { r ->
                when {
                    r.isSuccessful -> r.body?.string()
                    r.code == 404 -> "{}"
                    else -> null
                }
            }
        }.getOrNull() ?: return@withContext null
        val list = parse(body)
        memory[id] = list
        keep(id, list)
        list
    }

    private fun parse(body: String): List<MdbRating> {
        val arr = runCatching { JSONObject(body).optJSONArray("ratings") }.getOrNull() ?: return emptyList()
        val bySource = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.associateBy { it.optString("source") }
        return ORDER.mapNotNull { (source, label) ->
            val o = bySource[source] ?: return@mapNotNull null
            val value = o.optDouble("value", Double.NaN)
            val score = o.optDouble("score", Double.NaN)
            val text = when (source) {
                "imdb", "letterboxd" -> value.takeUnless { it.isNaN() || it <= 0 }?.let { "%.1f".format(java.util.Locale.US, it) }
                else -> score.takeUnless { it.isNaN() || it <= 0 }?.let { it.toInt().toString() + if (source == "tomatoes") "%" else "" }
            } ?: return@mapNotNull null
            MdbRating(source, label, text)
        }
    }

    private fun keep(id: String, list: List<MdbRating>) {
        val json = JSONArray().apply { list.forEach { put(JSONObject().put("s", it.source).put("l", it.label).put("t", it.text)) } }
        prefs?.edit()?.putString(id, System.currentTimeMillis().toString() + "|" + json.toString())?.apply()
    }

    private fun stored(id: String): List<MdbRating>? {
        val raw = prefs?.getString(id, null) ?: return null
        val sep = raw.indexOf('|')
        if (sep < 0) return null
        val at = raw.substring(0, sep).toLongOrNull() ?: return null
        val arr = runCatching { JSONArray(raw.substring(sep + 1)) }.getOrNull() ?: return null
        val list = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map { MdbRating(it.optString("s"), it.optString("l"), it.optString("t")) }
        val ttl = if (list.isEmpty()) DAY_MS else WEEK_MS
        return list.takeIf { System.currentTimeMillis() - at < ttl }
    }

    private val ORDER = listOf("imdb" to "IMDb", "tomatoes" to "RT", "metacritic" to "Metacritic", "letterboxd" to "Letterboxd")
    private const val DAY_MS = 24L * 60 * 60 * 1000
    private const val WEEK_MS = 7 * DAY_MS
}
