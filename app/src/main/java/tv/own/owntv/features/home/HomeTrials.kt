@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package tv.own.owntv.features.home

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tv.own.owntv.R
import tv.own.owntv.core.database.entity.ChannelEntity
import tv.own.owntv.core.epg.displayLogoUrl
import tv.own.owntv.core.model.HomeRow
import tv.own.owntv.core.database.entity.EpgProgrammeEntity
import tv.own.owntv.core.sports.model.Match
import tv.own.owntv.core.sports.model.MatchState
import tv.own.owntv.ui.stage.StageFocus
import tv.own.owntv.ui.stage.StageProgress
import tv.own.owntv.ui.stage.StageStill
import tv.own.owntv.ui.stage.StageSurface
import tv.own.owntv.ui.theme.LocalStagePalette
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageAccent
import tv.own.owntv.ui.theme.stageDisplay
import tv.own.owntv.ui.theme.stageText

/*
 * glcn (beta): two Home layouts on trial, chosen in Settings › Home layout while the beta lasts.
 *  - Now and next (4): the user's channels one per row — what is on, what comes next, what comes later —
 *    under today's matches.
 *  - For you (5): a mosaic — keep watching large, a live channel, a match, what is new, tonight — and the
 *    rows under it.
 * Both take their data from LumenHome (the Dock), which hands over before drawing its own page.
 */

/** No scroll of its own when focus moves: the lists here bring the focused row to a fixed place themselves. */
private val StillOnFocus = object : androidx.compose.foundation.gestures.BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = 0f
}

/** The page's picture: the focused item's, washed with the page colour so every word over it reads. */
@Composable
private fun TrialBackdrop(url: String?) {
    val palette = LocalStagePalette.current
    var settled by remember { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(url) { if (url != null) { delay(160); settled = url } }
    Crossfade(settled, modifier = Modifier.fillMaxSize(), label = "trialBackdrop") { u ->
        if (u != null) AsyncImage(model = u, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(0f to palette.page.copy(alpha = 0.50f), 0.40f to palette.page.copy(alpha = 0.86f), 1f to palette.page.copy(alpha = 0.97f)),
        ),
    )
}

/** What is on [ch] at [now], then the next two, from the guide slices Home already holds. */
private fun onAir(ch: ChannelEntity, guide: Map<Long, List<EpgProgrammeEntity>>, now: Long): List<EpgProgrammeEntity?> {
    val list = guide[ch.id].orEmpty().sortedBy { it.startMs }
    val cur = list.firstOrNull { now >= it.startMs && now < it.stopMs }
    val after = list.filter { it.startMs >= (cur?.stopMs ?: now) }
    return listOf(cur, after.getOrNull(0), after.getOrNull(1))
}

@Composable
internal fun NowNextHome(
    state: HomeUiState,
    matches: List<Match>,
    onPlayChannel: (channelId: Long, zapChannels: List<ChannelEntity>) -> Unit,
    onOpenMatch: (Match) -> Unit,
    onChildFocused: () -> Unit,
    entry: FocusRequester,
    contentStart: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val timeFmt = remember { android.text.format.DateFormat.getTimeFormat(context) }
    fun hm(ms: Long): String = timeFmt.format(java.util.Date(ms))
    val now by produceState(System.currentTimeMillis()) { while (true) { delay(30_000); value = System.currentTimeMillis() } }
    val channels = remember(state.favoriteLive, state.recentLive) { (state.favoriteLive + state.recentLive).distinctBy { it.id }.take(NOW_NEXT_CHANNELS) }
    val guide = remember(state.favoriteGuide, state.recentGuide) { state.recentGuide.programmes + state.favoriteGuide.programmes }
    val today = remember(matches, now) {
        matches.filter { it.isLive || (it.state == MatchState.PRE && it.startMs - now in 0..NOW_NEXT_MATCH_AHEAD_MS) }.take(NOW_NEXT_MATCHES)
    }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var art by remember { mutableStateOf<String?>(null) }
    Box(modifier.fillMaxSize()) {
        TrialBackdrop(art)
        Column(Modifier.fillMaxSize().padding(start = contentStart + 24.mpx, end = 56.mpx, top = 112.mpx)) {
            Text(stringResource(R.string.glcn_home_nownext_title), style = stageDisplay(46), color = StageColors.Text, maxLines = 1)
            Spacer(Modifier.height(18.mpx))
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.mpx), verticalAlignment = Alignment.CenterVertically) {
                val head = stageText(15, 800)
                Text(stringResource(R.string.glcn_home_nownext_channels).uppercase(), style = head, color = StageColors.Muted, modifier = Modifier.width(NN_CHANNEL_W.mpx + 14.mpx))
                Text(stringResource(R.string.glcn_home_nownext_now).uppercase() + "  ·  " + hm(now), style = head, color = stageAccent.ink, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.glcn_home_nownext_next).uppercase(), style = head, color = StageColors.Muted, modifier = Modifier.width(NN_NEXT_W.mpx + 14.mpx))
                Text(stringResource(R.string.glcn_home_nownext_later).uppercase(), style = head, color = StageColors.Muted, modifier = Modifier.width(NN_LATER_W.mpx))
            }
            Spacer(Modifier.height(10.mpx))
            if (channels.isEmpty() && today.isEmpty()) {
                Text(stringResource(R.string.glcn_home_nownext_empty), style = stageText(20, 500), color = StageColors.Muted)
                return@Column
            }
            CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides StillOnFocus) {
                LazyColumn(
                    state = list,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.mpx),
                    contentPadding = PaddingValues(top = 6.mpx, bottom = 420.mpx),
                ) {
                    itemsIndexed(today, key = { _, m -> "m" + m.key }) { i, m ->
                        MatchLine(
                            m, onClick = { onOpenMatch(m) },
                            modifier = Modifier
                                .then(if (i == 0) Modifier.focusRequester(entry) else Modifier)
                                .onFocusChanged { if (it.hasFocus) { onChildFocused(); art = null; scope.launch { list.animateScrollToItem(i) } } },
                        )
                    }
                    itemsIndexed(channels, key = { _, c -> "c" + c.id }) { j, ch ->
                        val index = today.size + j
                        val (cur, next, later) = onAir(ch, guide, now)
                        StageSurface(
                            onClick = { onPlayChannel(ch.id, channels) },
                            radius = 20.mpx,
                            focusStyle = StageFocus.FX,
                            modifier = Modifier.fillMaxWidth().height(NN_ROW_H.mpx)
                                .then(if (index == 0) Modifier.focusRequester(entry) else Modifier)
                                .onFocusChanged {
                                    if (it.hasFocus) {
                                        onChildFocused()
                                        art = cur?.imageUrl?.takeIf { u -> u.isNotBlank() }
                                        scope.launch { list.animateScrollToItem(index) }
                                    }
                                },
                            idle = Modifier.background(StageColors.Ink.copy(alpha = 0.05f), RoundedCornerShape(20.mpx)),
                        ) { focused ->
                            Row(Modifier.fillMaxSize().padding(10.mpx), horizontalArrangement = Arrangement.spacedBy(14.mpx), verticalAlignment = Alignment.CenterVertically) {
                                // The channel: its logo on a small tile, its name.
                                Row(Modifier.width(NN_CHANNEL_W.mpx), horizontalArrangement = Arrangement.spacedBy(12.mpx), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(96.mpx, 60.mpx).clip(RoundedCornerShape(12.mpx)).background(StageColors.Ink.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                                        val logo = ch.displayLogoUrl?.takeIf { it.isNotBlank() }
                                        if (logo != null) AsyncImage(model = logo, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(8.mpx))
                                        else Text(ch.name.take(2).uppercase(), style = stageText(20, 800), color = StageColors.Text)
                                    }
                                    Text(ch.name, style = stageText(18, 700), color = StageColors.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                // Now: its picture, title, hours and how far along.
                                Row(Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(14.mpx), verticalAlignment = Alignment.CenterVertically) {
                                    val pic = cur?.imageUrl?.takeIf { it.isNotBlank() }
                                    if (pic != null) AsyncImage(
                                        model = pic, contentDescription = null, contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(150.mpx, 84.mpx).clip(RoundedCornerShape(12.mpx)),
                                    )
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.mpx)) {
                                        Text(cur?.title ?: ch.name, style = stageText(20, 800), color = StageColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (cur != null) {
                                            Text(hm(cur.startMs) + " – " + hm(cur.stopMs), style = stageText(15, 600), color = StageColors.Muted, maxLines = 1)
                                            val p = ((now - cur.startMs).toFloat() / (cur.stopMs - cur.startMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
                                            StageProgress(p, Modifier.width(260.mpx))
                                        }
                                    }
                                }
                                Slot(next, NN_NEXT_W, ::hm, focused)
                                Slot(later, NN_LATER_W, ::hm, focused, dim = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A later programme: its hour and title, in a column of [width]. */
@Composable
private fun Slot(p: EpgProgrammeEntity?, width: Int, hm: (Long) -> String, focused: Boolean, dim: Boolean = false) {
    Column(Modifier.width(width.mpx), verticalArrangement = Arrangement.spacedBy(4.mpx)) {
        if (p != null) {
            Text(hm(p.startMs), style = stageText(15, 700), color = StageColors.Muted, maxLines = 1)
            Text(p.title, style = stageText(17, if (dim) 500 else 700), color = if (dim && !focused) StageColors.Muted else StageColors.Body, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A match of today as one row: both crests and names, the score or the hour, the competition. */
@Composable
private fun MatchLine(m: Match, onClick: () -> Unit, modifier: Modifier) {
    StageSurface(
        onClick = onClick, radius = 20.mpx, focusStyle = StageFocus.FX,
        modifier = modifier.fillMaxWidth().height(NN_MATCH_H.mpx),
        idle = Modifier.background(stageAccent.accent.copy(alpha = 0.10f), RoundedCornerShape(20.mpx)),
    ) { _ ->
        Row(Modifier.fillMaxSize().padding(horizontal = 18.mpx), horizontalArrangement = Arrangement.spacedBy(16.mpx), verticalAlignment = Alignment.CenterVertically) {
            if (m.isLive) tv.own.owntv.features.sports.LiveMark(stringResource(R.string.player_live) + "  ·  " + tv.own.owntv.features.sports.clockText(m))
            else Text(tv.own.owntv.features.sports.timeText(m.startMs), style = stageText(18, 800), color = stageAccent.ink, maxLines = 1)
            tv.own.owntv.features.sports.Crest(m.home?.team, 44)
            Text(m.home?.team?.name ?: m.title, style = stageText(19, 700), color = StageColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (m.isLive || m.state == MatchState.POST) Text(
                tv.own.owntv.features.sports.scoreText(m.sport, m.home?.score) + " – " + tv.own.owntv.features.sports.scoreText(m.sport, m.away?.score),
                style = stageText(24, 800), color = StageColors.Text, maxLines = 1,
            ) else Text("–", style = stageText(22, 700), color = StageColors.Muted)
            Text(m.away?.team?.name.orEmpty(), style = stageText(19, 700), color = StageColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            tv.own.owntv.features.sports.Crest(m.away?.team, 44)
            Spacer(Modifier.weight(1f))
            Text(tv.own.owntv.features.sports.leagueName(m), style = stageText(15, 600), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun ForYouHome(
    state: HomeUiState,
    tabs: List<LumenTab>,
    matches: List<Match>,
    onPlayChannel: (channelId: Long, zapChannels: List<ChannelEntity>) -> Unit,
    onOpenMatch: (Match) -> Unit,
    onChildFocused: () -> Unit,
    entry: FocusRequester,
    contentStart: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val timeFmt = remember { android.text.format.DateFormat.getTimeFormat(context) }
    val keep = tabs.firstOrNull { it.row == HomeRow.HERO }?.items?.firstOrNull()
        ?: tabs.firstOrNull { it.row == HomeRow.TRENDING }?.items?.firstOrNull()
    val live = tabs.firstOrNull { it.row == HomeRow.RECENT_CHANNELS || it.row == HomeRow.FAVORITE_CHANNELS }?.items?.firstOrNull()
    val match = matches.firstOrNull { it.isLive } ?: matches.firstOrNull { it.state == MatchState.PRE }
    val fresh = tabs.firstOrNull { it.row == HomeRow.RECENT_MOVIES || it.row == HomeRow.RECENT_SERIES }?.items?.firstOrNull()
    val tonight = state.tonight.take(3)
    // Under the mosaic: every row but the ones whose first card it already shows large.
    val rows = remember(tabs) { tabs.filter { it.items.size > 1 } }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var art by remember { mutableStateOf(keep?.backdrop ?: keep?.art) }
    fun focusAt(index: Int, picture: String?) {
        onChildFocused()
        if (picture != null) art = picture
        scope.launch { list.animateScrollToItem(index) }
    }
    Box(modifier.fillMaxSize()) {
        TrialBackdrop(art)
        CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides StillOnFocus) {
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = contentStart + 24.mpx, end = 56.mpx, top = 112.mpx, bottom = 420.mpx),
                verticalArrangement = Arrangement.spacedBy(26.mpx),
            ) {
                item(key = "mosaic") {
                    Row(Modifier.fillMaxWidth().height(FY_MOSAIC_H.mpx), horizontalArrangement = Arrangement.spacedBy(18.mpx)) {
                        // Keep watching, large: two columns by two rows.
                        Tile(
                            keep?.onClick ?: {}, Modifier.weight(2f).fillMaxHeight().focusRequester(entry)
                                .onFocusChanged { if (it.hasFocus) focusAt(0, keep?.backdrop ?: keep?.art) },
                            picture = keep?.backdrop ?: keep?.art,
                        ) {
                            Column(Modifier.align(Alignment.BottomStart).padding(26.mpx), verticalArrangement = Arrangement.spacedBy(8.mpx)) {
                                Text(HomeRow.HERO.displayTitle().uppercase(), style = stageText(15, 800), color = stageAccent.ink, maxLines = 1)
                                Text(keep?.title.orEmpty(), style = stageDisplay(40), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                keep?.progress?.takeIf { it > 0f }?.let { StageProgress(it.coerceIn(0f, 1f), Modifier.width(320.mpx)) }
                            }
                        }
                        Column(Modifier.weight(2f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(18.mpx)) {
                            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.mpx)) {
                                // The channel on air.
                                Tile(live?.onClick ?: {}, Modifier.weight(1f).fillMaxHeight().onFocusChanged { if (it.hasFocus) focusAt(0, live?.art) }, picture = live?.art) {
                                    Column(Modifier.align(Alignment.BottomStart).padding(16.mpx)) {
                                        Text(stringResource(R.string.player_live).uppercase(), style = stageText(13, 800), color = Color.White,
                                            modifier = Modifier.background(Color(0xFFE5484D), RoundedCornerShape(6.mpx)).padding(horizontal = 8.mpx, vertical = 2.mpx))
                                        Spacer(Modifier.height(8.mpx))
                                        Text(live?.title.orEmpty(), style = stageText(18, 800), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        live?.line?.let { Text(it, style = stageText(14, 600), color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    }
                                }
                                // The match: the score between its two sides.
                                Tile(match?.let { m -> { onOpenMatch(m) } } ?: {}, Modifier.weight(1f).fillMaxHeight().onFocusChanged { if (it.hasFocus) focusAt(0, null) }, picture = null) {
                                    if (match != null) Column(Modifier.fillMaxSize().padding(16.mpx), verticalArrangement = Arrangement.SpaceBetween) {
                                        Text(tv.own.owntv.features.sports.leagueName(match), style = stageText(14, 700), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            tv.own.owntv.features.sports.Crest(match.home?.team, 54)
                                            val mid = if (match.isLive || match.state == MatchState.POST)
                                                tv.own.owntv.features.sports.scoreText(match.sport, match.home?.score) + " – " + tv.own.owntv.features.sports.scoreText(match.sport, match.away?.score)
                                            else tv.own.owntv.features.sports.timeText(match.startMs)
                                            Text(mid, style = stageText(30, 800), color = StageColors.Text, maxLines = 1)
                                            tv.own.owntv.features.sports.Crest(match.away?.team, 54)
                                        }
                                        if (match.isLive) tv.own.owntv.features.sports.LiveMark(tv.own.owntv.features.sports.clockText(match), 14f)
                                        else Text(match.home?.team?.shortName.orEmpty() + " · " + match.away?.team?.shortName.orEmpty(), style = stageText(14, 600), color = StageColors.Muted, maxLines = 1)
                                    } else Text(stringResource(R.string.glcn_home_foryou_no_match), style = stageText(16, 600), color = StageColors.Muted, modifier = Modifier.align(Alignment.Center))
                                }
                            }
                            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.mpx)) {
                                // What is new in the playlists.
                                Tile(fresh?.onClick ?: {}, Modifier.weight(1f).fillMaxHeight().onFocusChanged { if (it.hasFocus) focusAt(0, fresh?.backdrop ?: fresh?.art) }, picture = fresh?.backdrop ?: fresh?.art) {
                                    Column(Modifier.align(Alignment.BottomStart).padding(16.mpx)) {
                                        Text(stringResource(R.string.glcn_home_foryou_new).uppercase(), style = stageText(13, 800), color = stageAccent.ink, maxLines = 1)
                                        Text(fresh?.title.orEmpty(), style = stageText(18, 800), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                // Tonight: three programmes.
                                Tile({ tonight.firstOrNull()?.let { t -> onPlayChannel(t.channel.id, tonight.map { it.channel }) } }, Modifier.weight(1f).fillMaxHeight().onFocusChanged { if (it.hasFocus) focusAt(0, tonight.firstOrNull()?.programme?.imageUrl) }, picture = null) {
                                    Column(Modifier.fillMaxSize().padding(16.mpx), verticalArrangement = Arrangement.spacedBy(6.mpx)) {
                                        Text(stringResource(R.string.glcn_home_foryou_tonight).uppercase(), style = stageText(13, 800), color = StageColors.Muted, maxLines = 1)
                                        tonight.forEach { t ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.mpx)) {
                                                Text(timeFmt.format(java.util.Date(t.programme.startMs)), style = stageText(15, 800), color = stageAccent.ink, maxLines = 1)
                                                Text(t.programme.title, style = stageText(15, 600), color = StageColors.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                itemsIndexed(rows, key = { _, t -> "r" + t.row.name }) { i, t ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.mpx)) {
                        Text(t.row.displayTitle(), style = stageText(20, 800), color = StageColors.Text, maxLines = 1)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.mpx)) {
                            itemsIndexed(t.items, key = { _, x -> x.key }) { _, x ->
                                StageStill(
                                    title = x.title, line = x.line, onClick = x.onClick, width = FY_CARD_W.mpx, height = FY_CARD_H.mpx,
                                    titleSize = 17, lineSize = 14, progress = x.progress, lift = false,
                                    modifier = Modifier.onFocusChanged { if (it.hasFocus) focusAt(i + 1, x.backdrop ?: x.art) },
                                ) {
                                    val pic = x.backdrop ?: x.art
                                    if (pic != null) AsyncImage(model = pic, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else if (!x.logo.isNullOrEmpty()) AsyncImage(model = x.logo, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(24.mpx))
                                    else Box(Modifier.fillMaxSize().background(stageAccent.accent.copy(alpha = 0.16f)))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One tile of the mosaic: its picture under a dark foot so the words on it read, or a plain tint. */
@Composable
private fun Tile(onClick: () -> Unit, modifier: Modifier, picture: String?, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    StageSurface(
        onClick = onClick, radius = 22.mpx, focusStyle = StageFocus.FX, modifier = modifier,
        idle = Modifier.background(StageColors.Ink.copy(alpha = 0.06f), RoundedCornerShape(22.mpx)),
        contentAlignment = Alignment.TopStart,
    ) { _ ->
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.mpx))) {
            if (picture != null) {
                AsyncImage(model = picture, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.82f))))
            }
            content()
        }
    }
}

private const val NOW_NEXT_CHANNELS = 30
private const val NOW_NEXT_MATCHES = 3
private const val NOW_NEXT_MATCH_AHEAD_MS = 3 * 3_600_000L
private const val NN_CHANNEL_W = 300
private const val NN_NEXT_W = 300
private const val NN_LATER_W = 260
private const val NN_ROW_H = 104
private const val NN_MATCH_H = 76
private const val FY_MOSAIC_H = 520
private const val FY_CARD_W = 330
private const val FY_CARD_H = 186
