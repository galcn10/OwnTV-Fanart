package tv.own.owntv.glcn

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * glcn: which file to play when an Emby server holds the same title more than once — the 4K and the 1080 of one film.
 *
 * Until now the server's first media source was taken, whichever that happened to be, so a 4K remux could sit on the
 * server untouched while the 1080 played. The choice is made before the stream starts and costs one PlaybackInfo
 * call, the same one Emby's own app makes, and only for a title that really has more than one file.
 */
enum class EmbyPick {
    /** The biggest picture the server has. */
    BEST,

    /** The best that is no taller than 1080, for a slow line or a box that struggles with 4K. */
    UPTO_1080,
}

object EmbyVersion {
    var pick by mutableStateOf(EmbyPick.BEST)
        private set
    private var app: Context? = null

    fun init(context: Context) {
        app = context.applicationContext
        val name = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
        pick = EmbyPick.entries.firstOrNull { it.name == name } ?: EmbyPick.BEST
    }

    fun set(value: EmbyPick) {
        pick = value
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putString(KEY, value.name)?.apply()
    }

    /**
     * The file to play out of [versions] (which [tv.own.owntv.core.emby.EmbyPlayback.versionsOf] already returns
     * biggest first), or null to leave the server's own choice alone.
     */
    fun choose(versions: List<tv.own.owntv.core.emby.EmbyPlayback.Version>): tv.own.owntv.core.emby.EmbyPlayback.Version? {
        if (versions.size < 2) return null
        return when (pick) {
            EmbyPick.BEST -> versions.first()
            // Nothing at or below 1080 means every file is taller: take the smallest of them rather than none.
            EmbyPick.UPTO_1080 -> versions.firstOrNull { it.height in 1..1080 } ?: versions.last()
        }
    }

    /**
     * The file chosen by hand for one title, from its page, or null when none was. It wins over [pick]: a 4K that
     * stutters on this box is a fact about that film, not a reason to change what every other film does.
     */
    fun chosenFor(contentKey: String?): String? =
        contentKey?.let { app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.getString(ONE + it, null) }

    fun rememberFor(contentKey: String?, versionId: String) {
        val key = contentKey ?: return
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putString(ONE + key, versionId)?.apply()
    }

    /** Back to whatever [pick] says for this title. */
    fun forget(contentKey: String?) {
        val key = contentKey ?: return
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.remove(ONE + key)?.apply()
    }

    /**
     * glcn: the version chosen for a whole series, as a shape rather than as a file.
     *
     * Every episode is its own item on the server with its own media source ids, so the 4K file picked on episode
     * one cannot name the file to play on episode two. What carries over is what the person actually chose -- how
     * tall it is and which range it carries -- and each episode then plays whichever of its own files wears that
     * shape. An episode the server only holds in one size, or in none that matches, falls back to [choose], so a
     * season with a stray 1080 episode plays it instead of refusing.
     */
    fun shapeFor(seriesKey: String?): String? =
        seriesKey?.let { app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.getString(SHOW + it, null) }

    fun rememberShapeFor(seriesKey: String?, version: tv.own.owntv.core.emby.EmbyPlayback.Version) {
        val key = seriesKey ?: return
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putString(SHOW + key, shapeOf(version))?.apply()
    }

    /** Back to whatever [pick] says for this series. */
    fun forgetShape(seriesKey: String?) {
        val key = seriesKey ?: return
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.remove(SHOW + key)?.apply()
    }

    /** Whichever of [versions] wears [shape], or null to let [choose] decide for this episode. */
    fun matching(
        shape: String?,
        versions: List<tv.own.owntv.core.emby.EmbyPlayback.Version>,
    ): tv.own.owntv.core.emby.EmbyPlayback.Version? {
        val want = shape ?: return null
        if (versions.isEmpty()) return null
        versions.firstOrNull { shapeOf(it) == want }?.let { return it }
        // The range can differ from one episode to the next; the height is the part they asked for.
        val height = want.substringBefore(SHAPE_SEP).toIntOrNull() ?: return null
        return versions.firstOrNull { it.height == height }
    }

    fun shapeOf(version: tv.own.owntv.core.emby.EmbyPlayback.Version): String =
        version.height.toString() + SHAPE_SEP + version.range.lowercase()

    private const val FILE = "glcn_emby_version"
    private const val KEY = "pick"
    private const val ONE = "one_"
    private const val SHOW = "show_"
    private const val SHAPE_SEP = "|"
}
