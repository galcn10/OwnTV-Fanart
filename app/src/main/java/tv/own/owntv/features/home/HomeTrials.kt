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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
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
import tv.own.owntv.core.model.HomeRow
import tv.own.owntv.core.sports.model.Match
import tv.own.owntv.core.sports.model.MatchState
import tv.own.owntv.glcn.VenueBackdrop
import tv.own.owntv.glcn.CourtBackdrop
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
 * glcn (beta): a Home layout on trial, chosen in Settings › Home layout while the beta lasts.
 *  - For you (4): a mosaic — keep watching large, a live channel, a match, what is new, tonight — and the
 *    rows under it, each holding its focused card still at its start as the other rows of the app do.
 * It takes its data from LumenHome (the Dock), which hands over before drawing its own page.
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

@Composable
internal fun ForYouHome(
    state: HomeUiState,
    tabs: List<LumenTab>,
    matches: List<Match>,
    /** The soonest match still to come, shown when none is live or about to start. */
    nextMatch: Match?,
    /** Tonight's reminders already set, and the toggle: OK on a programme that has not started sets or clears one. */
    reminders: List<tv.own.owntv.core.database.entity.ReminderEntity>,
    onToggleReminder: (tv.own.owntv.core.home.TonightItem) -> Unit,
    onPlayChannel: (channelId: Long, zapChannels: List<ChannelEntity>) -> Unit,
    onOpenMatch: (Match) -> Unit,
    onChildFocused: () -> Unit,
    entry: FocusRequester,
    contentStart: Dp,
    modifier: Modifier = Modifier,
    /** Hold OK on a match: follow its sides or ask to be reminded, as in the Sports hub. */
    sportsVm: tv.own.owntv.features.sports.SportsViewModel? = null,
    /** The menu's selected entry: ▲ from the top tiles goes there, not to the controls that sit above the right side. */
    menuFocus: FocusRequester? = null,
) {
    var menuFor by remember { mutableStateOf<Match?>(null) }
    // glcn: hold OK on a card — forget this recent channel, or take this title out of Keep watching.
    var removeFor by remember { mutableStateOf<LumenItem?>(null) }
    var menuChannels by remember { mutableStateOf<List<tv.own.owntv.core.sports.WatchOption>>(emptyList()) }
    androidx.compose.runtime.LaunchedEffect(menuFor) { menuChannels = menuFor?.let { sportsVm?.channelsFound(it) }.orEmpty() }
    val holdMatch: ((Match) -> Unit)? = if (sportsVm != null) { m -> menuFor = m } else null
    val toMenu = if (menuFocus != null) Modifier.focusProperties { up = menuFocus } else Modifier
    val context = LocalContext.current
    val timeFmt = remember { android.text.format.DateFormat.getTimeFormat(context) }
    val keepTab = tabs.firstOrNull { it.row == HomeRow.HERO && it.items.isNotEmpty() }
        ?: tabs.firstOrNull { it.row == HomeRow.TRENDING && it.items.isNotEmpty() }
    val keep = keepTab?.items?.firstOrNull()
    // glcn: a Keep watching card names the very episode left half-watched, so OK carries on with it; the
    // title's page is one long OK away. Only that row — everywhere else OK still opens the page first.
    val keepResumes = keepTab?.row == HomeRow.HERO && keep?.onPlay != null
    val keepClick: () -> Unit = (if (keepResumes) keep?.onPlay else keep?.onClick) ?: {}
    val keepHold: (() -> Unit)? = when {
        keep?.onRemove != null -> ({ removeFor = keep })
        keepResumes -> keep?.onClick
        else -> null
    }
    val liveTab = tabs.firstOrNull { (it.row == HomeRow.RECENT_CHANNELS || it.row == HomeRow.FAVORITE_CHANNELS) && it.items.isNotEmpty() }
    val live = liveTab?.items?.firstOrNull()
    // Tonight: one line per programme (the same one on several channels shows once), by start.
    val tonight = remember(state.tonight) {
        state.tonight.distinctBy { it.programme.title.trim().lowercase() }.take(5)
    }
    // The match worth showing is the one on a channel the person has: its teams named in what is on air or tonight.
    val baseMatch = remember(matches, live, tonight) {
        val onAir = listOfNotNull(live?.title, live?.line) + tonight.map { it.programme.title }
        fun airs(m: tv.own.owntv.core.sports.model.Match) = listOfNotNull(m.home?.team, m.away?.team)
            .flatMap { listOf(it.shortName, it.name) }.filter { it.length >= 4 }
            .any { n -> onAir.any { it.contains(n, ignoreCase = true) } }
        matches.firstOrNull { it.isLive && airs(it) } ?: matches.firstOrNull { it.isLive }
            ?: matches.firstOrNull { it.state == MatchState.PRE && airs(it) } ?: matches.firstOrNull { it.state == MatchState.PRE }
    }
    // Nothing live or about to start: the next match to come, so the tile is never an empty hole.
    val match = baseMatch ?: nextMatch
    val isNext = baseMatch == null && nextMatch != null
    val nextDay = remember(nextMatch?.startMs) {
        nextMatch?.let { java.text.SimpleDateFormat("EEE d MMM", java.util.Locale.getDefault()).format(java.util.Date(it.startMs)) }.orEmpty()
    }
    // What is new in the lists: the latest with a picture that is not the title already shown large — the very latest
    // often has none yet, and the one being watched would only repeat. With nothing new, a recommendation takes its place.
    val keepTitle = keep?.title?.trim()?.lowercase()
    fun fits(i: LumenItem) = (i.backdrop ?: i.art) != null && i.title.trim().lowercase() != keepTitle
    val freshTab = tabs.firstOrNull { (it.row == HomeRow.RECENT_MOVIES || it.row == HomeRow.RECENT_SERIES) && it.items.any(::fits) }
    val pickRows = setOf(HomeRow.TRENDING, HomeRow.TRENDING_MOVIES, HomeRow.TRENDING_SERIES, HomeRow.FEATURED, HomeRow.TRAKT_WATCHLIST, HomeRow.FAVORITE_MOVIES, HomeRow.FAVORITE_SERIES, HomeRow.CONTINUE_MOVIES, HomeRow.CONTINUE_SERIES, HomeRow.GENRES)
    // The cell is meant to hold a second card. Without one the card on air stretches to the mosaic's whole height and
    // its landscape still loses over half its width to the crop, so any row the mosaic does not already show will do.
    val takenRows = setOf(HomeRow.RECENT_CHANNELS, HomeRow.FAVORITE_CHANNELS, HomeRow.LIVE_SPORTS, HomeRow.SPORTS_NOW, HomeRow.TONIGHT, HomeRow.STARTING_SOON)
    val pickTab = if (freshTab != null) null else (
        tabs.firstOrNull { t -> t !== keepTab && t.row in pickRows && t.items.any(::fits) }
            ?: tabs.firstOrNull { t -> t !== keepTab && t !== liveTab && t.row !in takenRows && t.items.any(::fits) }
            // Last of all, another title of the row the large card came from: a Home of two rows (keep watching
            // and recent channels) has no spare row, and `fits` already keeps out the title shown large.
            ?: tabs.firstOrNull { t -> t !== liveTab && t.row !in takenRows && t.items.any(::fits) }
        )
    val shownTab = freshTab ?: pickTab
    val fresh = shownTab?.items?.firstOrNull(::fits)
    // Under the mosaic: every row, less the card it already shows large (it would only repeat).
    val rows = remember(tabs) {
        tabs.mapNotNull { t ->
            // One row can feed both cards, so both come out of it below — with only the large one removed the
            // second card's title would show twice on the same screen.
            val shown = listOfNotNull(keep?.takeIf { t === keepTab }, fresh?.takeIf { t === shownTab })
            val items = if (shown.isEmpty()) t.items else t.items.filterNot { i -> shown.any { it === i } }
            if (items.isEmpty()) null else if (items.size == t.items.size) t else LumenTab(t.row, items)
        }
    }
    val list = rememberLazyListState()
    // ▼ from the large tile goes to the first card of the row below, not to whichever card lies under the tile's middle.
    val belowFirst = remember { androidx.compose.ui.focus.FocusRequester() }
    val scope = rememberCoroutineScope()
    // The first row's own state, so ▼ can bring it back to its start (a row moved to the far right has no first card to land on).
    val firstRowState = rememberLazyListState()
    val downFirst = Modifier.onPreviewKeyEvent { e ->
        if (e.type == androidx.compose.ui.input.key.KeyEventType.KeyDown && e.key == androidx.compose.ui.input.key.Key.DirectionDown) {
            scope.launch {
                if (firstRowState.firstVisibleItemIndex != 0 || firstRowState.firstVisibleItemScrollOffset != 0) {
                    firstRowState.scrollToItem(0)
                    androidx.compose.runtime.withFrameNanos { }
                    androidx.compose.runtime.withFrameNanos { }
                }
                runCatching { belowFirst.requestFocus() }
            }
            true
        } else false
    }
    var art by remember { mutableStateOf(keep?.backdrop ?: keep?.art) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    // glcn: the page moves only when it has to, as on the good TV apps: a row that is already whole on screen stays
    // where it is (only the focus moves); one cut off at the foot slides up just enough to show whole; one above the
    // top, or the first, comes back to the top.
    suspend fun reveal(index: Int) {
        val info = list.layoutInfo
        if (index == 0) {
            if (list.firstVisibleItemIndex != 0 || list.firstVisibleItemScrollOffset != 0) list.animateScrollToItem(0)
            return
        }
        val item = info.visibleItemsInfo.firstOrNull { it.index == index }
        if (item == null) { list.animateScrollToItem(index); return }
        val bottom = info.viewportSize.height - info.beforeContentPadding - with(density) { 40.mpx.toPx() }
        val end = item.offset + item.size
        when {
            item.offset < 0 -> list.animateScrollToItem(index)
            end > bottom -> list.animateScrollBy((end - bottom).toFloat())
        }
    }
    fun focusAt(index: Int, picture: String?) {
        onChildFocused()
        if (picture != null) art = picture
        scope.launch { reveal(index) }
    }
    Box(modifier.fillMaxSize()) {
        TrialBackdrop(art)
        CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides StillOnFocus) {
            // The page's entry is the whole column: coming back from the menu lands on the card last focused, which
            // may be far below the mosaic (no longer composed), instead of on a tile that is not there.
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize().focusRequester(entry).focusRestorer().focusGroup(),
                contentPadding = PaddingValues(start = contentStart + 24.mpx, end = 56.mpx, top = 150.mpx, bottom = 420.mpx),
                verticalArrangement = Arrangement.spacedBy(26.mpx),
            ) {
                item(key = "mosaic") {
                    Row(Modifier.fillMaxWidth().height(FY_MOSAIC_H.mpx), horizontalArrangement = Arrangement.spacedBy(18.mpx)) {
                        // Keep watching, large: two columns by two rows.
                        Tile(
                            keepClick, Modifier.weight(2f).fillMaxHeight().then(toMenu).then(downFirst)
                                .onFocusChanged { if (it.hasFocus) focusAt(0, keep?.backdrop ?: keep?.art) },
                            picture = keep?.backdrop ?: keep?.art,
                            onLongClick = keepHold,
                        ) {
                            Column(Modifier.align(Alignment.BottomStart).padding(26.mpx), verticalArrangement = Arrangement.spacedBy(8.mpx)) {
                                Text(HomeRow.HERO.displayTitle().uppercase(), style = stageText(15, 800), color = Color.White, maxLines = 1,
                                    modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.mpx)).padding(horizontal = 10.mpx, vertical = 3.mpx))
                                Text(keep?.title.orEmpty(), style = stageDisplay(40), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                keep?.line?.let { Text(it, style = stageText(19, 700), color = Color.White.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                keep?.progress?.takeIf { it > 0f }?.let { StageProgress(it.coerceIn(0f, 1f), Modifier.width(320.mpx)) }
                            }
                        }
                            Row(Modifier.weight(2f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(18.mpx)) {
                                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(18.mpx)) {
                                // The channel on air.
                                Tile(live?.onClick ?: {}, Modifier.weight(1f).fillMaxWidth().then(toMenu).then(if (fresh == null) downFirst else Modifier).onFocusChanged { if (it.hasFocus) focusAt(0, live?.art) }, picture = live?.art) {
                                    // No picture for the programme: a dark card with the channel's logo, so the words read.
                                    if (live?.art == null) {
                                        Box(Modifier.fillMaxSize().background(Color(0xFF161B22)))
                                        live?.logo?.takeIf { it.isNotEmpty() }?.let {
                                            AsyncImage(model = it, contentDescription = null, contentScale = ContentScale.Fit,
                                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 20.mpx).height(76.mpx))
                                        }
                                    }
                                    Column(Modifier.align(Alignment.BottomStart).padding(16.mpx)) {
                                        Text(stringResource(R.string.player_live).uppercase(), style = stageText(13, 800), color = Color.White,
                                            modifier = Modifier.background(Color(0xFFE5484D), RoundedCornerShape(6.mpx)).padding(horizontal = 8.mpx, vertical = 2.mpx))
                                        Spacer(Modifier.height(8.mpx))
                                        Text(live?.title.orEmpty(), style = stageText(18, 800), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        live?.line?.let { Text(it, style = stageText(14, 600), color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    }
                                }
                                    if (fresh != null) {
                                // What is new in the playlists.
                                Tile(fresh?.onClick ?: {}, Modifier.weight(1f).fillMaxWidth().then(downFirst).onFocusChanged { if (it.hasFocus) focusAt(0, fresh?.backdrop ?: fresh?.art) }, picture = fresh?.backdrop ?: fresh?.art) {
                                    if (fresh != null) Column(Modifier.align(Alignment.BottomStart).padding(16.mpx)) {
                                        Text(stringResource(if (pickTab != null) R.string.glcn_home_foryou_pick else R.string.glcn_home_foryou_new).uppercase(), style = stageText(13, 800), color = Color.White, maxLines = 1)
                                        Text(fresh?.title.orEmpty(), style = stageText(18, 800), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        fresh?.line?.let { Text(it, style = stageText(14, 600), color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    }
                                }
                                    }
                                }
                                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(18.mpx)) {
                                // The match: the score between its two sides.
                                Tile(match?.let { m -> { onOpenMatch(m) } } ?: {}, onLongClick = match?.let { m -> holdMatch?.let { h -> { h(m) } } }, modifier = Modifier.weight(1f).fillMaxWidth().then(toMenu).onFocusChanged { if (it.hasFocus) focusAt(0, null) }, picture = null) {
                                    if (match != null) Box(Modifier.fillMaxSize()) {
                                        // As the cards of "Deportes en directo": the ground, the state, the crests and score; the sides and the competition under them.
                                        ForYouMatchFace(match)
                                        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 16.mpx, vertical = 12.mpx)) {
                                            Text(match.home?.team?.shortName.orEmpty() + " – " + match.away?.team?.shortName.orEmpty(), style = stageText(17, 800), color = StageColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                tv.own.owntv.features.sports.LeagueLead(match, 22)
                                                Text(if (isNext) stringResource(R.string.glcn_home_foryou_next_match).uppercase() + " · " + nextDay else tv.own.owntv.features.sports.leagueName(match), style = stageText(14, 700), color = if (isNext) stageAccent.ink else StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    } else Text(stringResource(R.string.glcn_home_foryou_no_match), style = stageText(16, 600), color = StageColors.Muted, modifier = Modifier.align(Alignment.Center))
                                }
                                // Tonight: each line is its own stop. OK on one already on air goes to its channel; on a later one it
                                // sets (or clears) its reminder, as the classic Tonight row does.
                                Column(
                                    Modifier.weight(1f).fillMaxWidth().background(StageColors.Ink.copy(alpha = 0.06f), RoundedCornerShape(22.mpx)).padding(horizontal = 8.mpx, vertical = 10.mpx),
                                    verticalArrangement = Arrangement.spacedBy(1.mpx),
                                ) {
                                    Text(stringResource(R.string.glcn_home_foryou_tonight).uppercase(), style = stageText(13, 800), color = StageColors.Muted, maxLines = 1, modifier = Modifier.padding(start = 10.mpx, bottom = 3.mpx))
                                    tonight.forEach { t ->
                                        val set = reminders.any { it.channelId == t.channel.id && it.startMs == t.programme.startMs }
                                        StageSurface(
                                            onClick = {
                                                if (t.programme.startMs <= System.currentTimeMillis()) onPlayChannel(t.channel.id, tonight.map { it.channel })
                                                else onToggleReminder(t)
                                            },
                                            radius = 12.mpx, focusStyle = StageFocus.FX,
                                            modifier = Modifier.fillMaxWidth().height(34.mpx).then(if (t === tonight.last()) downFirst else Modifier).onFocusChanged { if (it.hasFocus) focusAt(0, t.programme.imageUrl) },
                                        ) { _ ->
                                            Row(Modifier.padding(horizontal = 10.mpx), horizontalArrangement = Arrangement.spacedBy(8.mpx), verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    timeFmt.format(java.util.Date(t.programme.startMs)), style = stageText(15, 800),
                                                    color = if (set) stageAccent.onAccent else stageAccent.ink, maxLines = 1,
                                                    modifier = if (set) Modifier.background(stageAccent.accent, RoundedCornerShape(6.mpx)).padding(horizontal = 6.mpx) else Modifier,
                                                )
                                                Text(t.programme.title, style = stageText(15, 600), color = StageColors.Body, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                                Text(tv.own.owntv.core.live.ProviderTags.parse(t.channel.name).name, style = stageText(13, 600), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 120.mpx))
                                            }
                                        }
                                    }
                                }
                                }
                            }
                    }
                }
                itemsIndexed(rows, key = { _, t -> "r" + t.row.name }) { i, t ->
                    // Each row holds its focused card still at its start and slides the others under it, as the rest
                    // of the app's rows do; ▲▼ come back to the card last focused in it.
                    val ownRowState = rememberLazyListState()
                    val rowState = if (i == 0) firstRowState else ownRowState
                    // A new first card (the channel just watched, the title just continued) brings the row back to its
                    // start: left to itself the list keeps the old card in place and the new one sits off to the left.
                    LaunchedEffect(t.items.firstOrNull()?.key) { rowState.scrollToItem(0) }
                    Column(Modifier.offset(x = (-FY_RING).mpx), verticalArrangement = Arrangement.spacedBy(2.mpx)) {
                        Text(t.row.displayTitle(), style = stageText(20, 800), color = StageColors.Text, maxLines = 1, modifier = Modifier.padding(start = FY_RING.mpx, bottom = 6.mpx))
                        LazyRow(
                            state = rowState,
                            modifier = Modifier.fillMaxWidth().focusRestorer().focusGroup(),
                            horizontalArrangement = Arrangement.spacedBy(16.mpx),
                            contentPadding = PaddingValues(start = FY_RING.mpx, top = FY_RING.mpx, bottom = FY_RING.mpx, end = 1200.mpx),
                        ) {
                            itemsIndexed(t.items, key = { _, x -> x.key }) { j, x ->
                                // glcn: on Keep watching OK carries on with the episode; a long OK opens its page.
                                val resumes = t.row == HomeRow.HERO && x.onPlay != null
                                val cardClick: () -> Unit = (if (resumes) x.onPlay else null) ?: x.onClick
                                val cardHold: (() -> Unit)? = x.match?.let { m -> holdMatch?.let { h -> { h(m) } } }
                                    ?: x.onRemove?.let { { removeFor = x } }
                                    ?: (if (resumes) ({ x.onClick() }) else null)
                                StageStill(
                                    title = x.title, line = x.line, onClick = cardClick, onLongClick = cardHold, width = FY_CARD_W.mpx, height = FY_CARD_H.mpx,
                                    titleSize = 17, lineSize = 14, progress = x.progress, lift = false,
                                    modifier = (if (i == 0 && j == 0) Modifier.focusRequester(belowFirst) else Modifier).onFocusChanged {
                                        if (it.hasFocus) {
                                            focusAt(i + 1, x.backdrop ?: x.art)
                                            scope.launch { if (tv.own.owntv.glcn.LowRam.on) rowState.scrollToItem(j) else rowState.animateScrollToItem(j) }
                                        }
                                    },
                                ) {
                                    val pic = x.backdrop ?: x.art
                                    if (x.match != null) { ForYouMatchFace(x.match); return@StageStill }
                                    // A match has no picture: its two crests (or its competition's mark) stand for it, as in the Dock.
                                    if (pic == null && x.crests != null) Row(
                                        Modifier.fillMaxSize().background(stageAccent.accent.copy(alpha = 0.14f)),
                                        horizontalArrangement = Arrangement.spacedBy(18.mpx, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) { x.crests.forEach { tv.own.owntv.features.sports.Crest(it, 64) } }
                                    else if (pic == null && x.match != null) Box(Modifier.fillMaxSize().background(stageAccent.accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                        tv.own.owntv.features.sports.LeagueMark(x.match, 72)
                                    }
                                    else if (pic != null) AsyncImage(model = pic, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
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
    removeFor?.let { item ->
        val forgetAll = item.onRemoveAll
        KeepWatchingMenu(
            title = item.title,
            onRemove = { item.onRemove?.invoke() },
            onDismiss = { removeFor = null },
            label = if (forgetAll != null) stringResource(R.string.glcn_recent_forget_one, item.title)
            else stringResource(R.string.glcn_remove_from_continue),
            // On Recently watched the second choice forgets them all; on the large card it is the way to the
            // title's page, which a hold used to open on its own.
            onMove = forgetAll ?: (if (item === keep && keepResumes) ({ keep?.onClick?.invoke() }) else null),
            secondLabel = if (forgetAll != null) stringResource(R.string.glcn_recent_forget_all)
            else stringResource(R.string.glcn_dock_details),
            secondIcon = if (forgetAll != null) tv.own.owntv.ui.components.OwnTVIcon.TRASH
            else tv.own.owntv.ui.components.OwnTVIcon.INFO,
        )
    }
    if (sportsVm != null) menuFor?.let { m ->
        val cfg by sportsVm.sportsConfig.collectAsStateWithLifecycle()
        tv.own.owntv.features.sports.FollowRemindMenu(
            match = m, config = cfg, channels = menuChannels, now = System.currentTimeMillis(),
            onFollow = { sportsVm.toggleTeam(it) }, onRemind = { sportsVm.remind(m, menuChannels) }, onDismiss = { menuFor = null },
        )
    }
}

/** One tile of the mosaic: its picture under a dark foot so the words on it read, or a plain tint. */
@Composable
private fun Tile(onClick: () -> Unit, modifier: Modifier, picture: String?, onLongClick: (() -> Unit)? = null, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    StageSurface(
        onClick = onClick, onLongClick = onLongClick, radius = 22.mpx, focusStyle = StageFocus.FX, modifier = modifier,
        idle = Modifier.background(StageColors.Ink.copy(alpha = 0.06f), RoundedCornerShape(22.mpx)),
        contentAlignment = Alignment.TopStart,
    ) { focused ->
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.mpx))) {
            if (picture != null) {
                AsyncImage(model = picture, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.82f))))
            }
            content()
            // The focus fill sits under the picture, so a tile with one showed no focus: the ring goes over it.
            if (focused) {
                // A style with a second accent (Brasa) rings in its gradient, as the other cards do.
                val a = stageAccent
                val second = if (a.ownSecond) a.second else tv.own.owntv.glcn.EmberFocus.second
                val ring: Brush = if (second == null) SolidColor(a.accent) else Brush.horizontalGradient(
                    if (a.ownSecond) tv.own.owntv.glcn.EmberFocus.stops(a.accent, second) else tv.own.owntv.glcn.EmberFocus.sweepOf(a.accent, second),
                )
                Box(Modifier.fillMaxSize().border(5.mpx, ring, RoundedCornerShape(22.mpx)))
            }
        }
    }
}

/** Room around a row's cards for their focus ring, which a list would otherwise cut at its edge. */
private const val FY_RING = 12
private const val FY_MOSAIC_H = 480
private const val FY_CARD_W = 330
private const val FY_CARD_H = 186

/**
 * glcn: a match card of the "For you" Home: the ground's photo when there is one (else a tint), the state in a corner
 * — red with the minute while live, the kick-off (with its day when it is not today) before — and the two crests,
 * with the score between them once it has started.
 */
@Composable
private fun ForYouMatchFace(m: Match) {
    val photo = tv.own.owntv.glcn.venuePhoto(m)
    val timeFmt = tv.own.owntv.ui.format.rememberSystemTimeFormatter()
    Box(Modifier.fillMaxSize()) {
        val court = if (photo == null) tv.own.owntv.glcn.courtOf(m) else null
        if (photo != null) VenueBackdrop(photo, 18.mpx, creditSize = 9f)
        else if (court != null) CourtBackdrop(court, 18.mpx)
        else Box(Modifier.fillMaxSize().background(stageAccent.accent.copy(alpha = 0.14f)))
        Box(Modifier.align(Alignment.TopStart).padding(10.mpx)) {
            if (m.isLive) tv.own.owntv.features.sports.LiveMark(tv.own.owntv.features.sports.clockText(m), 13f)
            else {
                val sameDay = java.time.LocalDate.now() == java.time.Instant.ofEpochMilli(m.startMs).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                val label = (if (sameDay) "" else java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault()).format(java.util.Date(m.startMs)) + " ") + timeFmt(m.startMs)
                Text(label, style = stageText(13, 800), color = Color.White, maxLines = 1,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.mpx)).padding(horizontal = 8.mpx, vertical = 2.mpx))
            }
        }
        Row(Modifier.fillMaxSize().padding(top = 18.mpx), horizontalArrangement = Arrangement.spacedBy(14.mpx, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            if (m.competitors.size >= 2) {
                tv.own.owntv.features.sports.Crest(m.home?.team, 62)
                if (m.isLive || m.state == MatchState.POST) Text(
                    tv.own.owntv.features.sports.scoreText(m.sport, m.home?.score) + " – " + tv.own.owntv.features.sports.scoreText(m.sport, m.away?.score),
                    style = stageText(26, 800), color = StageColors.Text, maxLines = 1,
                )
                tv.own.owntv.features.sports.Crest(m.away?.team, 62)
            } else tv.own.owntv.features.sports.LeagueMark(m, 72)
        }
    }
}
