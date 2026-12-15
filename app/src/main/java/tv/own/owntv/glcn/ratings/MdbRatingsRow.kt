package tv.own.owntv.glcn.ratings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
                if (MdbListStore.look != MdbListStore.LOOK_TEXT) RatingMark(r, ink, MdbListStore.look == MdbListStore.LOOK_LOGOS) else {
                    Text(r.label, style = stageText(15, 800), color = ink.copy(alpha = 0.7f), maxLines = 1)
                    Text(r.text, style = stageText(17, 700), color = ink, maxLines = 1)
                }
            }
        }
    }
}

/** glcn: a service's mark in its own colours, drawn here (no logo files): IMDb tag, tomato, Metacritic square, Letterboxd dots. */
@Composable
private fun RatingMark(r: MdbRating, ink: Color, official: Boolean) {
    val score: @Composable () -> Unit = { Text(r.text, style = stageText(17, 700), color = ink, maxLines = 1) }
    val logo = if (official) RatingLogos.bitmap(r.source) else null
    if (logo != null) {
        androidx.compose.foundation.Image(
            bitmap = logo, contentDescription = r.label, contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            modifier = Modifier.height(22.mpx).widthIn(max = 60.mpx),
        )
        score()
        return
    }
    when (r.source) {
        SRC_IMDB -> {
            Box(Modifier.clip(RoundedCornerShape(4.mpx)).background(Color(0xFFF5C518)).padding(horizontal = 6.mpx, vertical = 1.mpx)) {
                Text(r.label, style = stageText(14, 900), color = Color.Black, maxLines = 1)
            }
            score()
        }
        SRC_TOMATO -> {
            Box(Modifier.size(18.mpx).clip(CircleShape).background(Color(0xFFFA320A)))
            score()
        }
        SRC_METACRITIC -> {
            val n = r.text.toIntOrNull() ?: 0
            val tint = if (n >= 61) Color(0xFF66CC33) else if (n >= 40) Color(0xFFFFCC33) else Color(0xFFFF3B30)
            Box(Modifier.clip(RoundedCornerShape(4.mpx)).background(tint).padding(horizontal = 7.mpx, vertical = 1.mpx)) {
                Text(r.text, style = stageText(16, 900), color = Color.Black, maxLines = 1)
            }
        }
        else -> {
            Row(horizontalArrangement = Arrangement.spacedBy(2.mpx), verticalAlignment = Alignment.CenterVertically) {
                listOf(Color(0xFFFF8000), Color(0xFF00E054), Color(0xFF40BCF4)).forEach { Box(Modifier.size(12.mpx).clip(CircleShape).background(it)) }
            }
            score()
        }
    }
}

private const val SRC_IMDB = "imdb"
private const val SRC_TOMATO = "tomatoes"
private const val SRC_METACRITIC = "metacritic"
