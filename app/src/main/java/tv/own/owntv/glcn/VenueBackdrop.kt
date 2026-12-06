package tv.own.owntv.glcn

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
import androidx.compose.ui.graphics.Brush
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
fun BoxScope.VenueBackdrop(photo: Venues.VenuePhoto, radius: Dp, creditSize: Float = 12f) {
    val pal = LocalStagePalette.current
    val top = if (pal.isLight) 0.66f else 0.52f
    val bottom = if (pal.isLight) 0.88f else 0.84f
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
