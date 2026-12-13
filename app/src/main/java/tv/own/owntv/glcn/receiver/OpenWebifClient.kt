package tv.own.owntv.glcn.receiver

import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** One recording on the receiver's disk. */
data class ReceiverMovie(
    val title: String,
    val channel: String,
    val description: String,
    val startSec: Long,
    val lengthSec: Long,
    val bytes: Long,
    val file: String,
    val sRef: String,
)

/** One timer on the receiver (a recording asked for, running or done). */
data class ReceiverTimer(
    val name: String,
    val channel: String,
    val sRef: String,
    val beginSec: Long,
    val endSec: Long,
    val eventId: Int,
    val disabled: Boolean,
    val running: Boolean,
)

/** Free and total bytes of the receiver's recording disk. */
data class ReceiverDisk(val freeBytes: Long, val totalBytes: Long)

/**
 * glcn: the few OpenWebif calls recording needs, spoken to an Enigma2 receiver. Every call returns a [Result]; nothing
 * throws to the caller and no address, user or password is ever logged. Blocking — call from a background dispatcher.
 */
class OpenWebifClient(private val config: ReceiverStore.Config, client: OkHttpClient? = null) {

    private val http = (client ?: OkHttpClient()).newBuilder()
        .connectTimeout(6, TimeUnit.SECONDS).readTimeout(12, TimeUnit.SECONDS).build()

    private val base: HttpUrl? = normalise(config.address)

    /** Where a recording is played from: the playback address if one was given, else the same one as the API. */
    private val playBase: HttpUrl? = config.playAddress.takeIf { it.isNotBlank() }?.let(::normalise) ?: base

    /** Answers with the receiver's name, proving address and password both work. */
    fun ping(): Result<String> = getJson("/api/about").mapCatching { o ->
        val info = o.optJSONObject("info")
        info?.optString("model").orEmpty().ifBlank { info?.optString("brand").orEmpty() }.ifBlank { "Enigma2" }
    }

    /** Channel name (lower-cased, simplified) → service reference, from every bouquet the receiver holds. */
    fun services(): Result<Map<String, String>> = getJson("/api/getallservices").mapCatching { o ->
        val out = LinkedHashMap<String, String>()
        val bouquets = o.optJSONArray("services") ?: return@mapCatching out
        for (i in 0 until bouquets.length()) {
            val subs = bouquets.getJSONObject(i).optJSONArray("subservices") ?: continue
            for (j in 0 until subs.length()) {
                val s = subs.getJSONObject(j)
                val ref = s.optString("servicereference")
                val name = s.optString("servicename")
                // A marker ("----TOP----") carries a reference too; a real service is not a marker.
                if (ref.isBlank() || name.isBlank() || name.startsWith("---") || ref.startsWith("1:64:")) continue
                out.putIfAbsent(simplify(name), ref)
            }
        }
        out
    }

    fun disk(): Result<ReceiverDisk> = getJson("/api/about").mapCatching { o ->
        val hdd = o.optJSONObject("info")?.optJSONArray("hdd")?.optJSONObject(0)
        ReceiverDisk(parseSize(hdd?.optString("free")), parseSize(hdd?.optString("capacity")))
    }

    fun timers(): Result<List<ReceiverTimer>> = getJson("/api/timerlist").mapCatching { o ->
        val arr = o.optJSONArray("timers") ?: return@mapCatching emptyList()
        (0 until arr.length()).map { arr.getJSONObject(it) }.map { t ->
            ReceiverTimer(
                name = t.optString("name"), channel = t.optString("servicename"),
                sRef = t.optString("serviceref"), beginSec = t.optLong("begin"), endSec = t.optLong("end"),
                eventId = t.optInt("eit"), disabled = t.optInt("disabled") == 1,
                running = t.optInt("state") == 2,
            )
        }
    }

    /** Asks the receiver to record [sRef] between the two instants (epoch seconds, padding already applied). */
    fun addTimer(sRef: String, name: String, beginSec: Long, endSec: Long, description: String = ""): Result<Unit> =
        getJson(
            "/api/timeradd",
            "sRef" to sRef, "begin" to beginSec.toString(), "end" to endSec.toString(),
            "name" to name, "description" to description, "disabled" to "0", "justplay" to "0",
            "afterevent" to "3", "dirname" to RECORDING_DIR, "tags" to "",
            "repeated" to "0",
        ).mapCatching { o -> check(o.optBoolean("result")) { o.optString("message").ifBlank { "refused" } } }

    fun deleteTimer(t: ReceiverTimer): Result<Unit> = getJson(
        "/api/timerdelete", "sRef" to t.sRef, "begin" to t.beginSec.toString(), "end" to t.endSec.toString(),
    ).mapCatching { o -> check(o.optBoolean("result")) { "refused" } }

    /** Starts recording what [sRef] is airing now. */
    fun recordNow(sRef: String): Result<Unit> = getJson("/api/recordnow", "sRef" to sRef, "recordnow" to "infinite")
        .mapCatching { o -> check(o.optBoolean("result")) { "refused" } }

    fun movies(): Result<List<ReceiverMovie>> = getJson("/api/movielist", "dirname" to RECORDING_DIR).mapCatching { o ->
        val arr = o.optJSONArray("movies") ?: return@mapCatching emptyList()
        (0 until arr.length()).map { arr.getJSONObject(it) }.map { m ->
            ReceiverMovie(
                title = m.optString("eventname").ifBlank { m.optString("title") },
                channel = m.optString("servicename"), description = m.optString("description"),
                startSec = m.optLong("recordingtime"), lengthSec = parseLength(m.optString("length")),
                bytes = m.optLong("filesize"), file = m.optString("filename"), sRef = m.optString("serviceref"),
            )
        }.sortedByDescending { it.startSec }
    }

    fun deleteMovie(m: ReceiverMovie): Result<Unit> = getJson("/api/moviedelete", "sRef" to m.sRef)
        .mapCatching { o -> check(o.optBoolean("result")) { "refused" } }

    /** The URL a player opens for [m] (OpenWebif's /file, which sends the whole file and accepts ranges). */
    fun playUrl(m: ReceiverMovie): String? {
        val b = playBase ?: return null
        return b.newBuilder().encodedPath("/file").addQueryParameter("file", m.file)
            .build().toString()
    }

    private val streamHttp = http.newBuilder().readTimeout(40, TimeUnit.SECONDS).build()

    /** Why the last [openFile] failed, for the beta's on-screen note. */
    @Volatile var lastError: String = ""

    /** The `/file` address for [file] and the credentials header value (null when none), for a plain-socket read. */
    fun fileTarget(file: String): Pair<HttpUrl, String?>? {
        val b = playBase ?: return null
        val url = b.newBuilder().encodedPath("/file").addQueryParameter("file", file).build()
        val auth = if (config.user.isBlank()) null else Credentials.basic(config.user, config.password)
        return url to auth
    }

    /** Opens [file] on the receiver for a stream, with the credentials and the player's [range]; the caller closes it. */
    fun openFile(file: String, range: String?): okhttp3.Response? = runCatching {
        val b = playBase ?: return null
        val url = b.newBuilder().encodedPath("/file").addQueryParameter("file", file).build()
        val req = Request.Builder().url(url).header("Accept-Encoding", "identity").apply {
            if (!range.isNullOrBlank()) header("Range", range)
            if (config.user.isNotBlank()) header("Authorization", Credentials.basic(config.user, config.password))
        }.build()
        streamHttp.newCall(req).execute()
    }.onFailure { lastError = it.javaClass.simpleName + " " + it.message.orEmpty().take(70) }.getOrNull()

    /** The credentials as the player's header block (`Key: Value`), empty when the receiver needs none. */
    fun playHeaders(): String? =
        if (config.user.isBlank()) null else "Authorization: " + Credentials.basic(config.user, config.password)

    /** The headers that carry the credentials, for a player that takes headers instead. */
    fun authHeader(): Map<String, String> =
        if (config.user.isBlank()) emptyMap() else mapOf("Authorization" to Credentials.basic(config.user, config.password))

    private fun getJson(path: String, vararg query: Pair<String, String>): Result<JSONObject> = runCatching {
        val root = base ?: error("no address")
        val url = root.newBuilder().encodedPath(path).apply { query.forEach { (k, v) -> addQueryParameter(k, v) } }.build()
        val req = Request.Builder().url(url).apply {
            if (config.user.isNotBlank()) header("Authorization", Credentials.basic(config.user, config.password))
        }.build()
        http.newCall(req).execute().use { r ->
            check(r.isSuccessful) { "http ${r.code}" }
            JSONObject(r.body?.string().orEmpty())
        }
    }

    companion object {
        const val RECORDING_DIR = "/media/hdd/movie/"

        /** Accepts `host`, `host:port`, or a full URL; plain http unless the address says https. */
        fun normalise(raw: String): HttpUrl? {
            val t = raw.trim().trimEnd('/')
            if (t.isEmpty()) return null
            return (if ("://" in t) t else "http://$t").toHttpUrlOrNull()
        }

        /** The key channels are matched by: lower case, no accents, no quality tag, no spaces or marks. */
        fun simplify(name: String): String = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").lowercase()
            .replace(Regex("\\b(fhd|uhd|4k|hd|sd)\\b"), "")
            .replace(Regex("[^a-z0-9+]"), "")

        private fun parseSize(s: String?): Long {
            val m = Regex("([0-9.,]+)\\s*([KMGT]?)B?", RegexOption.IGNORE_CASE).find(s.orEmpty()) ?: return 0
            val n = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return 0
            val mult = when (m.groupValues[2].uppercase()) { "K" -> 1L shl 10; "M" -> 1L shl 20; "G" -> 1L shl 30; "T" -> 1L shl 40; else -> 1L }
            return (n * mult).toLong()
        }

        /** "1:45:03", "45:03" or "45 min" → seconds. */
        private fun parseLength(s: String): Long {
            if (':' in s) return s.split(':').mapNotNull { it.trim().toLongOrNull() }.fold(0L) { acc, v -> acc * 60 + v }
            return (s.filter { it.isDigit() }.toLongOrNull() ?: 0L) * 60
        }
    }
}
