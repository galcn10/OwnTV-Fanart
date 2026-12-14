package tv.own.owntv.glcn.ratings

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * glcn: the services' own logos, read from the app's assets/ratings folder when the repo carries them (the app ships
 * none by itself). A file is named after the source — imdb, tomatoes, metacritic, letterboxd — as PNG or WebP. A source
 * with no file is drawn as its mark, so a folder with only some logos still works.
 */
object RatingLogos {
    private var app: Context? = null
    private val found = HashMap<String, String>()
    private val cache = HashMap<String, ImageBitmap?>()

    fun init(context: Context) {
        app = context.applicationContext
        found.clear(); cache.clear()
        val assets = context.assets
        val names = runCatching { assets.list(FOLDER).orEmpty().toList() }.getOrDefault(emptyList())
        names.forEach { file ->
            val stem = file.substringBeforeLast('.').lowercase()
            val ext = file.substringAfterLast('.', missingDelimiterValue = "").lowercase()
            if (ext in EXTENSIONS) found[stem] = FOLDER + "/" + file
        }
    }

    fun any(): Boolean = found.isNotEmpty()

    /** The logo for [source] ("imdb", "tomatoes"…), or null when the repo has none for it. */
    fun bitmap(source: String): ImageBitmap? = cache.getOrPut(source) {
        val path = found[source] ?: return@getOrPut null
        runCatching { app?.assets?.open(path)?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
    }

    private const val FOLDER = "ratings"
    private val EXTENSIONS = setOf("png", "webp")
}
