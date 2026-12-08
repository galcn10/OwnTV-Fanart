package tv.own.owntv.glcn

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import tv.own.owntv.R
import tv.own.owntv.core.database.dao.ChannelDao
import tv.own.owntv.core.database.entity.ChannelLogoProjection
import tv.own.owntv.core.database.entity.SourceEntity
import tv.own.owntv.core.repository.SourceGlcnPrefs
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.components.TextInputDialog
import tv.own.owntv.ui.stage.StagePopup
import tv.own.owntv.ui.stage.StagePopupDivider
import tv.own.owntv.ui.stage.StagePopupIcon
import tv.own.owntv.ui.stage.StagePopupOption
import tv.own.owntv.ui.stage.StagePopupRadio
import tv.own.owntv.ui.theme.mpx

/** glcn: the most channel logos offered at once; a search narrows a long playlist. */
private const val LOGO_CHOICES = 160

/**
 * glcn: Playlists › a playlist › Logo — the picture that marks it in the playlist switcher and on its rows. Automatic
 * (its initial, or the service's own logo when the name says it), one of its own channels' logos (a Movistar list can
 * wear its Movistar Plus+ channel's), or any image address. Kept on this device ([SourceGlcnPrefs.logo]).
 */
@Composable
internal fun PlaylistLogoPicker(src: SourceEntity, onDismiss: () -> Unit) {
    val version by SourceGlcnPrefs.version.collectAsState()
    val chosen = remember(version, src.id) { SourceGlcnPrefs.logo(src.id) }
    LogoChooser(
        title = stringResource(R.string.glcn_src_logo), eyebrow = src.name, sourceId = src.id, chosen = chosen,
        autoLine = stringResource(R.string.glcn_src_logo_auto_line),
        onPick = { SourceGlcnPrefs.setLogo(src.id, it) }, onDismiss = onDismiss,
    )
}

/**
 * glcn: a logo for one channel (Settings › Customize › a channel › Logo) — its own, an image address, or any logo of
 * the channels in its playlist, searched by name. Kept over the playlist's and the guide's (ChannelLogoOverrides).
 */
@Composable
internal fun ChannelLogoPicker(channelId: Long, onDismiss: () -> Unit) {
    val dao = org.koin.compose.koinInject<ChannelDao>()
    var channel by remember { mutableStateOf<tv.own.owntv.core.database.entity.ChannelEntity?>(null) }
    LaunchedEffect(channelId) { channel = runCatching { dao.getById(channelId) }.getOrNull() }
    val ch = channel ?: return
    val version by tv.own.owntv.core.epg.ChannelLogoOverrides.version.collectAsState()
    val chosen = remember(version, ch.id) { tv.own.owntv.core.epg.ChannelLogoOverrides.of(ch) }
    LogoChooser(
        title = stringResource(R.string.glcn_channel_logo), eyebrow = ch.name, sourceId = ch.sourceId, chosen = chosen,
        autoLine = stringResource(R.string.glcn_channel_logo_auto_line),
        onPick = { tv.own.owntv.core.epg.ChannelLogoOverrides.set(ch, it) }, onDismiss = onDismiss,
    )
}

/** glcn: the logo picker both use — automatic, an image address, or a logo of the playlist's channels. */
@Composable
private fun LogoChooser(
    title: String, eyebrow: String, sourceId: Long, chosen: String?, autoLine: String,
    onPick: (String?) -> Unit, onDismiss: () -> Unit,
) {
    val dao = org.koin.compose.koinInject<ChannelDao>()
    var query by remember { mutableStateOf("") }
    var logos by remember { mutableStateOf<List<ChannelLogoProjection>?>(null) }
    var askAddress by remember { mutableStateOf(false) }
    var askSearch by remember { mutableStateOf(false) }
    LaunchedEffect(sourceId) { logos = runCatching { dao.logosForSource(sourceId, 2_000) }.getOrDefault(emptyList()) }
    val shown = remember(logos, query) {
        val all = logos.orEmpty()
        val q = query.trim()
        (if (q.isEmpty()) all else all.filter { it.name.contains(q, ignoreCase = true) }).take(LOGO_CHOICES)
    }

    StagePopup(onDismiss = onDismiss, title = title, eyebrow = eyebrow, width = 760.mpx) {
        StagePopupOption(
            stringResource(R.string.glcn_src_logo_auto), subtitle = autoLine,
            chosen = chosen == null,
            onClick = { onPick(null); onDismiss() },
            leading = { StagePopupRadio(chosen == null, it) },
        )
        StagePopupOption(
            stringResource(R.string.glcn_src_logo_address),
            value = chosen?.takeIf { url -> logos.orEmpty().none { it.logoUrl == url } },
            onClick = { askAddress = true },
            leading = { StagePopupIcon(OwnTVIcon.IMAGE) },
        )
        StagePopupDivider()
        StagePopupOption(
            stringResource(R.string.glcn_src_logo_search), value = query.ifBlank { null },
            onClick = { askSearch = true },
            leading = { StagePopupIcon(OwnTVIcon.SEARCH) },
        )
        if (logos != null && shown.isEmpty()) {
            StagePopupOption(stringResource(R.string.glcn_src_logo_none), onClick = {}, enabled = false)
        }
        shown.forEach { logo ->
            StagePopupOption(
                logo.name, chosen = chosen == logo.logoUrl,
                onClick = { onPick(logo.logoUrl); onDismiss() },
                leading = { focused ->
                    StagePopupRadio(chosen == logo.logoUrl, focused)
                    Box(Modifier.padding(start = 10.mpx).size(64.mpx, 40.mpx), contentAlignment = Alignment.Center) {
                        AsyncImage(model = logo.logoUrl, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(64.mpx, 40.mpx))
                    }
                },
            )
        }
    }

    if (askAddress) {
        TextInputDialog(
            title = stringResource(R.string.glcn_src_logo_address),
            initial = chosen.orEmpty(),
            label = stringResource(R.string.glcn_src_logo_address),
            onConfirm = { url -> onPick(url.ifBlank { null }); askAddress = false; onDismiss() },
            onDismiss = { askAddress = false },
        )
    }
    if (askSearch) {
        TextInputDialog(
            title = stringResource(R.string.glcn_src_logo_search),
            initial = query,
            label = stringResource(R.string.glcn_src_logo_search),
            onConfirm = { q -> query = q; askSearch = false },
            onDismiss = { askSearch = false },
        )
    }
}

/** glcn: a playlist's chosen logo, fitted into its tile. */
@Composable
internal fun PlaylistLogoImage(url: String, modifier: Modifier = Modifier) {
    AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Fit, modifier = modifier)
}
