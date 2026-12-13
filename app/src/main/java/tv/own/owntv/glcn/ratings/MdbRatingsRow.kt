package tv.own.owntv.glcn.ratings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.Text
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageText

/**
 * glcn: the scores MDBList holds for a title, as small chips beside the TMDB star. Nothing shows until the person has
 * put their key in Settings, and nothing while the answer is on its way or empty — the row never takes space for a wait.
 */
@Composable
fun MdbRatingsRow(tmdbId: Int?, show: Boolean, ink: Color, chip: Color, modifier: Modifier = Modifier) {
    if (tmdbId == null || !MdbListStore.on) return
    val ratings by produceState<List<MdbRating>>(emptyList(), tmdbId, show, MdbListStore.key) {
        value = MdbListClient.ratings(tmdbId, show).orEmpty()
    }
    if (ratings.isEmpty()) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.mpx), verticalAlignment = Alignment.CenterVertically) {
        ratings.forEach { r ->
            Row(
                Modifier.clip(RoundedCornerShape(8.mpx)).background(chip).padding(horizontal = 10.mpx, vertical = 3.mpx),
                horizontalArrangement = Arrangement.spacedBy(6.mpx), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(r.label, style = stageText(15, 800), color = ink.copy(alpha = 0.7f), maxLines = 1)
                Text(r.text, style = stageText(17, 700), color = ink, maxLines = 1)
            }
        }
    }
}
