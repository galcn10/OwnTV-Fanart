package tv.own.owntv.features.sports

import tv.own.owntv.glcn.CourtBackdrop
import tv.own.owntv.glcn.VenueBackdrop
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import tv.own.owntv.R
import tv.own.owntv.core.database.entity.ChannelEntity
import tv.own.owntv.core.sports.FollowedTeam
import tv.own.owntv.core.sports.GuideSportItem
import tv.own.owntv.core.sports.MatchNotifications
import tv.own.owntv.core.sports.SportsConfig
import tv.own.owntv.core.sports.WatchOption
import tv.own.owntv.core.sports.model.Match
import tv.own.owntv.core.sports.model.MatchState
import tv.own.owntv.core.sports.model.Sport
import tv.own.owntv.core.sports.model.isRace
import tv.own.owntv.ui.components.ChannelLogoTile
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.components.OwnTVPopup
import tv.own.owntv.ui.components.longPressMenuGuard
import tv.own.owntv.ui.components.trapAllFocusExit
import tv.own.owntv.ui.stage.StageFocus
import tv.own.owntv.ui.stage.StageKeyHints
import tv.own.owntv.ui.stage.stageGlass
import tv.own.owntv.ui.stage.StageMenu
import tv.own.owntv.ui.stage.StageMenuHeader
import tv.own.owntv.ui.stage.StageMenuItem
import tv.own.owntv.ui.stage.StageProgress
import tv.own.owntv.ui.stage.StageRow
import tv.own.owntv.ui.stage.StageSurface
import tv.own.owntv.ui.stage.StageTag
import tv.own.owntv.ui.stage.drawInnerRing
import tv.own.owntv.ui.stage.stageStillBack
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageAccent
import tv.own.owntv.ui.theme.stageText



/** Sports whose score is a line (sets, innings), not one number a side. */
private val LINE_SCORE_SPORTS = setOf(Sport.TENNIS, Sport.CRICKET, Sport.GOLF, Sport.RACING, Sport.CYCLING)

/** Chips shown before "+N": eight sports. */
private const val SPORT_CHIPS = 8

/** glcn: the countries with a preset, by name in the viewer's language, the device's own country first. */
@Composable
internal fun CountryPresetPicker(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    androidx.activity.compose.BackHandler { onDismiss() }
    val first = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { androidx.compose.runtime.withFrameNanos { }; runCatching { first.requestFocus() } }
    val home = java.util.Locale.getDefault().country
    val countries = remember {
        tv.own.owntv.core.sports.SportsPresets.countries
            .map { it to java.util.Locale("", it).displayCountry }
            .sortedWith(compareBy<Pair<String, String>> { it.first != home }.thenBy { it.second })
    }
    tv.own.owntv.ui.components.OwnTVPopup(onDismissRequest = onDismiss, stageLayout = true) {
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
            tv.own.owntv.ui.stage.StageMenu(Modifier.width(620.mpx)) {
                tv.own.owntv.ui.stage.StageMenuHeader(title = stringResource(R.string.glcn_sports_preset_title), subtitle = stringResource(R.string.glcn_sports_preset_desc))
                androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 620.mpx)) {
                    itemsIndexed(countries) { i, (code, name) ->
                        tv.own.owntv.ui.stage.StageMenuItem(
                            name, onClick = { onPick(code) },
                            modifier = if (i == 0) Modifier.focusRequester(first) else Modifier,
                        )
                    }
                }
            }
        }
    }
}

/** Hold OK on a card: follow either side (or stop following), and "Remind me" for a match still to come. */
@Composable
internal fun FollowRemindMenu(
    match: Match,
    config: SportsConfig,
    channels: List<WatchOption>,
    now: Long,
    onFollow: (FollowedTeam) -> Unit,
    onRemind: () -> Unit,
    onDismiss: () -> Unit,
) {
    val first = remember { FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.delay(60); runCatching { first.requestFocus() } }
    OwnTVPopup(onDismissRequest = onDismiss, stageLayout = true) {
        Box(Modifier.fillMaxSize().background(StageColors.Scrim).longPressMenuGuard(), contentAlignment = Alignment.Center) {
            StageMenu(Modifier.width(560.mpx).trapAllFocusExit().focusGroup()) {
                StageMenuHeader(MatchNotifications.pair(LocalContext.current, match), leagueName(match))
                // glcn: a race — the ones already followed and the first three; anyone else is followed from the session's
                // order on its page, or by name in Sports settings. Followed with their series, so its sessions are theirs.
                val listed = if (!match.sport.isRace) match.competitors
                else (match.competitors.filter { c -> config.teams.any { it.sport == match.sport && it.id == c.team.id } } + match.competitors.take(3)).distinctBy { it.team.id }
                listed.forEachIndexed { i, c ->
                    val team = FollowedTeam(match.sport, c.team.id, c.team.name, c.team.abbreviation, if (match.sport.isRace) match.feed else null)
                    val following = config.teams.any { it.key == team.key }
                    StageMenuItem(
                        text = c.team.name,
                        icon = OwnTVIcon.STAR,
                        iconFilled = following,
                        value = stringResource(if (following) R.string.sports_following else R.string.sports_follow),
                        onClick = { onFollow(team); onDismiss() },
                        modifier = if (i == 0) Modifier.focusRequester(first) else Modifier,
                    )
                }
                if (match.state == MatchState.PRE && match.startMs > now && channels.isNotEmpty()) {
                    StageMenuItem(
                        text = stringResource(R.string.content_remind_me),
                        icon = OwnTVIcon.BELL,
                        onClick = { onRemind(); onDismiss() },
                        modifier = if (match.competitors.isEmpty()) Modifier.focusRequester(first) else Modifier,
                    )
                }
            }
        }
    }
}

/**
 * glcn: each side's colour, for a bar beside it — the card itself stays plain, so the colour reads as that side's and
 * is never dulled to carry text. The side's own colour when its feed gives one (its shirt's); the crest's strongest
 * only stands in where there is none. Two sides in much the same colour (two reds) would read as one: the away side
 * then shows its second colour. Players have no colours of their own: none for them, nor for a race.
 */
@Composable
internal fun sideColors(m: Match): Pair<Color?, Color?> {
    val light = tv.own.owntv.ui.theme.LocalStagePalette.current.isLight
    val sides = if (m.sport.isRace) emptyList() else listOfNotNull(m.home?.team, m.away?.team).filter { !it.isAthlete }
    val homeTone by tv.own.owntv.glcn.ArtTone.of(sides.getOrNull(0)?.logoUrl)
    val awayTone by tv.own.owntv.glcn.ArtTone.of(sides.getOrNull(1)?.logoUrl)
    val home = (sides.getOrNull(0)?.let { ownColor(it) } ?: homeTone?.vivid)?.let { barTone(it, light) }
    val away = sides.getOrNull(1)?.let { a ->
        listOfNotNull(ownColor(a), parseHex(a.altColor), awayTone?.vivid).map { barTone(it, light) }
            .let { options -> options.firstOrNull { home == null || !alike(it, home) } ?: options.firstOrNull() }
    }
    return home to away
}

/** glcn: the rubber on court in a Davis Cup tie under way, if the file has it. */
internal fun davisOnCourt(m: Match): Match? =
    if (m.leagueSlug == tv.own.owntv.core.sports.BasketDataSource.DAVIS && m.isLive) tv.own.owntv.core.sports.BasketDataSource.rubbers(m).firstOrNull { it.isLive } else null

/** glcn: "Schwärzler – Mérida · 6-3 2-1": the two sides' surnames, and the sets so far when there are any. */
internal fun davisLine(r: Match): String {
    val a = r.competitors.getOrNull(0); val b = r.competitors.getOrNull(1)
    val names = listOfNotNull(a?.team?.shortName, b?.team?.shortName).joinToString(DAVIS_VS)
    val sets = (a?.score?.periods.orEmpty()).zip(b?.score?.periods.orEmpty()).joinToString(DAVIS_SET_GAP) { (x, y) -> "${x.value}$DAVIS_GAMES${y.value}" }
    return if (sets.isEmpty()) names else names + DAVIS_SETS + sets
}

private const val DAVIS_VS = " – "
private const val DAVIS_SETS = " · "
private const val DAVIS_SET_GAP = " "
private const val DAVIS_GAMES = "-"

/** glcn: where [m] is played — its feed's own word, else the tournament's ground or the home side's arena (Venues). */
@Composable
internal fun venueText(m: Match): String? {
    val read by tv.own.owntv.core.sports.Venues.version.collectAsStateWithLifecycle()
    val place = if (read < 0) null else tv.own.owntv.core.sports.Venues.of(m)
    // glcn: ESPN writes the country in English ("…, Córdoba, Spain"): said in the app's language.
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    return place?.let { localisedCountry(it, locale) }
}

private val countryNames = java.util.concurrent.ConcurrentHashMap<String, Map<String, String>>()

/** The last ", Country" of a venue line turned from English into [locale]'s name for that country. */
internal fun localisedCountry(place: String, locale: java.util.Locale): String {
    if (locale.language == "en") return place
    val at = place.lastIndexOf(", ")
    if (at < 0) return place
    val names = countryNames.getOrPut(locale.toLanguageTag()) {
        java.util.Locale.getISOCountries().associate { iso ->
            val l = java.util.Locale("", iso)
            l.getDisplayCountry(java.util.Locale.ENGLISH) to l.getDisplayCountry(locale)
        }
    }
    val country = place.substring(at + 2)
    val local = names[country]?.takeIf { it.isNotBlank() } ?: return place
    return place.substring(0, at + 2) + local
}

/** glcn: the competition's logo — the tournament's own (tennis), the feed's (for a dark ground under a dark style), or ours. */
@Composable
internal fun leagueMark(m: Match): Pair<String, Boolean>? {
    val light = tv.own.owntv.ui.theme.LocalStagePalette.current.isLight
    // Read so the card is drawn again when the logo files arrive (they come a moment after a stored board is shown).
    val tennisRead by tv.own.owntv.core.sports.TennisPhotos.version.collectAsStateWithLifecycle()
    val logosRead by tv.own.owntv.core.sports.CompetitionLogos.version.collectAsStateWithLifecycle()
    if (tennisRead < 0 || logosRead < 0) return null
    val own = if (m.sport == tv.own.owntv.core.sports.model.Sport.TENNIS) tv.own.owntv.core.sports.TennisPhotos.tournamentLogo(m.leagueName) else null
    val ours = if (own == null && m.leagueLogo == null && m.leagueLogoDark == null) tv.own.owntv.core.sports.CompetitionLogos.of(m.leagueSlug) else null
    val mark = own ?: ours ?: (if (light) m.leagueLogo ?: m.leagueLogoDark else m.leagueLogoDark ?: m.leagueLogo) ?: return null
    // Where only a mark for a light ground is had, a dark style shows it on a small light tile.
    return mark to (!light && (own != null || ours != null || m.leagueLogoDark == null))
}

/** glcn: the competition's logo, [size] tall, on its light tile where it needs one. */
@Composable
internal fun LeagueMark(m: Match, size: Int, modifier: Modifier = Modifier) {
    val (url, tile) = leagueMark(m) ?: return
    coil3.compose.AsyncImage(
        model = url, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        modifier = modifier.size(size.mpx)
            .then(if (tile) Modifier.background(Color.White.copy(alpha = 0.92f), RoundedCornerShape((size / 5).mpx)).padding((size / 10).mpx) else Modifier),
    )
}

/** glcn: a tennis court's surface — a small tag in its colour. */
@Composable
internal fun SurfaceTag(surface: tv.own.owntv.glcn.TennisSurface) {
    Row(
        // No taller than the line of text it sits in (the card's foot has a fixed height: a taller tag was cut).
        Modifier.background(surface.tone.copy(alpha = SURFACE_WASH), RoundedCornerShape(SURFACE_TAG_R.mpx)).padding(horizontal = 9.mpx, vertical = 1.mpx),
        horizontalArrangement = Arrangement.spacedBy(6.mpx), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(9.mpx).background(surface.tone, RoundedCornerShape(5.mpx)))
        Text(stringResource(surface.label), style = stageText(14, 700), color = StageColors.Body, maxLines = 1)
    }
}

/** glcn: a side's colour bar; a side with no colour keeps the room, so the two names stay in line. */
@Composable
private fun SideBar(color: Color?, height: Int) {
    Box(Modifier.size(SIDE_BAR_W.mpx, height.mpx).background(color ?: Color.Transparent, RoundedCornerShape((SIDE_BAR_W / 2).mpx)))
}

/**
 * glcn: a side's own colour, from the feed's two ("004d98"): the first, unless it is black, white or grey and the
 * second is a colour.
 */
private fun ownColor(team: tv.own.owntv.core.sports.model.Team): Color? {
    fun parse(hex: String?): Color? = parseHex(hex)
    fun sat(c: Color): Float = FloatArray(3).also { android.graphics.Color.colorToHSV(c.toArgb(), it) }[1]
    val first = parse(team.color)
    val second = parse(team.altColor)
    return when {
        first == null -> second
        second != null && sat(first) < GREY_SAT && sat(second) >= GREY_SAT -> second
        else -> first
    }
}

private fun parseHex(hex: String?): Color? = hex?.let { runCatching { Color(android.graphics.Color.parseColor(HEX_MARK + it)) }.getOrNull() }

/** glcn: two colours close enough to be taken for one (by their distance in RGB). */
private fun alike(a: Color, b: Color): Boolean {
    val dr = a.red - b.red; val dg = a.green - b.green; val db = a.blue - b.blue
    return dr * dr + dg * dg + db * db < ALIKE * ALIKE
}

/** glcn: [c] as it is, only kept off the card's own ground: not too dark on a dark style, not too pale on a light one. */
private fun barTone(c: Color, light: Boolean): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    if (light) {
        if (hsv[1] < GREY_SAT) hsv[2] = hsv[2].coerceAtMost(BAR_LIGHT_GREY_MAX) else hsv[2] = hsv[2].coerceAtMost(BAR_LIGHT_MAX)
    } else hsv[2] = hsv[2].coerceAtLeast(BAR_DARK_MIN)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private const val HEX_MARK = "#"
private const val GREY_SAT = 0.18f
private const val SIDE_BAR_W = 7
private const val ALIKE = 0.32f
private const val SURFACE_WASH = 0.22f
private const val SURFACE_TAG_R = 8
private const val BAR_DARK_MIN = 0.5f
private const val BAR_LIGHT_MAX = 0.9f
private const val BAR_LIGHT_GREY_MAX = 0.7f

/** glcn: how strongly a card takes its sides' colours, and how dark its middle stays under the score. */
private const val LEAGUE_MARK = 34
private const val COUNTDOWN_MINUTES = 180L

/** glcn: the channel a match was already found on — read from what its page found, never searched for here. */
@Composable
internal fun cardChannel(vm: SportsViewModel, m: Match): String? {
    val tick by vm.channelsTick.collectAsStateWithLifecycle()
    val name by androidx.compose.runtime.produceState<String?>(null, m.key, tick) {
        value = runCatching { vm.channelsFound(m).firstOrNull()?.channel?.name }.getOrNull()
    }
    return name
}

/** glcn: a match card's crest ghosts, each half off its edge. */
private const val MATCH_GHOST = 190

/** glcn: how many finished matches the hub's last row holds. */
private const val DONE_MAX = 12

/** glcn: what stands before a competition's name on a card: its logo, or its sport's ball where it has none. */
@Composable
internal fun LeagueLead(m: Match, size: Int, tint: Color = StageColors.Muted) {
    if (leagueMark(m) != null) LeagueMark(m, size, Modifier.padding(end = 6.mpx))
    // glcn: one line drawing per sport in place of the emoji - the coloured faces (handball above all) sat oddly
    // beside the competition logos, which are flat marks; this is the same weight and colour as the words it leads.
    else tv.own.owntv.glcn.CategoryIconShape(
        tv.own.owntv.features.sports.sportGlyph(m.sport), tint,
        Modifier.padding(end = 6.mpx).size((size * 0.86f).mpx),
    )
}



/**
 * glcn: the sport's line drawing, from the same Material Symbols set as the category icons - one weight, one
 * colour, so a row of sports reads as one set. Every sport has its own; the
 * emoji below are kept for notifications and other places that can only carry text.
 */
internal fun sportGlyph(sport: Sport): String = when (sport) {
    Sport.SOCCER -> "soccer"
    Sport.BASKETBALL -> "basketball"
    Sport.HANDBALL -> "handball"
    Sport.TENNIS -> "tennis"
    Sport.RACING -> "motor"
    Sport.HOCKEY -> "hockey"
    Sport.FOOTBALL -> "football"
    Sport.MMA -> "combat"
    Sport.GOLF -> "golf"
    Sport.CRICKET -> "cricket"
    Sport.BASEBALL -> "baseball"
    Sport.RUGBY, Sport.RUGBY_LEAGUE, Sport.AUSSIE_RULES -> "rugby"
    Sport.VOLLEYBALL -> "volleyball"
    Sport.LACROSSE -> "lacrosse"
    Sport.CYCLING -> "cycling"
    Sport.SNOOKER -> "snooker"
}
