package tv.own.owntv.features.shell.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import tv.own.owntv.R
import tv.own.owntv.core.settings.ClockColors
import tv.own.owntv.core.weather.WeatherInfo
import androidx.compose.runtime.staticCompositionLocalOf
import tv.own.owntv.ui.theme.parseAccentHex
import tv.own.owntv.ui.theme.stageAccent
import tv.own.owntv.ui.components.OwnTVIcon
import tv.own.owntv.ui.stage.StagePill
import tv.own.owntv.ui.theme.StageColors
import tv.own.owntv.ui.theme.LocalStagePalette
import tv.own.owntv.ui.theme.mpx
import tv.own.owntv.ui.theme.mpxSp
import tv.own.owntv.ui.theme.stageText
import java.util.Date

/** The Continue pill's content: the icon, the small action label ("Resume") and the title. */
data class ContinuePill(
    val icon: OwnTVIcon, val iconFilled: Boolean, val action: String, val title: String, val onClick: () -> Unit,
    /** glcn: ▼ on the pill — the recent channels drop-down (null: nothing below it). */
    val onDown: (() -> Unit)? = null,
)

/**
 * The top-right cluster on every screen: the Continue pill —
 * or, in Audio mode, the now-playing bar in its place — the playlist pill, then the clock with the date
 * and weather below it. Placed by the shell at the top right, 64 × 34 from the corner.
 *
 * [pillsFocusable] keeps the pills out of D-pad reach while focus is deep in a content list, so an
 * up-press at the top of a list never jumps here. [onPlaylistPillBounds] reports the playlist pill's
 * window bounds, where the playlist menu draws its copy of the pill above its scrim.
 */
@Composable
fun StageStatusCluster(
    continuePill: ContinuePill?,
    audioBar: (@Composable () -> Unit)?,
    playlistLabel: String,
    playlistInteractive: Boolean,
    onPlaylistClick: () -> Unit,
    pillsFocusable: Boolean,
    weatherInfo: WeatherInfo?,
    weatherFahrenheit: Boolean,
    clockColors: ClockColors,
    modifier: Modifier = Modifier,
    playlistDownFocusRequester: FocusRequester? = null,
    onPlaylistPillBounds: (Rect) -> Unit = {},
    /** glcn: the room the "Last channel" pill has before it would run under the top bar; null = no limit. */
    continueMaxWidth: androidx.compose.ui.unit.Dp? = null,
    /** glcn: the Guide shows the hour alone - its grid is dense enough without the date and the weather over it. */
    timeOnly: Boolean = false,
    /** glcn: the room from the top bar's right edge to the screen's right edge, in pixels; null = nothing to crowd. */
    headerRoomPx: Float? = null,
) {
    // glcn: the playlist pill's own width, which the date's fit is judged against. It does not change when the
    // date goes, so the measure holds still - the pill's position does move, and judging by that would flicker.
    var playlistWidth by remember { mutableFloatStateOf(0f) }
    Row(
        modifier.padding(end = 64.mpx, top = 34.mpx),
        horizontalArrangement = Arrangement.spacedBy(22.mpx),
        // glcn: one line — the pills and the clock share a middle, and the clock is no taller than they are.
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Top, not centred: a taller audio bar (focused / open) must not push the playlist pill down.
        Row(horizontalArrangement = Arrangement.spacedBy(12.mpx), verticalAlignment = Alignment.CenterVertically) {
            when {
                audioBar != null -> audioBar()
                continuePill != null && (continueMaxWidth == null || continueMaxWidth.value >= 150f) -> StagePill(
                    text = continuePill.title,
                    small = continuePill.action,
                    icon = continuePill.icon,
                    iconFilled = continuePill.iconFilled,
                    onClick = continuePill.onClick,
                    trailingIcon = if (continuePill.onDown != null) OwnTVIcon.CHEVRON_DOWN else null,
                    // Narrower than a pill's usual cap (upstream): a long channel name in a long language reached the header.
                    modifier = Modifier.widthIn(max = continueMaxWidth?.let { minOf(it, 300.mpx) } ?: 300.mpx)
                        .focusProperties { canFocus = pillsFocusable }
                        .then(continuePill.onDown?.let { down ->
                            Modifier.onPreviewKeyEvent { e ->
                                if (e.key == androidx.compose.ui.input.key.Key.DirectionDown && e.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) { down(); true } else false
                            }
                        } ?: Modifier),
                )
            }
            StagePill(
                text = playlistLabel,
                icon = OwnTVIcon.LAYERS,
                trailingIcon = if (playlistInteractive) OwnTVIcon.CHEVRON_DOWN else null,
                onClick = onPlaylistClick,
                enabled = playlistInteractive,
                modifier = Modifier
                    .onGloballyPositioned { onPlaylistPillBounds(it.boundsInWindow()); playlistWidth = it.size.width.toFloat() }
                    .focusProperties {
                        canFocus = pillsFocusable
                        if (playlistDownFocusRequester != null) down = playlistDownFocusRequester
                    },
            )
        }
        val clockRoom = if (headerRoomPx == null || playlistWidth <= 0f) null else with(LocalDensity.current) {
            headerRoomPx - playlistWidth - CLOCK_ROOM_TAKEN.mpx.toPx()
        }
        StageClock(weatherInfo, weatherFahrenheit, clockColors, timeOnly, clockRoom)
    }
}

/** glcn: what the cluster spends beside the clock - the gap to the pills, the end padding, the chip and some air. */
private const val CLOCK_ROOM_TAKEN = 22 + 64 + 36 + 16

/** The shell's weather and °F choice, for the clock preview on Settings › Date, time & weather. */
val LocalClockWeather = staticCompositionLocalOf<Pair<WeatherInfo?, Boolean>> { null to false }

/** A stored clock colour: blank = [default], "accent" = the accent, else the hex code. */
@Composable
fun clockColor(stored: String, default: Color): Color = when (stored) {
    "" -> default
    ClockColors.ACCENT -> stageAccent.accent
    // glcn: a colour picked by hand under one theme may not read under another (white on a light style, navy on a
    // dark one). Where it would not, the theme's own colour stands in — the pick is kept, and shows again where it reads.
    else -> parseAccentHex(stored)?.takeIf { c ->
        val lum = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue
        if (LocalStagePalette.current.isLight) lum <= CLOCK_LIGHT_MAX_LUM else lum >= CLOCK_DARK_MIN_LUM
    } ?: default
}

private const val CLOCK_LIGHT_MAX_LUM = 0.55f
private const val CLOCK_DARK_MIN_LUM = 0.28f

/**
 * `.status .clk` 40/700 tabular, and "Tue 29 Sep · ☀ 26° Düsseldorf" 17 px under it, right-aligned. Each
 * part takes its colour from [colors] (Settings › Appearance › Date, time & weather).
 */
@Composable
fun StageClock(
    weatherInfo: WeatherInfo?,
    fahrenheit: Boolean,
    colors: ClockColors,
    /** glcn: the hour alone, for the Guide. */
    timeOnly: Boolean = false,
    /** glcn: the room this block has, in pixels; the date steps aside when the words no longer fit it. */
    clockRoomPx: Float? = null,
) {
    val timeColor = clockColor(colors.time, StageColors.Text)
    // glcn: the date and weather default to near-white in the dark theme — grey 400 vanished over a bright backdrop.
    val subDefault = if (LocalStagePalette.current.isLight) StageColors.Text.copy(alpha = 0.82f) else StageColors.Text.copy(alpha = CLOCK_SUB_ALPHA)
    val dateColor = clockColor(colors.date, subDefault)
    val weatherColor = clockColor(colors.weather, subDefault)
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(15_000); now = System.currentTimeMillis() } }
    val time = remember(now) { DateFormat.getTimeFormat(context).format(Date(now)) }
    val date = remember(now, locale) {
        android.text.format.DateFormat.format(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), now).toString()
    }
    // The cluster's text is lifted off any backdrop with a soft black shadow. The TV cuts a text
    // shadow's blur off at the line's bounds, so a wide one showed as a dark box behind each line over a
    // bright backdrop: the shadow stays tight, and a soft oval glow behind the whole block does the lifting.
    // Light (`.mine.light .status`): no shadow and no dark glow; the block sits on a small white chip
    // instead (white 74%, ink 7% rim), drawn outside its bounds so the layout is the same as in dark.
    val light = LocalStagePalette.current.isLight
    val rim = StageColors.Ink.copy(alpha = 0.07f)
    val shadow = if (light) null else with(LocalDensity.current) { Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1.mpx.toPx()), 3.mpx.toPx()) }
    val timeStyle = stageText(34, 700, (-0.5).mpxSp).copy(fontFeatureSettings = "tnum", shadow = shadow, lineHeight = 36.mpxSp)
    val sub: TextStyle = stageText(15, 500).copy(shadow = shadow)
    val weatherText = weatherInfo?.let { w ->
        val degrees = if (fahrenheit) (w.temperatureC * 9 / 5 + 32).toInt() else w.temperatureC.toInt()
        if (w.city.isNotBlank()) stringResource(R.string.common_weather_degrees_city, degrees, w.city)
        else stringResource(R.string.common_weather_degrees_city, degrees, "").trim()
    }
    // glcn: with the menu along the top and many lists, the hour used to run under the tabs. The pills go first
    // (the shell drops "Last channel"), then the date - judged from the words themselves, measured here, and not
    // from the room left over: the date going frees the very room that would bring it straight back, line blinking.
    val measurer = rememberTextMeasurer()
    val fitsDate = clockRoomPx == null || with(LocalDensity.current) {
        val timeW = measurer.measure(time, timeStyle).size.width.toFloat()
        val dateW = measurer.measure(date, sub).size.width.toFloat()
        val weatherW = weatherText?.let { measurer.measure(it, sub).size.width + 26.mpx.toPx() } ?: 0f
        timeW + 14.mpx.toPx() + maxOf(dateW, weatherW) <= clockRoomPx
    }
    val showDate = !timeOnly && fitsDate
    val showWeather = !timeOnly && weatherText != null
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.mpx),
        // Unclipped (the GradientTextures glows clip to the node, which drew a hard box); a few hundred
        // pixels, so a brush is fine here. Drawn as a circle squashed to an oval around the block.
        modifier = Modifier.drawBehind {
            // glcn: one glass chip around the clock, date and weather in both themes — over a bright backdrop the
            // date and weather lines were lost (the soft dark glow was not enough). Drawn outside the block's bounds,
            // so the layout stays exactly the same and nothing beside it moves.
            val dx = 18.mpx.toPx()
            val dy = 7.mpx.toPx()
            val cr = androidx.compose.ui.geometry.CornerRadius(18.mpx.toPx())
            val tl = Offset(-dx, -dy)
            val sz = androidx.compose.ui.geometry.Size(size.width + 2 * dx, size.height + 2 * dy)
            if (light) {
                drawRoundRect(Color.White.copy(alpha = CLOCK_CHIP_ALPHA), tl, sz, cr)
                drawRoundRect(rim, tl, sz, cr, style = androidx.compose.ui.graphics.drawscope.Stroke(1.mpx.toPx()))
            } else {
                drawRoundRect(Color(0xFF0B1418).copy(alpha = CLOCK_DARK_CHIP_ALPHA), tl, sz, cr)
                drawRoundRect(Color.White.copy(alpha = 0.08f), tl, sz, cr, style = androidx.compose.ui.graphics.drawscope.Stroke(1.mpx.toPx()))
            }
        },
    ) {
        Text(
            time,
            style = timeStyle,
            color = timeColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (showDate || showWeather) Column(verticalArrangement = Arrangement.spacedBy(1.mpx)) {
            if (showDate) Text(date, style = sub, color = dateColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (showWeather && weatherInfo != null && weatherText != null) Row(horizontalArrangement = Arrangement.spacedBy(6.mpx), verticalAlignment = Alignment.CenterVertically) {
                WeatherConditionIcon(weatherInfo, Modifier.size(20.mpx))
                Text(
                    weatherText,
                    style = sub,
                    color = weatherColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** glcn: how bright the date and weather under the clock are in the dark theme. */
private const val CLOCK_SUB_ALPHA = 0.88f
/** glcn: the light theme's chip behind the clock — nearly solid, so a bright picture or a video's own text behind never shows through. */
private const val CLOCK_CHIP_ALPHA = 0.68f

/** glcn: the dark theme's chip behind the clock, date and weather. */
private const val CLOCK_DARK_CHIP_ALPHA = 0.5f
