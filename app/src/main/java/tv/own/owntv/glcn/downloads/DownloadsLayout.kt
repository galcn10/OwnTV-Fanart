package tv.own.owntv.glcn.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import tv.own.owntv.ui.theme.mpxSp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import tv.own.owntv.R
import tv.own.owntv.core.metadata.MetadataImages
import tv.own.owntv.core.metadata.ProgrammeArtResolver
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StagePoster
import tv.own.owntv.ui.stage.StageTab
import tv.own.owntv.ui.stage.StageTool
import tv.own.owntv.ui.stage.stageStillBack
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx

/** glcn: which kind of thing Downloads shows — the quick menu above the list. */
enum class DlFilter { ALL, DOWNLOADING, RECORDINGS, RECEIVER, SERVERS, MOVIES, SERIES }

/** glcn: how each group is ordered. */
enum class DlSort { RECENT, NAME, SIZE }

/** One finished item as a card in the picture view. */
class DlCard(
    val id: Long,
    val title: String,
    val line: String,
    /** A picture of its own (a poster, a download's art); null for a recording, which looks one up. */
    val art: String?,
    val channelLogo: String?,
    val play: (() -> Unit)?,
    val delete: () -> Unit,
    /** The channel's name, shown on the card when there is no picture and no logo. */
    val channel: String? = null,
)

/**
 * glcn: the quick menu — a tab for each kind of thing with how many there are, so a long list is one ◀ ▶ away
 * from the part wanted — and, at its right end, the order and the way of showing (list or pictures).
 */
@Composable
fun DownloadsTabs(
    counts: Map<DlFilter, Int>,
    filter: DlFilter,
    onFilter: (DlFilter) -> Unit,
    sort: DlSort,
    onSort: () -> Unit,
    grid: Boolean,
    onGrid: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.focusGroup(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.mpx)) {
        DlFilter.entries.filter { it == DlFilter.ALL || (counts[it] ?: 0) > 0 }.forEach { f ->
            StageTab(
                label = stringResource(filterLabel(f)),
                count = (counts[f] ?: 0).takeIf { it > 0 }?.toString().orEmpty(),
                selected = filter == f,
                onClick = { onFilter(f) },
            )
        }
        Box(Modifier.size(18.mpx))
        StageTool(
            text = stringResource(R.string.glcn_dl_sort, stringResource(sortLabel(sort))),
            icon = OwnTVIcon.SORT, onClick = onSort,
        )
        StageTool(
            text = stringResource(if (grid) R.string.glcn_dl_view_grid else R.string.glcn_dl_view_list),
            icon = OwnTVIcon.LIST_GRID, onClick = onGrid,
        )
    }
}

private fun filterLabel(f: DlFilter): Int = when (f) {
    DlFilter.ALL -> R.string.glcn_dl_all
    DlFilter.DOWNLOADING -> R.string.glcn_dl_downloading
    DlFilter.RECORDINGS -> R.string.glcn_dl_recordings
    DlFilter.RECEIVER -> R.string.glcn_rx_section
    DlFilter.SERVERS -> R.string.glcn_dl_servers
    DlFilter.MOVIES -> R.string.common_nav_movies
    DlFilter.SERIES -> R.string.common_nav_series
}

private fun sortLabel(s: DlSort): Int = when (s) {
    DlSort.RECENT -> R.string.glcn_dl_sort_recent
    DlSort.NAME -> R.string.glcn_dl_sort_name
    DlSort.SIZE -> R.string.glcn_dl_sort_size
}

fun DlSort.next(): DlSort = DlSort.entries[(ordinal + 1) % DlSort.entries.size]

/**
 * glcn: a recording's poster, looked up as the guide looks up a film's. Sport and other live captures (titled
 * "(EN DIRECTO) …" or "A - B - Competition") are not looked up: a wrong film is worse than the channel's logo.
 */
@Composable
fun rememberFilmDetails(title: String, enabled: Boolean = true): tv.own.owntv.core.metadata.MovieDetails? {
    val clean = title.trim()
    val skip = !enabled || clean.startsWith("(") || clean.contains(" - ") || clean.length < 3
    val resolver: ProgrammeArtResolver = org.koin.compose.koinInject()
    return produceState<tv.own.owntv.core.metadata.MovieDetails?>(null, clean) {
        value = if (skip) null else runCatching { resolver.filmFor(clean, null) }.getOrNull()
    }.value
}

/** glcn: the poster of [rememberFilmDetails], which is all the card itself needs. */
@Composable
fun rememberFilmPoster(title: String, enabled: Boolean = true): String? =
    rememberFilmDetails(title, enabled)?.posterPath?.let { MetadataImages.poster(it, "w342") }

/** glcn: what can be done with the card under the focus. Only what applies is offered. */
@Composable
private fun DownloadCardMenu(
    open: Boolean,
    card: DlCard,
    film: tv.own.owntv.core.metadata.MovieDetails?,
    onClose: () -> Unit,
    onDetails: () -> Unit,
) {
    if (!open) return
    tv.own.owntv.ui.stage.StagePopup(onDismiss = onClose, title = card.title) {
        card.play?.let { play ->
            tv.own.owntv.ui.stage.StagePopupOption(
                title = stringResource(R.string.content_play),
                onClick = { onClose(); play() },
            )
        }
        if (film != null) {
            tv.own.owntv.ui.stage.StagePopupOption(
                title = stringResource(R.string.glcn_dl_details),
                onClick = onDetails,
            )
        }
        tv.own.owntv.ui.stage.StagePopupOption(
            title = stringResource(R.string.common_delete),
            danger = true,
            onClick = { onClose(); card.delete() },
        )
    }
}

/**
 * glcn: what the film lookup knows about this recording — what it is about, what it scored, who is in it.
 *
 * It is the same lookup that found the card its poster, so nothing is asked of the network that was not asked
 * already; this only shows what came back with it.
 */
@Composable
private fun DownloadCardDetails(
    open: Boolean,
    film: tv.own.owntv.core.metadata.MovieDetails?,
    onClose: () -> Unit,
    onTrailer: (String) -> Unit,
    onPlay: (() -> Unit)?,
) {
    if (!open || film == null) return
    val facts = listOfNotNull(
        film.year?.toString(),
        film.rating?.takeIf { it > 0 }?.let { stringResource(R.string.glcn_dl_rating, String.format(java.util.Locale.getDefault(), "%.1f", it)) },
        film.genres.take(2).takeIf { it.isNotEmpty() }?.joinToString(stringResource(R.string.content_epg_bits_separator)),
    ).joinToString(stringResource(R.string.content_epg_bits_separator))
    tv.own.owntv.ui.stage.StagePopup(
        onDismiss = onClose,
        title = film.title,
        eyebrow = facts.takeIf { it.isNotEmpty() },
        body = film.overview?.takeIf { it.isNotBlank() },
    ) {
        onPlay?.let {
            tv.own.owntv.ui.stage.StagePopupOption(title = stringResource(R.string.content_play), onClick = it)
        }
        film.trailerKey?.let { key ->
            tv.own.owntv.ui.stage.StagePopupOption(
                title = stringResource(R.string.content_play_trailer),
                onClick = { onTrailer(key) },
            )
        }
        film.cast.take(4).takeIf { it.isNotEmpty() }?.let { cast ->
            tv.own.owntv.ui.stage.StagePopupOption(
                title = stringResource(R.string.glcn_dl_cast),
                subtitle = cast.joinToString(stringResource(R.string.content_epg_bits_separator)) { it.name },
                enabled = false,
                onClick = {},
            )
        }
    }
}

/**
 * The pictures view: a card for each finished item, OK plays it, a long OK opens what can be done with it.
 *
 * glcn: a long OK used to go straight to "delete this?", which was the only thing a card could do besides play.
 * A recording the guide's own film lookup recognises -- the same one that found the card its poster -- knows far
 * more than that: what it is about, what it scored, whether there is a trailer. None of it was reachable, so the
 * long OK now opens a short list, and the details sit behind it.
 */
@Composable
fun DownloadsGrid(
    cards: List<DlCard>,
    focusOf: (Long) -> FocusRequester,
    onFocused: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 188.mpx),
        modifier = modifier.fillMaxSize().focusGroup(),
        // Room around the cards for the focus ring and its glow, so the first row and column are not cut.
        contentPadding = PaddingValues(start = 30.mpx, end = 30.mpx, top = 32.mpx, bottom = 60.mpx),
        horizontalArrangement = Arrangement.spacedBy(22.mpx),
        verticalArrangement = Arrangement.spacedBy(26.mpx),
    ) {
        items(cards, key = { it.id }) { c ->
            val sport = if (c.art == null) coverSportOf(c.title, c.channel) else null
            val film = if (c.art == null) rememberFilmDetails(c.title, enabled = sport == null || sport == CoverSport.OTHER || sport == CoverSport.DOCUMENTARY) else null
            val picture = c.art ?: film?.posterPath?.let { MetadataImages.poster(it, "w342") }
            var menuOpen by remember(c.id) { mutableStateOf(false) }
            var detailsOpen by remember(c.id) { mutableStateOf(false) }
            var trailer by remember(c.id) { mutableStateOf<String?>(null) }
            DownloadCardMenu(
                open = menuOpen, card = c, film = film,
                onClose = { menuOpen = false },
                onDetails = { menuOpen = false; detailsOpen = true },
            )
            DownloadCardDetails(
                open = detailsOpen, film = film,
                onClose = { detailsOpen = false },
                onTrailer = { key -> detailsOpen = false; trailer = key },
                onPlay = c.play?.let { play -> { detailsOpen = false; play() } },
            )
            trailer?.let { key ->
                tv.own.owntv.ui.components.TrailerPlayerScreen(videoKey = key, title = c.title, onExit = { trailer = null })
            }
            StagePoster(
                title = c.title,
                line = c.line,
                onClick = { c.play?.invoke() ?: c.delete() },
                onLongClick = { menuOpen = true },
                width = 188.mpx,
                height = 282.mpx,
                modifier = Modifier.focusRequester(focusOf(c.id)).onFocusChanged { if (it.hasFocus) onFocused(c.id) },
            ) {
                if (picture != null) {
                    AsyncImage(model = picture, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else if (sport != null && (sport.sport || c.channelLogo.isNullOrBlank())) {
                    SportCover(sport, c.channel)
                } else {
                    Box(Modifier.fillMaxSize().background(stageStillBack).padding(18.mpx), contentAlignment = Alignment.Center) {
                        if (!c.channelLogo.isNullOrBlank()) {
                            AsyncImage(model = c.channelLogo, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth())
                        } else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.mpx)) {
                            OwnTVIcon(OwnTVIcon.REC, StageColors.Muted, Modifier.size(56.mpx))
                            if (!c.channel.isNullOrBlank()) BasicText(
                                c.channel, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = TextStyle(color = StageColors.Muted, fontSize = 17.mpxSp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                            )
                        }
                    }
                }
            }
        }
    }
}
