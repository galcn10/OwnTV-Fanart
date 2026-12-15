package tv.own.owntv.features.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import tv.own.owntv.R
import tv.own.owntv.glcn.LiveAct
import tv.own.owntv.glcn.LiveKey
import tv.own.owntv.glcn.LiveKeys
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StageFocus
import tv.own.owntv.ui.stage.StageSurface
import tv.own.owntv.ui.theme.stageAccent
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.stageText

@Composable
private fun liveActLabel(act: LiveAct): String = when (act) {
    LiveAct.NONE -> stringResource(R.string.common_off)
    LiveAct.SHOW_CONTROLS -> stringResource(R.string.settings_player_ok_show_controls)
    LiveAct.LAST_CHANNEL -> stringResource(R.string.player_previous_channel)
    LiveAct.STRIP -> stringResource(R.string.glcn_livekeys_strip)
    LiveAct.HISTORY -> stringResource(R.string.glcn_livekeys_history)
    else -> remoteActionLabel(requireNotNull(act.shortcut))
}

private fun liveActIcon(act: LiveAct): OwnTVIcon = when (act) {
    LiveAct.NONE -> OwnTVIcon.MORE
    LiveAct.SHOW_CONTROLS -> OwnTVIcon.PLAY
    LiveAct.LAST_CHANNEL -> OwnTVIcon.SWAP
    LiveAct.STRIP -> OwnTVIcon.LIVE_TV
    LiveAct.HISTORY -> OwnTVIcon.PLAYLIST
    else -> remoteActionIcon(requireNotNull(act.shortcut))
}

/**
 * glcn: Settings › Remote in live TV. A switch, then the remote drawn as a cross — ▲ over ◀ OK ▶ over ▼ — each key a
 * card that says what it does pressed and held. OK on a card picks the pressed action, a held OK picks the held one.
 */
@Composable
internal fun LiveKeysSection(firstRow: Modifier = Modifier) {
    val title = stringResource(R.string.glcn_livekeys_title)
    KeyedSettingRow(
        icon = OwnTVIcon.CH_NAV,
        title = title,
        desc = stringResource(R.string.glcn_livekeys_desc),
        value = SettingValue.Switch(LiveKeys.on),
        onClick = { LiveKeys.turn(!LiveKeys.on) },
        modifier = firstRow,
    )
    if (!LiveKeys.on) return

    var dialog by remember { mutableStateOf<Pair<LiveKey, Boolean>?>(null) }
    var back by remember { mutableStateOf<LiveKey?>(null) }
    val requesters = remember { LiveKey.entries.associateWith { FocusRequester() } }
    LaunchedEffect(dialog) {
        if (dialog == null) back?.let { runCatching { requesters.getValue(it).requestFocus() } }
    }

    var shown by remember { mutableStateOf(LiveKey.OK) }

    @Composable
    fun pad(key: LiveKey, size: androidx.compose.ui.unit.Dp, radius: androidx.compose.ui.unit.Dp) {
        StageSurface(
            onClick = { back = key; dialog = key to false },
            onLongClick = { back = key; dialog = key to true },
            radius = radius,
            focusStyle = StageFocus.FX,
            modifier = Modifier.size(size).focusRequester(requesters.getValue(key)).onFocusChanged { if (it.isFocused) shown = key },
            idle = Modifier.background(StageColors.Ink.copy(alpha = 0.10f), RoundedCornerShape(radius)),
            contentAlignment = Alignment.Center,
        ) { _ -> KeyGlyph(key) }
    }

    // Left: the remote, as the SHIELD's — a rounded body with the d-pad ring. Right: what the key in focus does.
    Row(Modifier.fillMaxWidth().padding(top = 22.mpx), horizontalArrangement = Arrangement.spacedBy(40.mpx), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.width(300.mpx).height(372.mpx)
                .background(StageColors.Ink.copy(alpha = 0.05f), RoundedCornerShape(150.mpx))
                .padding(vertical = 34.mpx),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.mpx)) {
                pad(LiveKey.UP, 84.mpx, 26.mpx)
                Row(horizontalArrangement = Arrangement.spacedBy(8.mpx), verticalAlignment = Alignment.CenterVertically) {
                    pad(LiveKey.LEFT, 84.mpx, 26.mpx)
                    pad(LiveKey.OK, 84.mpx, 42.mpx)
                    pad(LiveKey.RIGHT, 84.mpx, 26.mpx)
                }
                pad(LiveKey.DOWN, 84.mpx, 26.mpx)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.mpx)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.mpx)) {
                KeyGlyph(shown)
            }
            val press = LiveKeys.pressOf(shown)
            val hold = LiveKeys.holdOf(shown)
            Text(stringResource(R.string.glcn_livekeys_press).uppercase(), style = stageText(13, 700), color = StageColors.Muted)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.mpx)) {
                OwnTVIcon(liveActIcon(press), stageAccent.accent, Modifier.size(26.mpx))
                Text(liveActLabel(press), style = stageText(24, 700), color = StageColors.Text)
            }
            Text(stringResource(R.string.glcn_livekeys_hold).uppercase(), style = stageText(13, 700), color = StageColors.Muted, modifier = Modifier.padding(top = 10.mpx))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.mpx)) {
                OwnTVIcon(liveActIcon(hold), stageAccent.accent, Modifier.size(26.mpx))
                Text(liveActLabel(hold), style = stageText(24, 700), color = StageColors.Text)
            }
            Text(stringResource(R.string.glcn_livekeys_hint), style = stageText(15, 500), color = StageColors.Muted, modifier = Modifier.padding(top = 18.mpx))
        }
    }
    KeyedSettingRow(
        icon = OwnTVIcon.SWAP,
        title = stringResource(R.string.glcn_livekeys_reset),
        value = null,
        onClick = { LiveKeys.reset() },
        modifier = Modifier.padding(top = 18.mpx),
    )

    dialog?.let { (key, hold) ->
        val close = { dialog = null }
        val current = if (hold) LiveKeys.holdOf(key) else LiveKeys.pressOf(key)
        PickerDialog(
            title = stringResource(if (hold) R.string.glcn_livekeys_hold else R.string.glcn_livekeys_press),
            options = LiveAct.entries.map { it.name to liveActLabel(it) },
            selected = current.name,
            onSelect = { name ->
                val act = LiveAct.of(name, current)
                if (hold) LiveKeys.setHold(key, act) else LiveKeys.setPress(key, act)
                close()
            },
            onDismiss = close,
            leadingIcons = LiveAct.entries.associate { it.name to liveActIcon(it) },
        )
    }
}

/** The key's face: a triangle pointing its way, or OK. */
@Composable
private fun KeyGlyph(key: LiveKey) {
    val accent = stageAccent.accent
    if (key == LiveKey.OK) {
        Text(stringResource(R.string.glcn_livekeys_ok), style = stageText(17, 900), color = accent)
        return
    }
    val turn = when (key) { LiveKey.RIGHT -> 90f; LiveKey.DOWN -> 180f; LiveKey.LEFT -> 270f; else -> 0f }
    Canvas(Modifier.size(20.mpx).rotate(turn)) {
        val path = Path().apply {
            moveTo(size.width / 2f, 0f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(path, accent)
    }
}

/** glcn: the page behind Settings › Live TV › "Remote in live TV". */
@Composable
fun LiveKeysScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    StageFullPage(
        parents = listOf(stringResource(R.string.settings_live_tv)),
        title = stringResource(R.string.glcn_livekeys_title),
        count = "",
        onBack = onBack,
        modifier = modifier,
        scroll = rememberScrollState(),
        rowsFocus = first,
    ) {
        LiveKeysSection(firstRow = Modifier.focusRequester(first))
    }
}
