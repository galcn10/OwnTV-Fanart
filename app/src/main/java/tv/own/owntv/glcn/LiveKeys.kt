package tv.own.owntv.glcn

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.core.content.edit
import tv.own.owntv.core.settings.RemoteShortcutAction

/** The five keys of a plain remote that the live player lets the person re-assign. */
enum class LiveKey { UP, DOWN, LEFT, RIGHT, OK;
    companion object {
        fun of(key: Key): LiveKey? = when (key) {
            Key.DirectionUp -> UP
            Key.DirectionDown -> DOWN
            Key.DirectionLeft -> LEFT
            Key.DirectionRight -> RIGHT
            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> OK
            else -> null
        }
    }
}

/** What a live-TV key can do. [shortcut] is the player's own action for it; the others are handled by the player directly. */
enum class LiveAct(val shortcut: RemoteShortcutAction?) {
    NONE(null),
    SHOW_CONTROLS(null),
    CHANNEL_NEXT(RemoteShortcutAction.CHANNEL_NEXT),
    CHANNEL_PREVIOUS(RemoteShortcutAction.CHANNEL_PREVIOUS),
    LAST_CHANNEL(null),
    CHANNEL_LIST(RemoteShortcutAction.OPEN_CHANNEL_LIST),
    STRIP(null),
    HISTORY(null),
    GUIDE(RemoteShortcutAction.OPEN_GUIDE),
    SEARCH(RemoteShortcutAction.OPEN_SEARCH),
    PROGRAMME_INFO(RemoteShortcutAction.OPEN_PROGRAMME_INFO),
    FAVORITE(RemoteShortcutAction.TOGGLE_FAVORITE),
    RECORD(RemoteShortcutAction.RECORD),
    SUBTITLES(RemoteShortcutAction.TOGGLE_SUBTITLES),
    AUDIO(RemoteShortcutAction.NEXT_AUDIO_TRACK),
    SLEEP(RemoteShortcutAction.SLEEP_TIMER),
    ENGINE(RemoteShortcutAction.TOGGLE_ENGINE);

    companion object {
        fun of(name: String?, fallback: LiveAct): LiveAct = entries.firstOrNull { it.name == name } ?: fallback
    }
}

/**
 * glcn: what ▲ ▼ ◀ ▶ and OK do — pressed and held — while a live channel plays full screen, for remotes as plain as the
 * SHIELD's. Off by default (the player behaves as it always has); turned on, it starts from that same behaviour and each
 * key can be given any [LiveAct]. Only the live player reads it: lists and menus keep navigating with the same keys.
 */
object LiveKeys {
    // The player's own behaviour: ▲ next channel (hold: recent channels), ▼ the channel strip (hold: last channel),
    // ◀ the channel list (hold: guide), ▶ the programme (hold: favourite), OK the controls (hold: channel list).
    private val DEFAULT_PRESS = mapOf(
        LiveKey.UP to LiveAct.CHANNEL_NEXT, LiveKey.DOWN to LiveAct.STRIP, LiveKey.LEFT to LiveAct.CHANNEL_LIST,
        LiveKey.RIGHT to LiveAct.PROGRAMME_INFO, LiveKey.OK to LiveAct.SHOW_CONTROLS,
    )
    private val DEFAULT_HOLD = mapOf(
        LiveKey.UP to LiveAct.HISTORY, LiveKey.DOWN to LiveAct.LAST_CHANNEL, LiveKey.LEFT to LiveAct.GUIDE,
        LiveKey.RIGHT to LiveAct.FAVORITE, LiveKey.OK to LiveAct.CHANNEL_LIST,
    )
    var on by mutableStateOf(false)
        private set
    private var app: Context? = null
    private val press = mutableStateOf(DEFAULT_PRESS)
    private val hold = mutableStateOf(DEFAULT_HOLD)

    fun init(context: Context) {
        app = context.applicationContext
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        on = p.getBoolean(ON, false)
        press.value = LiveKey.entries.associateWith { LiveAct.of(p.getString(PRESS + it.name, null), DEFAULT_PRESS.getValue(it)) }
        hold.value = LiveKey.entries.associateWith { LiveAct.of(p.getString(HOLD + it.name, null), DEFAULT_HOLD.getValue(it)) }
    }

    fun pressOf(key: LiveKey): LiveAct = press.value.getValue(key)
    fun holdOf(key: LiveKey): LiveAct = hold.value.getValue(key)

    fun turn(value: Boolean) {
        on = value
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit { putBoolean(ON, value) }
    }

    fun setPress(key: LiveKey, act: LiveAct) {
        press.value = press.value + (key to act)
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit { putString(PRESS + key.name, act.name) }
    }

    fun setHold(key: LiveKey, act: LiveAct) {
        hold.value = hold.value + (key to act)
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit { putString(HOLD + key.name, act.name) }
    }

    /** Back to what the player did before this existed. */
    fun reset() {
        press.value = DEFAULT_PRESS
        hold.value = DEFAULT_HOLD
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit {
            LiveKey.entries.forEach { remove(PRESS + it.name); remove(HOLD + it.name) }
        }
    }

    private const val FILE = "glcn_livekeys"
    private const val ON = "on"
    private const val PRESS = "p_"
    private const val HOLD = "h_"
}
