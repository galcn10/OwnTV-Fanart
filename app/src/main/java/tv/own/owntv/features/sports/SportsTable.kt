package tv.own.owntv.features.sports

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import tv.own.owntv.R
import tv.own.owntv.core.sports.model.StandingsRow
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageAccent
import tv.own.owntv.ui.theme.stageText

/** The number columns of a league table: P W D L GD Pts, each 51 wide. */
private val NumberColumn = 60.mpx

/** `# Team P W D L GD Pts`, 16.5 px dim. */
@Composable
internal fun StandingsHeader() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.mpx, vertical = 6.mpx), verticalAlignment = Alignment.CenterVertically) {
        Text("#", style = stageText(17.5f, 800), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(48.mpx))
        Text(stringResource(R.string.sports_table_team), style = stageText(17.5f, 800), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        listOf(
            R.string.sports_table_played, R.string.sports_table_won, R.string.sports_table_drawn,
            R.string.sports_table_lost, R.string.sports_table_difference, R.string.sports_table_points,
        ).forEach { Text(stringResource(it), style = stageText(17.5f, 800), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.width(NumberColumn)) }
    }
}

/** One table row; [highlight] (a side of the open match, a followed team) on accent 14%. */
@Composable
internal fun StandingsLine(row: StandingsRow, highlight: Boolean) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (highlight) Modifier.background(stageAccent.accent.copy(alpha = 0.14f), RoundedCornerShape(10.mpx)) else Modifier)
            .padding(horizontal = 12.mpx, vertical = 9.mpx),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // glcn: the zone ESPN notes for the place (promotion, play-off, relegation…) as a small bar before the rank.
        val zone = zoneInk(row.note)
        Box(Modifier.padding(end = 8.mpx).size(5.mpx, 30.mpx).background(zone ?: Color.Transparent, RoundedCornerShape(3.mpx)))
        Text(row.rank.toString(), style = stageText(21, 700), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(40.mpx))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.mpx), verticalAlignment = Alignment.CenterVertically) {
            Crest(row.team, 34)
            Text(row.team.shortName, style = stageText(21, if (highlight) 800 else 600), color = StageColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        listOf(row.played.toString(), row.won.toString(), row.drawn.toString(), row.lost.toString(), row.difference, row.points.toString()).forEachIndexed { i, v ->
            Text(v, style = stageText(21, if (i == 5) 800 else 500), color = if (i == 5) StageColors.Text else StageColors.Body, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.width(NumberColumn))
        }
    }
}

/** glcn: the colour of a table zone from ESPN's own note on it; null when the note says nothing we can colour. */
internal fun zoneInk(note: String?): Color? {
    val n = note?.lowercase() ?: return null
    return when {
        "descenso" in n || "relegat" in n || "descend" in n -> Color(0xFFEF5350)
        "play-off" in n || "playoff" in n || "play off" in n || "promoci" in n || "europa" in n || "conference" in n -> Color(0xFFFFB74D)
        "ascenso" in n || "promotion" in n || "champions" in n || "libertadores" in n || "ascend" in n -> Color(0xFF66BB6A)
        else -> Color(0xFF64B5F6)
    }
}

/**
 * glcn: what the coloured bars of a table mean — one entry per run of places the feed gives the same note
 * ("1–4 · Champions League"), in the bar's colour, so the colours are never a guess.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ZoneLegend(rows: List<StandingsRow>, modifier: Modifier = Modifier) {
    val runs = remember(rows) {
        val out = ArrayList<Triple<Int, Int, String>>()
        rows.sortedBy { it.rank }.forEach { r ->
            val n = r.note?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEach
            val last = out.lastOrNull()
            if (last != null && last.third == n && last.second == r.rank - 1) out[out.lastIndex] = Triple(last.first, r.rank, n)
            else out += Triple(r.rank, r.rank, n)
        }
        out
    }
    if (runs.isEmpty()) return
    FlowRow(
        modifier.fillMaxWidth().padding(horizontal = 12.mpx, vertical = 12.mpx),
        horizontalArrangement = Arrangement.spacedBy(22.mpx), verticalArrangement = Arrangement.spacedBy(8.mpx),
    ) {
        runs.forEach { (from, to, note) ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.mpx), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(5.mpx, 20.mpx).background(zoneInk(note) ?: Color.Transparent, RoundedCornerShape(3.mpx)))
                val places = if (from == to) from.toString() else "$from–$to"
                Text(
                    places + stringResource(R.string.content_epg_bits_separator) + note,
                    style = stageText(17, 600), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
