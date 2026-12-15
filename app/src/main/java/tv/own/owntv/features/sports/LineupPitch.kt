package tv.own.owntv.features.sports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import tv.own.owntv.core.sports.model.Lineup
import tv.own.owntv.core.sports.model.LineupPlayer
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageText

/**
 * glcn: a side's starting eleven on a pitch — goalkeeper at the foot, the attack at the top, the lines the
 * formation gives (4-2-3-1: four, two, three, one) and each line's players left to right by their position.
 * [pitchRows] returns null when the formation or the positions do not add up, and the page then keeps its list.
 */
@Composable
internal fun LineupPitch(lineup: Lineup, modifier: Modifier = Modifier) {
    val rows = pitchRows(lineup) ?: return
    val line = Color.White.copy(alpha = 0.55f)
    Box(
        modifier.fillMaxWidth().aspectRatio(1.4f).clip(RoundedCornerShape(18.mpx))
            .background(Brush.verticalGradient(listOf(Color(0xFF2E7D4F), Color(0xFF3A8F5C), Color(0xFF2E7D4F)))),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val m = w * 0.04f
            val stroke = Stroke(width = 2.5f)
            drawRect(line, Offset(m, m), Size(w - 2 * m, h - 2 * m), style = stroke)
            drawLine(line, Offset(m, h / 2), Offset(w - m, h / 2), strokeWidth = 2.5f)
            drawCircle(line, radius = w * 0.14f, center = Offset(w / 2, h / 2), style = stroke)
            val boxW = w * 0.56f
            val boxH = h * 0.15f
            drawRect(line, Offset((w - boxW) / 2, m), Size(boxW, boxH), style = stroke)
            drawRect(line, Offset((w - boxW) / 2, h - m - boxH), Size(boxW, boxH), style = stroke)
            val smallW = w * 0.28f
            val smallH = h * 0.06f
            drawRect(line, Offset((w - smallW) / 2, m), Size(smallW, smallH), style = stroke)
            drawRect(line, Offset((w - smallW) / 2, h - m - smallH), Size(smallW, smallH), style = stroke)
        }
        // The attack at the top: the rows come goalkeeper first, so they are laid out from the last one.
        Column(Modifier.fillMaxSize().padding(vertical = 10.mpx), verticalArrangement = Arrangement.SpaceEvenly) {
            rows.asReversed().forEach { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.mpx), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    row.forEach { p -> PitchPlayer(p) }
                }
            }
        }
    }
}

@Composable
private fun PitchPlayer(p: LineupPlayer) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 2.mpx)) {
        Box(
            Modifier.size(30.mpx).clip(CircleShape).background(if (p.subbedOut) Color.White.copy(alpha = 0.6f) else Color.White)
                .border(1.5.mpx, Color(0xFF1B4D31), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(p.jersey.orEmpty(), style = stageText(13, 800), color = Color(0xFF1B4D31), maxLines = 1) }
        Text(
            p.name.trim().substringAfterLast(' '), style = stageText(12, 700), color = Color.White,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            // glcn: a dark pill behind the name, so it reads over the pitch's lines and the centre circle.
            modifier = Modifier.padding(top = 2.mpx).background(Color(0x99103D25), RoundedCornerShape(6.mpx)).padding(horizontal = 4.mpx),
        )
    }
}

/** The eleven in lines, goalkeeper first, or null if the formation does not split them. */
internal fun pitchRows(lineup: Lineup): List<List<LineupPlayer>>? {
    val counts = lineup.formation?.split('-')?.map { it.trim().toIntOrNull() ?: return null } ?: return null
    val starters = lineup.starters
    if (starters.size != 11 || counts.sum() != 10 || counts.any { it < 1 }) return null
    val keeper = starters.firstOrNull { depth(it.position) == 0 } ?: return null
    // Stable: players of the same depth keep ESPN's order.
    val field = starters.filter { it !== keeper }.sortedBy { depth(it.position) }
    var at = 0
    val rows = mutableListOf(listOf(keeper))
    for (n in counts) {
        rows += field.subList(at, at + n).sortedBy { side(it.position) }
        at += n
    }
    return rows
}

/** How far up the pitch a position plays: 0 goalkeeper … 5 striker; unknown ones sit in midfield. */
private fun depth(position: String?): Int {
    val p = position?.uppercase().orEmpty().substringBefore('-')
    return when (p) {
        "G", "GK" -> 0
        "CD", "CB", "SW", "LB", "RB", "D" -> 1
        "LWB", "RWB", "WB" -> 2
        "DM", "CDM" -> 2
        "CM", "LM", "RM", "M" -> 3
        "AM", "CAM", "LAM", "RAM" -> 4
        "F", "CF", "ST", "LF", "RF", "LW", "RW", "SS", "FW" -> 5
        else -> 3
    }
}

/** Left (0), centre (1) or right (2) of the pitch, from the position's own letters ("CD-L", "LB", "RW"). */
private fun side(position: String?): Int {
    val p = position?.uppercase().orEmpty()
    val tail = p.substringAfter('-', "")
    return when {
        tail == "L" || p.startsWith("L") && tail.isEmpty() -> 0
        tail == "R" || p.startsWith("R") && tail.isEmpty() -> 2
        else -> 1
    }
}
