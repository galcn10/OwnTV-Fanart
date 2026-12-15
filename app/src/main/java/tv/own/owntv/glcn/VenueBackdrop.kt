package tv.own.owntv.glcn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import tv.own.owntv.R
import tv.own.owntv.core.sports.Venues
import tv.own.owntv.core.sports.model.Match
import tv.own.owntv.ui.theme.LocalStagePalette
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageText

/** glcn: the photo of where [m] is played (Wikimedia Commons, from owntv-sports-data), once the file is read. */
@Composable
fun venuePhoto(m: Match): Venues.VenuePhoto? {
    val read by Venues.version.collectAsStateWithLifecycle()
    return if (read < 0) null else Venues.photoOf(m)
}

/**
 * glcn: a stadium, arena or circuit behind a match's header or card: the photo filling the box, washed with the
 * page's own colour so every text on it keeps reading in both the light and the dark theme, and its author and
 * licence in a corner, as Commons asks. Nothing when there is no photo: the box looks as it always did.
 */
@Composable
fun BoxScope.VenueBackdrop(photo: Venues.VenuePhoto, radius: Dp, creditSize: Float = 12f, wash: Float = 0f) {
    val pal = LocalStagePalette.current
    val top = (if (pal.isLight) 0.66f else 0.52f) + wash
    val bottom = (if (pal.isLight) 0.88f else 0.84f) + wash / 2
    Box(Modifier.matchParentSize().clip(RoundedCornerShape(radius))) {
        coil3.compose.AsyncImage(
            model = photo.url, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(pal.page.copy(alpha = top), pal.page.copy(alpha = bottom)))))
        Text(
            stringResource(R.string.glcn_venue_photo_credit, photo.credit),
            style = stageText(creditSize, 500), color = StageColors.Dim, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomEnd).padding(horizontal = 14.mpx, vertical = 6.mpx),
        )
    }
}

/**
 * glcn: the court a tennis match is played on, when there is no photo of the tournament's ground: the surface told
 * from the tournament's name. A drawing, so it never shows a stadium from another country or another sport.
 */
fun courtOf(m: Match): TennisSurface? =
    if (m.sport == tv.own.owntv.core.sports.model.Sport.TENNIS && Venues.photoOf(m) == null) TennisSurface.of(m.leagueName) else null

/** glcn: a court seen from above in [surface]'s colour — lines, net — washed like [VenueBackdrop] so text reads on it. */
@Composable
fun BoxScope.CourtBackdrop(surface: TennisSurface, radius: Dp) {
    val pal = LocalStagePalette.current
    val top = if (pal.isLight) 0.55f else 0.42f
    val bottom = if (pal.isLight) 0.82f else 0.78f
    Box(Modifier.matchParentSize().clip(RoundedCornerShape(radius))) {
        Canvas(Modifier.matchParentSize()) {
            val tone = surface.tone
            drawRect(Color.Black.copy(alpha = 0.45f).compositeOver(tone))
            val s = size.width / COURT_VIEW_M
            val c = Offset(size.width / 2f, size.height / 2f)
            fun x(m: Float) = c.x + m * s
            fun y(m: Float) = c.y + m * s
            val halfL = 11.885f; val halfW = 5.485f; val single = 4.115f; val serve = 6.4f
            drawRect(tone, Offset(x(-halfL), y(-halfW)), Size(2 * halfL * s, 2 * halfW * s))
            val line = Color.White.copy(alpha = 0.55f)
            val w = (0.09f * s).coerceAtLeast(2f)
            fun seg(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(line, Offset(x(x1), y(y1)), Offset(x(x2), y(y2)), w)
            drawRect(line, Offset(x(-halfL), y(-halfW)), Size(2 * halfL * s, 2 * halfW * s), style = Stroke(w))
            seg(-halfL, -single, halfL, -single); seg(-halfL, single, halfL, single)
            seg(-serve, -single, -serve, single); seg(serve, -single, serve, single)
            seg(-serve, 0f, serve, 0f)
            drawLine(Color.White.copy(alpha = 0.8f), Offset(x(0f), y(-halfW - 0.9f)), Offset(x(0f), y(halfW + 0.9f)), w * 1.6f)
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(pal.page.copy(alpha = top), pal.page.copy(alpha = bottom)))))
    }
}

private const val COURT_VIEW_M = 25f
