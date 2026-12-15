package tv.own.owntv.glcn.downloads

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import tv.own.owntv.R
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.mpxSp
import java.text.Normalizer

/** glcn: the kind of live sport a capture is of, for a cover of its own (a film poster would be a wrong guess). */
enum class CoverSport(@StringRes val label: Int, val tint: Color, val sport: Boolean = true) {
    F1(R.string.glcn_cover_f1, Color(0xFFC62828)),
    MOTOR(R.string.glcn_cover_motor, Color(0xFF6A1B9A)),
    TENNIS(R.string.glcn_cover_tennis, Color(0xFF2E7D32)),
    BASKET(R.string.glcn_cover_basket, Color(0xFFEF6C00)),
    FOOTBALL(R.string.glcn_cover_football, Color(0xFF1565C0)),
    SPORT(R.string.glcn_cover_sport, Color(0xFF455A64)),
    /** Not sport: an episode of a series, a documentary, or any other capture with no picture of its own. */
    SERIES(R.string.glcn_cover_series, Color(0xFF00695C), sport = false),
    DOCUMENTARY(R.string.glcn_cover_doc, Color(0xFF6D4C41), sport = false),
    OTHER(R.string.glcn_cover_other, Color(0xFF37474F), sport = false),
}

private fun plain(s: String): String =
    Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).filter { it.category != CharCategory.NON_SPACING_MARK }

private val SPORT_CHANNELS = listOf("eurosport", "dazn", "laliga", "deportes", "vamos", "teledeporte", "sport", "gol ", "f1", "motogp", "golf", "tenis")
private val F1_WORDS = listOf("f1", "formula 1", "gp de", "libres", "previo carrera", "clasificacion", "sprint")
private val MOTOR_WORDS = listOf("motogp", "moto2", "moto3", "rally", "motociclismo", "dakar")
private val TENNIS_WORDS = listOf("roland garros", "tenis", "atp", "wta", "masters 1000", "cincinn", "open de", "alcaraz", "djokovic", "sinner", "nadal", "wimbledon", "us open", "copa davis")
private val BASKET_WORDS = listOf("acb", "euroliga", "nba", "baloncesto", "eurobasket")
private val FOOTBALL_WORDS = listOf("champions", "laliga", "mundial", "europa league", "conference league", "copa del rey", "premier", "futbol", "jornada", "supercopa", "eurocopa")
/** Titles that say sport on their own, whatever the channel (the rest need a sports channel to count). */
private val STRONG = F1_WORDS.filter { it != "libres" && it != "sprint" } + MOTOR_WORDS + BASKET_WORDS + FOOTBALL_WORDS +
    listOf("atp", "wta", "wimbledon", "roland garros", "us open", "six kings", "cincinn", "masters 1000", "copa davis", "open de")
private val SERIES_MARKS = listOf(" ep.", "(t1)", "(t2)", "(t3)", "(t4)", "(t5)", "temporada")
private val DOC_CHANNELS = listOf("document", "history", "historia", "discovery", "odisea", "nat geo", "geographic")

/** What a recording on [channel] titled [title] is: a sport, an episode, a documentary or just a capture. */
fun coverSportOf(title: String, channel: String?): CoverSport {
    val t = plain(title)
    val c = plain(channel.orEmpty())
    val sporty = SPORT_CHANNELS.any { it in c }
    val strong = STRONG.any { it in t } || t.startsWith("(en directo)")
    if (!sporty && !strong) return when {
        SERIES_MARKS.any { it in t } -> CoverSport.SERIES
        DOC_CHANNELS.any { it in c } -> CoverSport.DOCUMENTARY
        else -> CoverSport.OTHER
    }
    return when {
        MOTOR_WORDS.any { it in t } -> CoverSport.MOTOR
        F1_WORDS.any { it in t } || "f1" in c -> CoverSport.F1
        BASKET_WORDS.any { it in t } -> CoverSport.BASKET
        TENNIS_WORDS.any { it in t } || "tenis" in c -> CoverSport.TENNIS
        FOOTBALL_WORDS.any { it in t } -> CoverSport.FOOTBALL
        else -> CoverSport.SPORT
    }
}

/** The cover of a sports capture: the sport's colour, its name, the channel, and the recording mark. */
@Composable
fun SportCover(sport: CoverSport, channel: String?, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(sport.tint.copy(alpha = 0.92f), Color(0xFF0A1220))))
            .padding(16.mpx),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.mpx, Alignment.CenterVertically),
    ) {
        BasicText(
            stringResource(sport.label).uppercase(), maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = TextStyle(color = Color.White, fontSize = 24.mpxSp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center),
        )
        if (!channel.isNullOrBlank()) BasicText(
            channel, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = TextStyle(color = Color.White.copy(alpha = 0.78f), fontSize = 16.mpxSp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
        )
        OwnTVIcon(OwnTVIcon.REC, Color.White.copy(alpha = 0.7f), Modifier.size(34.mpx))
    }
}
