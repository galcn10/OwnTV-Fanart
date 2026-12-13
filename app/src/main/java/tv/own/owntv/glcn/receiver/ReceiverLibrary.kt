package tv.own.owntv.glcn.receiver

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tv.own.owntv.R
import tv.own.owntv.features.downloads.StageAction
import tv.own.owntv.features.downloads.StageDownloadRow
import tv.own.owntv.features.downloads.StageListLabel
import tv.own.owntv.features.downloads.StageReady
import tv.own.owntv.features.downloads.StatusLine
import tv.own.owntv.features.downloads.fileSize
import tv.own.owntv.features.downloads.recordingWhen
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx

/**
 * glcn: what the receiver's disk holds, for the Recordings tab. Read when the tab opens and after each change; an
 * unreachable receiver leaves the list empty rather than showing an error nobody can act on from a list.
 */
object ReceiverLibrary {
    var movies by mutableStateOf<List<ReceiverMovie>>(emptyList())
        private set
    var timers by mutableStateOf<List<ReceiverTimer>>(emptyList())
        private set
    var disk by mutableStateOf<ReceiverDisk?>(null)
        private set

    /** 0 newest first, 1 by name, 2 biggest first — Downloads' order, applied to what the receiver holds. */
    var order = 0
    private fun sorted(l: List<ReceiverMovie>) = when (order) {
        1 -> l.sortedBy { it.title.lowercase() }
        2 -> l.sortedByDescending { it.bytes }
        else -> l.sortedByDescending { it.startSec }
    }
    fun resort() { movies = sorted(movies) }

    /** Row ids sit far below any recording's (which are positive) and any series rule's (small negatives). */
    private const val BASE = -1_000_000L
    fun movieId(index: Int): Long = BASE - index
    fun timerId(index: Int): Long = BASE - 100_000 - index

    /** Every row id, in the order the list draws them. */
    fun rowIds(): List<Long> = if (!ReceiverStore.config.configured) emptyList() else
        timers.indices.map(::timerId) + movies.indices.map(::movieId)

    suspend fun refresh() {
        if (!ReceiverStore.config.configured) { movies = emptyList(); timers = emptyList(); disk = null; return }
        val client = OpenWebifClient(ReceiverStore.config)
        withContext(Dispatchers.IO) {
            val m = client.movies().getOrNull()
            val t = client.timers().getOrNull()
            val d = client.disk().getOrNull()
            withContext(Dispatchers.Main) {
                if (m != null) movies = sorted(m)
                if (t != null) timers = t.filter { !it.disabled && it.endSec * 1000 > System.currentTimeMillis() }.sortedBy { it.beginSec }
                disk = d
            }
        }
    }

    suspend fun delete(movie: ReceiverMovie) {
        withContext(Dispatchers.IO) { OpenWebifClient(ReceiverStore.config).deleteMovie(movie) }
        refresh()
    }

    suspend fun cancel(timer: ReceiverTimer) {
        withContext(Dispatchers.IO) { OpenWebifClient(ReceiverStore.config).deleteTimer(timer) }
        refresh()
    }

    /** A local address the app itself serves the recording from, so the players never talk to the receiver directly. */
    fun playUrl(movie: ReceiverMovie): String? = ReceiverProxy.urlFor(movie)

    /** Nothing to send: the local address needs no credentials (the proxy adds them). */
    fun playHeaders(): String? = null
}

/** The "On the receiver" group of the Recordings tab: what it will record, then what it has recorded. */
fun LazyListScope.receiverItems(
    focusOf: (Long) -> FocusRequester,
    onFocused: (Long) -> Unit,
    onPlay: (ReceiverMovie) -> Unit,
    onDeleteMovie: (Long, ReceiverMovie) -> Unit,
    onCancelTimer: (Long, ReceiverTimer) -> Unit,
) {
    val timers = ReceiverLibrary.timers
    val movies = ReceiverLibrary.movies
    if (!ReceiverStore.config.configured || (timers.isEmpty() && movies.isEmpty())) return
    item(key = "rx_hdr") { ReceiverHeader() }
    itemsIndexed(timers) { i, t ->
        val id = ReceiverLibrary.timerId(i)
        StageDownloadRow(
            title = t.name, line = t.channel, path = null,
            onFocused = { onFocused(id) }, focus = focusOf(id),
            actions = listOf(StageAction(stringResource(R.string.common_cancel), OwnTVIcon.CLOSE) { onCancelTimer(id, t) }),
            onClick = null, art = { ReceiverArt() },
        ) {
            if (t.running) StatusLine(stringResource(R.string.recording_group_now), tv.own.owntv.ui.theme.stageAccent.accent)
            else StatusLine(recordingWhen(t.beginSec * 1000))
        }
    }
    itemsIndexed(movies) { i, m ->
        val id = ReceiverLibrary.movieId(i)
        val minutes = (m.lengthSec / 60).toInt().coerceAtLeast(1)
        StageDownloadRow(
            title = m.title, line = buildList {
                if (m.channel.isNotBlank()) add(m.channel)
                add(pluralStringResource(R.plurals.recording_minutes, minutes, minutes))
                if (m.bytes > 0) add(fileSize(m.bytes))
            }.joinToString(" · "),
            path = null, onFocused = { onFocused(id) }, focus = focusOf(id),
            actions = listOf(StageAction(stringResource(R.string.common_delete), OwnTVIcon.TRASH) { onDeleteMovie(id, m) }),
            onClick = { onPlay(m) }, art = { ReceiverArt() },
        ) { StageReady() }
    }
}

@Composable
private fun ReceiverHeader() {
    val free = ReceiverLibrary.disk?.freeBytes?.takeIf { it > 0 }
    val label = stringResource(R.string.glcn_rx_section) +
        (free?.let { "  ·  " + stringResource(R.string.glcn_rx_free, fileSize(it)) } ?: "")
    StageListLabel(label, first = false)
}

@Composable
private fun ReceiverArt() {
    Box(Modifier.fillMaxSize().background(tv.own.owntv.ui.stage.stageStillBack), contentAlignment = Alignment.Center) {
        tv.own.owntv.ui.components.OwnTVIcon(OwnTVIcon.REC, StageColors.Muted, Modifier.size(56.mpx))
    }
}
