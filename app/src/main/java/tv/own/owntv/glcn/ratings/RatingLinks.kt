package tv.own.owntv.glcn.ratings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.tv.material3.Text
import tv.own.owntv.R
import tv.own.owntv.core.companion.CompanionLink
import tv.own.owntv.ui.stage.StageButton
import tv.own.owntv.ui.stage.StagePopup
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageText

/** One page of a title on a ratings site: the site's name and the address a QR code carries. */
data class RatingLink(val label: String, val url: String)

/**
 * glcn: where a title's scores live on the web, one address per service. A TV has no browser, so Options › "Scores on
 * the web" shows them as QR codes, asked for and never on screen by themselves. IMDb and Letterboxd go to the title
 * itself (IMDb id, TMDB id); Rotten Tomatoes and Metacritic to their search for it, as the page needs the site's own slug.
 */
object RatingLinks {
    var request by mutableStateOf<Request?>(null)

    data class Request(val title: String, val links: List<RatingLink>)

    fun open(title: String, tmdbId: Int, imdbId: String?, isTv: Boolean) {
        val q = android.net.Uri.encode(title)
        val imdb = imdbId?.takeIf { it.isNotBlank() }?.let { "https://www.imdb.com/title/$it/" } ?: "https://www.imdb.com/find/?q=$q"
        val links = buildList {
            add(RatingLink("IMDb", imdb))
            add(RatingLink("Rotten Tomatoes", "https://www.rottentomatoes.com/search?search=$q"))
            add(RatingLink("Metacritic", "https://www.metacritic.com/search/$q/"))
            if (!isTv && tmdbId > 0) add(RatingLink("Letterboxd", "https://letterboxd.com/tmdb/$tmdbId/"))
        }
        request = Request(title, links)
    }
}

/** Drawn once by the shell; shows nothing until [RatingLinks.open] is called. */
@Composable
fun RatingLinksHost() {
    val req = RatingLinks.request ?: return
    val close = remember { FocusRequester() }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(60); runCatching { close.requestFocus() } }
    val dismiss = { RatingLinks.request = null }
    StagePopup(
        onDismiss = dismiss,
        title = stringResource(R.string.glcn_ratinglinks_title),
        body = req.title,
        width = 1000.mpx,
        buttons = {
            StageButton(stringResource(R.string.glcn_star_close), onClick = dismiss, height = 56.mpx, textSize = 19, modifier = Modifier.focusRequester(close))
        },
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.mpx), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(22.mpx)) {
                req.links.forEach { link ->
                    val qr = remember(link.url) { CompanionLink.renderQr(link.url) }
                    Column(Modifier.width(170.mpx), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.mpx)) {
                        Box(Modifier.size(150.mpx).clip(RoundedCornerShape(14.mpx)).background(Color.White).padding(8.mpx)) {
                            if (qr != null) Image(bitmap = qr.asImageBitmap(), contentDescription = link.label, modifier = Modifier.fillMaxSize())
                        }
                        Text(link.label, style = stageText(17, 700), color = StageColors.Text, textAlign = TextAlign.Center)
                    }
                }
            }
            Text(stringResource(R.string.glcn_ratinglinks_scan), style = stageText(15, 500), color = StageColors.Muted)
        }
    }
}
