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

/** glcn: the pieces of the fork's own sports cards that the author's rework no longer carries. */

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

/** Hold OK on a card: follow either side (or stop following), and "Remind me" for a match still to come. */
@Composable
internal fun FollowRemindMenu(
    match: Match,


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

/** glcn: where [m] is played — its feed's own word, else the tournament's ground or the home side's arena (Venues). */
@Composable
internal fun venueText(m: Match): String? {
    val read by tv.own.owntv.core.sports.Venues.version.collectAsStateWithLifecycle()
    val place = if (read < 0) null else tv.own.owntv.core.sports.Venues.of(m)
    // glcn: ESPN writes the country in English ("…, Córdoba, Spain"): said in the app's language.
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    return place?.let { localisedCountry(it, locale) }
}

/** glcn: the channel a match was already found on — read from what its page found, never searched for here. */
@Composable
internal fun cardChannel(vm: SportsViewModel, m: Match): String? {
    val tick by vm.channelsTick.collectAsStateWithLifecycle()
    val name by androidx.compose.runtime.produceState<String?>(null, m.key, tick) {
        value = runCatching { vm.channelsFound(m).firstOrNull()?.channel?.name }.getOrNull()
    }
    return name
}
