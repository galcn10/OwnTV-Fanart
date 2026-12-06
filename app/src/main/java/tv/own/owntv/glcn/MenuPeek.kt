package tv.own.owntv.glcn

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import tv.own.owntv.R
import tv.own.owntv.core.epg.displayLogoUrl
import tv.own.owntv.core.nav.MainSection
import tv.own.owntv.features.home.HomeViewModel
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageAccent
import tv.own.owntv.ui.theme.stageText

/**
 * glcn (beta): the live top bar. With "Open sections with OK" on, moving along the top bar no longer opens the
 * sections — so the one under the cursor shows a glimpse of itself under the bar instead: the channels last
 * watched, the films and series to go on with or just added, today's matches. A glimpse only: it takes no focus,
 * OK still opens the section. Nothing in the stable app; nothing with the side menu or the sections opening on rest.
 */
object MenuPeek {
    /** The top-bar entry the cursor rests on, when it is not the open section. */
    var section by mutableStateOf<MainSection?>(null)
        private set

    val enabled: Boolean get() = tv.own.owntv.BuildConfig.GLCN_BETA && MenuOkPref.on

    fun track(entry: MainSection, focused: Boolean, open: Boolean) {
        if (!enabled) { section = null; return }
        if (focused) section = entry.takeIf { !open && it in PEEKABLE } else if (section == entry) section = null
    }

    fun clear() { section = null }

    /** glcn (beta): Home layouts 4 and 5 (Now and next, For you) are drawn by LumenHome, as the Dock (3) is. */
    fun trialHome(layout: Int): Boolean = tv.own.owntv.BuildConfig.GLCN_BETA && layout in 4..5

    private val PEEKABLE = setOf(MainSection.LIVE_TV, MainSection.EPG, MainSection.SPORTS, MainSection.MOVIES, MainSection.SERIES)
}

/**
 * glcn: the glimpse laid over the shell, under the top bar — its own function, so the shell's body (already at
 * the JVM's size limit for one method) only gains a call.
 */
@Composable
fun ShellMenuPeek(navStyle: tv.own.owntv.core.settings.SettingsRepository.NavStyle, homeVm: HomeViewModel, open: MainSection) {
    if (navStyle != tv.own.owntv.core.settings.SettingsRepository.NavStyle.TOP || !MenuPeek.enabled) return
    Box(Modifier.fillMaxSize().zIndex(4f)) {
        MenuPeekPanel(homeVm, open, Modifier.align(Alignment.TopStart).padding(start = 40.mpx, end = 40.mpx, top = 118.mpx).fillMaxWidth())
    }
}

private class PeekCard(val title: String, val line: String?, val picture: String?, val logo: String? = null, val progress: Float? = null)

/** The glimpse itself, under the bar: the section's name, OK to open it, and its first cards. */
@Composable
fun MenuPeekPanel(homeVm: HomeViewModel, open: MainSection, modifier: Modifier = Modifier) {
    // The section just opened with OK keeps the focus on its entry: no glimpse of what is already on screen.
    val wanted = MenuPeek.section?.takeIf { it != open }
    // A cursor passing over the entries shows nothing: only one that rests a moment.
    var shown by remember { mutableStateOf<MainSection?>(null) }
    LaunchedEffect(wanted) {
        if (wanted == null) { shown = null; return@LaunchedEffect }
        delay(PEEK_DELAY_MS)
        shown = wanted
    }
    val state by homeVm.uiState.collectAsStateWithLifecycle()
    val sportsVm: tv.own.owntv.features.sports.SportsViewModel = org.koin.androidx.compose.koinViewModel()
    val matches by sportsVm.homeRow.collectAsStateWithLifecycle()
    AnimatedVisibility(
        visible = shown != null,
        modifier = modifier,
        enter = fadeIn(androidx.compose.animation.core.tween(220)) + slideInVertically(androidx.compose.animation.core.tween(280)) { -it / 10 },
        exit = fadeOut(androidx.compose.animation.core.tween(140)) + slideOutVertically(androidx.compose.animation.core.tween(160)) { -it / 14 },
    ) {
        val section = shown ?: return@AnimatedVisibility
        val now = System.currentTimeMillis()
        val cards: List<PeekCard> = when (section) {
            MainSection.LIVE_TV, MainSection.EPG -> {
                val guide = state.recentGuide.programmes + state.favoriteGuide.programmes
                (state.recentLive + state.favoriteLive).distinctBy { it.id }.take(PEEK_CARDS).map { ch ->
                    val p = guide[ch.id]?.firstOrNull { now >= it.startMs && now < it.stopMs }
                    PeekCard(p?.title ?: ch.name, ch.name, p?.imageUrl?.takeIf { it.isNotBlank() }, logo = ch.displayLogoUrl?.takeIf { it.isNotBlank() },
                        progress = p?.let { ((now - it.startMs).toFloat() / (it.stopMs - it.startMs).coerceAtLeast(1L)).coerceIn(0f, 1f) })
                }
            }
            MainSection.MOVIES -> state.continueMovies.map { PeekCard(it.title, it.subtitle, it.backdropUrl ?: it.posterUrl, progress = it.durationMs.takeIf { d -> d > 0 }?.let { d -> it.positionMs.toFloat() / d }) } +
                state.recentMovies.map { PeekCard(it.name, it.year?.toString(), it.backdropUrl ?: it.posterUrl) }
            MainSection.SERIES -> state.continueSeries.map { PeekCard(it.title, it.subtitle, it.backdropUrl ?: it.posterUrl, progress = it.durationMs.takeIf { d -> d > 0 }?.let { d -> it.positionMs.toFloat() / d }) } +
                state.recentSeries.map { PeekCard(it.name, it.year?.toString(), it.backdropUrl ?: it.posterUrl) }
            MainSection.SPORTS -> matches.take(PEEK_CARDS).map { m ->
                PeekCard(
                    listOfNotNull(m.home?.team?.shortName, m.away?.team?.shortName).joinToString(" – ").ifBlank { m.title },
                    tv.own.owntv.features.sports.leagueName(m),
                    null, logo = m.home?.team?.logoUrl,
                )
            }
            else -> emptyList()
        }.take(PEEK_CARDS)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.mpx))
                .background(tv.own.owntv.ui.theme.LocalStagePalette.current.page.copy(alpha = 0.94f))
                .padding(horizontal = 26.mpx, vertical = 20.mpx),
            verticalArrangement = Arrangement.spacedBy(14.mpx),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(section.labelRes), style = tv.own.owntv.ui.theme.stageDisplay(30), color = StageColors.Text, maxLines = 1, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.glcn_menu_peek_hint), style = stageText(16, 600), color = StageColors.Muted, maxLines = 1)
            }
            if (cards.isEmpty()) Text(stringResource(R.string.glcn_menu_peek_empty), style = stageText(18, 500), color = StageColors.Muted)
            else Row(horizontalArrangement = Arrangement.spacedBy(16.mpx)) {
                cards.forEach { c ->
                    Column(Modifier.width(PEEK_CARD_W.mpx), verticalArrangement = Arrangement.spacedBy(6.mpx)) {
                        Box(Modifier.size(PEEK_CARD_W.mpx, PEEK_CARD_H.mpx).clip(RoundedCornerShape(14.mpx)).background(stageAccent.accent.copy(alpha = 0.14f))) {
                            if (c.picture != null) AsyncImage(model = c.picture, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            if (c.logo != null) {
                                if (c.picture != null) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.7f))))
                                AsyncImage(
                                    model = c.logo, contentDescription = null, contentScale = ContentScale.Fit,
                                    modifier = if (c.picture != null) Modifier.align(Alignment.BottomStart).padding(10.mpx).size(70.mpx, 40.mpx)
                                    else Modifier.align(Alignment.Center).fillMaxSize().padding(26.mpx),
                                )
                            }
                            c.progress?.takeIf { it > 0f }?.let { p ->
                                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(10.mpx)) {
                                    tv.own.owntv.ui.stage.StageProgress(p, Modifier.fillMaxWidth())
                                }
                            }
                        }
                        Text(c.title, style = stageText(16, 700), color = StageColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        c.line?.let { Text(it, style = stageText(13, 500), color = StageColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }
    }
}

private const val PEEK_DELAY_MS = 280L
private const val PEEK_CARDS = 6
private const val PEEK_CARD_W = 262
private const val PEEK_CARD_H = 147
